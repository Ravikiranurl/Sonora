package com.sonora.music.data.download

import android.content.Context
import com.sonora.music.data.db.DownloadDao
import com.sonora.music.data.db.DownloadEntity
import com.sonora.music.data.db.SongDao
import com.sonora.music.data.db.SongEntity
import com.sonora.music.data.innertube.InnerTubeClient
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.DownloadInfo
import com.sonora.music.domain.DownloadState
import com.sonora.music.domain.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    private val context: Context,
    private val innerTubeClient: InnerTubeClient,
    private val downloadDao: DownloadDao,
    private val songDao: SongDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    private val _activeDownloads = MutableStateFlow<Map<String, DownloadInfo>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadInfo>> = _activeDownloads.asStateFlow()

    val downloadedIds: Flow<List<String>> = downloadDao.observeDownloadedIds()
    val totalBytes: Flow<Long> = downloadDao.observeTotalDownloadBytes()

    suspend fun getLocalFilePath(songId: String): String? {
        val entry = downloadDao.getBySongId(songId) ?: return null
        val file = File(entry.filePath)
        return if (file.exists() && file.length() > 0L) file.absolutePath else null
    }

    fun startDownload(song: Song, quality: AudioQuality = AudioQuality.HIGH) {
        if (song.isLocal) return
        val existing = _activeDownloads.value[song.id]
        if (existing?.state == DownloadState.DOWNLOADING || existing?.state == DownloadState.QUEUED) return

        _activeDownloads.update {
            it + (song.id to DownloadInfo(song.id, DownloadState.QUEUED, 0f))
        }

        scope.launch {
            runCatching {
                songDao.upsertPreservingState(SongEntity.fromDomain(song))
                val resolved = innerTubeClient.resolveAudioStream(
                    videoId = song.id,
                    quality = quality,
                    forceRefresh = true,
                    title = song.title,
                    artist = song.displayArtist,
                    durationMs = song.durationMs
                )
                val ext = if (resolved.mimeType.contains("webm")) "webm" else "m4a"
                val outFile = File(downloadsDir, "${song.id}.$ext")
                val tmpFile = File(downloadsDir, "${song.id}.tmp")

                _activeDownloads.update {
                    it + (song.id to DownloadInfo(song.id, DownloadState.DOWNLOADING, 0.02f))
                }

                val request = Request.Builder()
                    .url(resolved.url)
                    .header("User-Agent", resolved.userAgent)
                    .build()

                httpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Download failed (${resp.code})")
                    val body = resp.body ?: throw IllegalStateException("Empty stream body")
                    val total = body.contentLength().takeIf { it > 0L } ?: resolved.contentLength
                    var copied = 0L
                    var lastEmit = 0f

                    body.byteStream().use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                copied += read
                                if (total > 0L) {
                                    val progress = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    if (progress - lastEmit >= 0.03f || progress >= 1f) {
                                        lastEmit = progress
                                        _activeDownloads.update {
                                            it + (song.id to DownloadInfo(song.id, DownloadState.DOWNLOADING, progress))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (outFile.exists()) outFile.delete()
                    tmpFile.renameTo(outFile)

                    downloadDao.insert(
                        DownloadEntity(
                            songId = song.id,
                            filePath = outFile.absolutePath,
                            sizeBytes = outFile.length()
                        )
                    )
                    _activeDownloads.update {
                        it + (song.id to DownloadInfo(song.id, DownloadState.COMPLETED, 1f, outFile.absolutePath, outFile.length()))
                    }
                }
            }.onFailure {
                File(downloadsDir, "${song.id}.tmp").delete()
                _activeDownloads.update {
                    it + (song.id to DownloadInfo(song.id, DownloadState.FAILED, 0f))
                }
            }
        }
    }

    suspend fun removeDownload(songId: String) {
        downloadDao.getBySongId(songId)?.let { entity ->
            File(entity.filePath).delete()
        }
        downloadDao.deleteBySongId(songId)
        _activeDownloads.update { it - songId }
    }

    suspend fun clearAllDownloads() {
        downloadsDir.listFiles()?.forEach { it.delete() }
        val ids = mutableListOf<String>()
        _activeDownloads.value.keys.forEach { ids.add(it) }
        _activeDownloads.value = emptyMap()
    }
}
