package com.sonora.music

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.sonora.music.data.MusicRepository
import com.sonora.music.data.db.SonoraDatabase
import com.sonora.music.data.download.OfflineDownloadManager
import com.sonora.music.data.innertube.InnerTubeClient
import com.sonora.music.data.local.LocalMusicRepository
import com.sonora.music.data.lyrics.LyricsClient
import com.sonora.music.data.prefs.AppPreferences
import com.sonora.music.playback.MusicPlayerController

class SonoraApp : Application(), SingletonImageLoader.Factory {
    lateinit var database: SonoraDatabase
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var playerController: MusicPlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        database = SonoraDatabase.getInstance(this)
        val innerTube = InnerTubeClient()
        val lyricsClient = LyricsClient(database.lyricsDao())
        val localMusicRepo = LocalMusicRepository(this)
        val downloadManager = OfflineDownloadManager(
            context = this,
            innerTubeClient = innerTube,
            downloadDao = database.downloadDao(),
            songDao = database.songDao()
        )
        val prefs = AppPreferences(this)

        repository = MusicRepository(
            db = database,
            innerTube = innerTube,
            lyricsClient = lyricsClient,
            localMusicRepo = localMusicRepo,
            downloadManager = downloadManager,
            prefs = prefs
        )
        playerController = MusicPlayerController(this, repository)
    }

    /**
     * Global Coil 3 cache (25% RAM + 100 MB disk) so album artwork loads instantaneously on scroll.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .crossfade(120)
            .build()
    }
}
