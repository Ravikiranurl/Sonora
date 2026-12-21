package com.sonora.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.sonora.music.MainActivity
import com.sonora.music.SonoraApp
import com.sonora.music.domain.AudioQuality
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class SonoraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val audioEffects = AudioEffectsManager()

    @Volatile
    private var currentQuality: AudioQuality = AudioQuality.HIGH

    override fun onCreate() {
        super.onCreate()
        val app = application as SonoraApp

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttp)
        val baseDataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val resolvingFactory = ResolvingDataSource.Factory(baseDataSourceFactory) { dataSpec: DataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == SONORA_SCHEME && uri.host == SONORA_HOST) {
                val videoId = uri.lastPathSegment
                    ?: throw IOException("Missing videoId in sonora URI")

                // Prefer completed offline download for instant offline playback
                val localPath = runBlocking {
                    app.repository.downloadManager.getLocalFilePath(videoId)
                }
                if (localPath != null) {
                    return@Factory dataSpec.withUri(Uri.fromFile(File(localPath)))
                }

                // Otherwise resolve live stream URL via 3-tier resolver (JioSaavn -> InnerTube -> Audius)
                val title = uri.getQueryParameter("title").orEmpty()
                val artist = uri.getQueryParameter("artist").orEmpty()
                val durMs = uri.getQueryParameter("dur")?.toLongOrNull() ?: 0L
                val resolved = runBlocking {
                    app.repository.innerTube.resolveAudioStream(
                        videoId = videoId,
                        quality = currentQuality,
                        forceRefresh = false,
                        title = title,
                        artist = artist,
                        durationMs = durMs
                    )
                }
                dataSpec.buildUpon()
                    .setUri(Uri.parse(resolved.url))
                    .setHttpRequestHeaders(mapOf("User-Agent" to resolved.userAgent))
                    .build()
            } else {
                dataSpec
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Tuned LoadControl for ultra-fast playback startup (~700ms buffer start)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 45_000,
                /* bufferForPlaybackMs = */ 700,
                /* bufferForPlaybackAfterRebufferMs = */ 1_500
            )
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        audioEffects.attachToSession(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                audioEffects.attachToSession(audioSessionId)
            }
        })

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_SET_SKIP_SILENCE -> {
                            val enabled = args.getBoolean(ARG_ENABLED, false)
                            player.skipSilenceEnabled = enabled
                        }
                        CMD_SET_QUALITY -> {
                            val qName = args.getString(ARG_QUALITY)
                            currentQuality = AudioQuality.entries.firstOrNull { it.name == qName }
                                ?: AudioQuality.HIGH
                        }
                        CMD_SET_EQ -> {
                            val enabled = args.getBoolean(ARG_EQ_ENABLED, false)
                            val presetName = args.getString(ARG_EQ_PRESET)
                            val preset = EqPreset.entries.firstOrNull { it.name == presetName } ?: EqPreset.FLAT
                            val bands = args.getFloatArray(ARG_EQ_BANDS)?.toList() ?: preset.bandsDb
                            val bass = args.getInt(ARG_EQ_BASS, 0)
                            audioEffects.attachToSession(
                                player.audioSessionId,
                                EqSettings(
                                    enabled = enabled,
                                    preset = preset,
                                    bandsDb = bands,
                                    bassBoostPercent = bass
                                )
                            )
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val session = mediaSession
        if (session == null || !session.player.playWhenReady || session.player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        audioEffects.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val SONORA_SCHEME = "sonora"
        const val SONORA_HOST = "stream"
        const val CMD_SET_SKIP_SILENCE = "com.sonora.music.SET_SKIP_SILENCE"
        const val CMD_SET_QUALITY = "com.sonora.music.SET_QUALITY"
        const val CMD_SET_EQ = "com.sonora.music.SET_EQ"
        const val ARG_ENABLED = "enabled"
        const val ARG_QUALITY = "quality"
        const val ARG_EQ_ENABLED = "eq_enabled"
        const val ARG_EQ_PRESET = "eq_preset"
        const val ARG_EQ_BANDS = "eq_bands"
        const val ARG_EQ_BASS = "eq_bass"

        fun buildStreamUri(
            videoId: String,
            title: String = "",
            artist: String = "",
            durationMs: Long = 0L
        ): Uri = Uri.Builder()
            .scheme(SONORA_SCHEME)
            .authority(SONORA_HOST)
            .appendPath(videoId)
            .appendQueryParameter("title", title)
            .appendQueryParameter("artist", artist)
            .appendQueryParameter("dur", durationMs.toString())
            .build()
    }
}
