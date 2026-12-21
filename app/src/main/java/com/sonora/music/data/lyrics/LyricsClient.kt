package com.sonora.music.data.lyrics

import com.sonora.music.data.db.LyricsCacheEntity
import com.sonora.music.data.db.LyricsDao
import com.sonora.music.domain.LyricsResult
import com.sonora.music.domain.Song
import com.sonora.music.domain.parseLrcLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
private data class LrcLibResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    @SerialName("instrumental") val isInstrumental: Boolean = false
)

class LyricsClient(
    private val lyricsDao: LyricsDao,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun getLyrics(song: Song): LyricsResult = withContext(Dispatchers.IO) {
        lyricsDao.getBySongId(song.id)?.let { cached ->
            return@withContext LyricsResult(
                syncedLines = cached.syncedLrc?.let(::parseLrcLyrics).orEmpty(),
                plainLyrics = cached.plainLyrics,
                isInstrumental = cached.isInstrumental,
                source = cached.source
            )
        }

        val cleanTitle = cleanTrackTitle(song.title)
        val cleanArtist = song.artist.substringBefore(",").substringBefore("&").substringBefore("feat.").trim()

        val exact = runCatching {
            val urlBuilder = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", cleanTitle)
                .addQueryParameter("artist_name", cleanArtist)
            if (!song.album.isNullOrBlank()) {
                urlBuilder.addQueryParameter("album_name", song.album)
            }
            if (song.durationMs > 0L) {
                urlBuilder.addQueryParameter("duration", (song.durationMs / 1000L).toString())
            }
            fetchObject(urlBuilder.build().toString())
        }.getOrNull()

        val picked = exact ?: runCatching {
            val searchUrl = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", "$cleanTitle $cleanArtist".trim())
                .build()
                .toString()
            fetchSearchList(searchUrl).firstOrNull { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() || it.isInstrumental }
        }.getOrNull()

        if (picked != null) {
            lyricsDao.insert(
                LyricsCacheEntity(
                    songId = song.id,
                    syncedLrc = picked.syncedLyrics,
                    plainLyrics = picked.plainLyrics,
                    isInstrumental = picked.isInstrumental,
                    source = "LRCLIB"
                )
            )
            return@withContext LyricsResult(
                syncedLines = picked.syncedLyrics?.let(::parseLrcLyrics).orEmpty(),
                plainLyrics = picked.plainLyrics,
                isInstrumental = picked.isInstrumental,
                source = "LRCLIB"
            )
        }

        LyricsResult()
    }

    private fun fetchObject(url: String): LrcLibResponse? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Sonora/1.0.0 (https://github.com/Ravikiranurl/Sonora)")
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            return json.decodeFromString<LrcLibResponse>(body)
        }
    }

    private fun fetchSearchList(url: String): List<LrcLibResponse> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Sonora/1.0.0 (https://github.com/Ravikiranurl/Sonora)")
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            return json.decodeFromString<List<LrcLibResponse>>(body)
        }
    }

    private fun cleanTrackTitle(raw: String): String {
        return raw
            .replace(Regex("\\s*\\((?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[(?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K)[^]]*]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\(feat\\.[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .trim()
    }
}
