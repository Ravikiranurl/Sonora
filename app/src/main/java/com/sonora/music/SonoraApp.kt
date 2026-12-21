package com.sonora.music

import android.app.Application
import com.sonora.music.data.MusicRepository
import com.sonora.music.data.db.SonoraDatabase
import com.sonora.music.data.download.OfflineDownloadManager
import com.sonora.music.data.innertube.InnerTubeClient
import com.sonora.music.data.local.LocalMusicRepository
import com.sonora.music.data.lyrics.LyricsClient
import com.sonora.music.data.prefs.AppPreferences
import com.sonora.music.playback.MusicPlayerController

class SonoraApp : Application() {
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
}
