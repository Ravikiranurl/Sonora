package com.sonora.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.sonora.music.data.MusicRepository
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.PlaybackRepeatMode
import com.sonora.music.domain.SleepTimerOption
import com.sonora.music.domain.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val queueSourceLabel: String = "Up Next",
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: PlaybackRepeatMode = PlaybackRepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSec: Int = 0
)

class MusicPlayerController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var radioJob: Job? = null
    private var pauseAfterTrack: Boolean = false
    private var lastRecordedSongId: String? = null
    private var pendingAction: (() -> Unit)? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val songLookup = LinkedHashMap<String, Song>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startPositionPolling()
                _state.value.currentSong?.let { song ->
                    if (lastRecordedSongId != song.id) {
                        lastRecordedSongId = song.id
                        scope.launch { repository.recordPlay(song) }
                    }
                }
            } else {
                stopPositionPolling()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = resolveDuration(it.currentSong)
                )
            }
            if (playbackState == Player.STATE_ENDED && pauseAfterTrack) {
                cancelSleepTimer()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (pauseAfterTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                mediaController?.pause()
                cancelSleepTimer()
            }
            syncFromController()
            _state.value.currentSong?.let { song ->
                _state.update { it.copy(errorMessage = null, positionMs = 0L) }
                if (lastRecordedSongId != song.id) {
                    lastRecordedSongId = song.id
                    scope.launch { repository.recordPlay(song) }
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode.toDomain()) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Couldn't play track. Trying next source or tap retry."
                )
            }
        }
    }

    init {
        connect()
    }

    fun connect() {
        val token = SessionToken(context, ComponentName(context, SonoraPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromController()
                    scope.launch {
                        val settings = repository.settings.first()
                        applySkipSilence(settings.skipSilence)
                        applyAudioQuality(settings.audioQuality)
                        applyEqSettings(settings.eqSettings)
                    }
                    pendingAction?.let { action ->
                        pendingAction = null
                        action()
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playSong(song: Song, sourceLabel: String = "Quick Picks", loadRadio: Boolean = true) {
        val controller = mediaController
        if (controller == null) {
            pendingAction = { playSong(song, sourceLabel, loadRadio) }
            connect()
            return
        }
        songLookup[song.id] = song
        val item = song.toMediaItem()
        _state.update {
            it.copy(
                currentSong = song,
                queue = listOf(song),
                queueSourceLabel = sourceLabel,
                currentIndex = 0,
                positionMs = 0L,
                durationMs = song.durationMs,
                errorMessage = null,
                isBuffering = true
            )
        }
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()

        if (loadRadio && !song.isLocal && !song.id.startsWith("saavn_")) {
            radioJob?.cancel()
            radioJob = scope.launch {
                val settings = repository.settings.first()
                if (!settings.autoplayRadio) return@launch
                runCatching { repository.fetchRadio(song.id) }
                    .getOrNull()
                    ?.filter { it.id != song.id }
                    ?.take(25)
                    ?.let { radioSongs ->
                        if (radioSongs.isNotEmpty() && _state.value.currentSong?.id == song.id) {
                            radioSongs.forEach { songLookup[it.id] = it }
                            val items = radioSongs.map { it.toMediaItem() }
                            controller.addMediaItems(items)
                            _state.update { st -> st.copy(queue = st.queue + radioSongs) }
                        }
                    }
            }
        }
    }

    fun playQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        sourceLabel: String = "Playlist",
        shuffle: Boolean = false
    ) {
        if (songs.isEmpty()) return
        val controller = mediaController
        if (controller == null) {
            pendingAction = { playQueue(songs, startIndex, sourceLabel, shuffle) }
            connect()
            return
        }
        radioJob?.cancel()
        val safeList = if (shuffle) songs.shuffled() else songs
        val safeIdx = if (shuffle) 0 else startIndex.coerceIn(0, safeList.lastIndex)
        safeList.forEach { songLookup[it.id] = it }
        val items = safeList.map { it.toMediaItem() }

        _state.update {
            it.copy(
                currentSong = safeList[safeIdx],
                queue = safeList,
                queueSourceLabel = sourceLabel,
                currentIndex = safeIdx,
                positionMs = 0L,
                durationMs = safeList[safeIdx].durationMs,
                errorMessage = null,
                isBuffering = true
            )
        }
        controller.setMediaItems(items, safeIdx, 0L)
        controller.prepare()
        controller.play()
    }

    fun addToQueueNext(song: Song) {
        val controller = mediaController ?: return
        songLookup[song.id] = song
        if (controller.mediaItemCount == 0) {
            playSong(song, sourceLabel = "Queue", loadRadio = false)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
        controller.addMediaItem(insertIndex, song.toMediaItem())
        _state.update { st ->
            val mutable = st.queue.toMutableList()
            mutable.add(insertIndex.coerceIn(0, mutable.size), song)
            st.copy(queue = mutable)
        }
    }

    fun addToQueueEnd(song: Song) {
        val controller = mediaController ?: return
        songLookup[song.id] = song
        if (controller.mediaItemCount == 0) {
            playSong(song, sourceLabel = "Queue", loadRadio = false)
            return
        }
        controller.addMediaItem(song.toMediaItem())
        _state.update { it.copy(queue = it.queue + song) }
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.prepare()
            controller.play()
            syncFromController()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount && index != controller.currentMediaItemIndex) {
            controller.removeMediaItem(index)
            syncFromController()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex == toIndex) return
        if (fromIndex !in 0 until controller.mediaItemCount || toIndex !in 0 until controller.mediaItemCount) return
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromController()
    }

    fun clearQueue() {
        val controller = mediaController ?: return
        val currentIdx = controller.currentMediaItemIndex
        if (currentIdx < 0 || controller.mediaItemCount <= 1) return
        if (currentIdx < controller.mediaItemCount - 1) {
            controller.removeMediaItems(currentIdx + 1, controller.mediaItemCount)
        }
        if (currentIdx > 0) {
            controller.removeMediaItems(0, currentIdx)
        }
        syncFromController()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun retryCurrent() {
        val controller = mediaController ?: return
        _state.update { it.copy(errorMessage = null, isBuffering = true) }
        controller.prepare()
        controller.play()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val target = positionMs.coerceAtLeast(0L)
        controller.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L || !controller.hasPreviousMediaItem()) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun applySkipSilence(enabled: Boolean) {
        val controller = mediaController ?: return
        val args = Bundle().apply { putBoolean(SonoraPlaybackService.ARG_ENABLED, enabled) }
        controller.sendCustomCommand(SessionCommand(SonoraPlaybackService.CMD_SET_SKIP_SILENCE, Bundle.EMPTY), args)
    }

    fun applyAudioQuality(quality: AudioQuality) {
        val controller = mediaController ?: return
        val args = Bundle().apply { putString(SonoraPlaybackService.ARG_QUALITY, quality.name) }
        controller.sendCustomCommand(SessionCommand(SonoraPlaybackService.CMD_SET_QUALITY, Bundle.EMPTY), args)
    }

    fun applyEqSettings(eq: EqSettings) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putBoolean(SonoraPlaybackService.ARG_EQ_ENABLED, eq.enabled)
            putString(SonoraPlaybackService.ARG_EQ_PRESET, eq.preset.name)
            putFloatArray(SonoraPlaybackService.ARG_EQ_BANDS, eq.bandsDb.toFloatArray())
            putInt(SonoraPlaybackService.ARG_EQ_BASS, eq.bassBoostPercent)
        }
        controller.sendCustomCommand(SessionCommand(SonoraPlaybackService.CMD_SET_EQ, Bundle.EMPTY), args)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        pauseAfterTrack = false
        when (option) {
            SleepTimerOption.OFF -> {
                _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
            }
            SleepTimerOption.END_OF_TRACK -> {
                pauseAfterTrack = true
                _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = 0) }
            }
            else -> {
                val totalSeconds = (option.durationMinutes ?: 0) * 60
                _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = totalSeconds) }
                sleepTimerJob = scope.launch {
                    var remaining = totalSeconds
                    while (remaining > 0) {
                        delay(1000L)
                        remaining--
                        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                    }
                    mediaController?.pause()
                    _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
                }
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        pauseAfterTrack = false
        _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val queue = (0 until controller.mediaItemCount).mapNotNull { idx ->
            val item = controller.getMediaItemAt(idx)
            songLookup[item.mediaId] ?: item.toFallbackSong()
        }
        val currentIdx = controller.currentMediaItemIndex
        val current = queue.getOrNull(currentIdx)
        _state.update {
            it.copy(
                queue = queue,
                currentIndex = currentIdx,
                currentSong = current,
                isPlaying = controller.isPlaying,
                durationMs = resolveDuration(current),
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toDomain()
            )
        }
    }

    private fun resolveDuration(song: Song?): Long {
        val controllerDur = mediaController?.duration ?: 0L
        return if (controllerDur > 0L) controllerDur else song?.durationMs ?: 0L
    }

    private fun startPositionPolling() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null) {
                    _state.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                            durationMs = resolveDuration(it.currentSong)
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun Song.toMediaItem(): MediaItem {
        val uri = if (isLocal && !localUri.isNullOrBlank()) {
            Uri.parse(localUri)
        } else {
            SonoraPlaybackService.buildStreamUri(
                videoId = id,
                title = title,
                artist = displayArtist,
                durationMs = durationMs
            )
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(displayArtist)
            .setAlbumTitle(album)
            .setArtworkUri(highResThumbnailUrl?.let(Uri::parse))
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toFallbackSong(): Song {
        val meta = mediaMetadata
        return Song(
            id = mediaId,
            title = meta.title?.toString().orEmpty(),
            artist = meta.artist?.toString().orEmpty(),
            album = meta.albumTitle?.toString(),
            thumbnailUrl = meta.artworkUri?.toString()
        )
    }

    private fun Int.toDomain(): PlaybackRepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> PlaybackRepeatMode.ALL
        Player.REPEAT_MODE_ONE -> PlaybackRepeatMode.ONE
        else -> PlaybackRepeatMode.OFF
    }

    fun release() {
        stopPositionPolling()
        sleepTimerJob?.cancel()
        radioJob?.cancel()
        mediaController?.release()
        mediaController = null
    }
}
