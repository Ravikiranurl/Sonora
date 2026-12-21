package com.sonora.music.data.innertube

import android.util.Base64
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.HomeSection
import com.sonora.music.domain.HomeShelfItem
import com.sonora.music.domain.ShelfItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class JioSaavnClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Resolves a direct, full-length, seekable AAC/MP4 stream URL (96/160/320 kbps)
     * from JioSaavn's public API matching [title] and [artist].
     * No PoToken required and no 1MB CDN range cutoff.
     */
    suspend fun resolveStream(
        title: String,
        artist: String,
        durationMs: Long,
        quality: AudioQuality
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryText(title)
        val cleanArtist = artist
            .split(",", "&", "•", "·", "feat.", "ft.", "Feat.", "x ", "X ")
            .firstOrNull()
            ?.trim()
            .orEmpty()
        if (cleanTitle.isBlank()) return@withContext null

        val query = if (cleanArtist.isNotBlank() && !cleanArtist.equals("Unknown Artist", true)) {
            "$cleanTitle $cleanArtist"
        } else {
            cleanTitle
        }

        val url = "https://www.jiosaavn.com/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("__call", "search.getResults")
            .addQueryParameter("q", query)
            .addQueryParameter("_format", "json")
            .addQueryParameter("_marker", "0")
            .addQueryParameter("api_version", "4")
            .addQueryParameter("ctx", "web6dot0")
            .addQueryParameter("n", "6")
            .addQueryParameter("p", "1")
            .build()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .build()

        val bodyText = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            resp.body?.string().orEmpty()
        }
        val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull()
            ?: return@withContext null
        val results = root.saavnArr("results").orEmpty()
        if (results.isEmpty()) return@withContext null

        val targetTitleNorm = normalizeForMatch(cleanTitle)
        val targetArtistNorm = normalizeForMatch(cleanArtist)

        var bestCandidate: ScoredCandidate? = null
        for (el in results) {
            val obj = el.saavnObj() ?: continue
            val more = obj.saavnObj("more_info") ?: continue
            val encUrl = more.saavnStr("encrypted_media_url") ?: continue
            if (encUrl.isBlank()) continue

            val candTitle = htmlUnescape(obj.saavnStr("title").orEmpty())
            val candSubtitle = htmlUnescape(obj.saavnStr("subtitle").orEmpty())
            val candArtist = htmlUnescape(
                more.saavnObj("artistMap")?.saavnArr("primary_artists")
                    ?.mapNotNull { it.saavnObj()?.saavnStr("name") }
                    ?.joinToString(", ")
                    .orEmpty()
                    .ifBlank { candSubtitle }
            )
            val candDurSec = more.saavnStr("duration")?.toLongOrNull() ?: 0L

            val score = computeMatchScore(
                targetTitleNorm = targetTitleNorm,
                targetArtistNorm = targetArtistNorm,
                targetDurSec = durationMs / 1000L,
                candTitleNorm = normalizeForMatch(candTitle),
                candArtistNorm = normalizeForMatch("$candArtist $candSubtitle"),
                candDurSec = candDurSec
            )
            if (bestCandidate == null || score > bestCandidate.score) {
                bestCandidate = ScoredCandidate(encUrl, score)
            }
        }

        // Require reasonable confidence so we don't play a completely wrong song
        val chosen = bestCandidate ?: return@withContext null
        if (chosen.score < 35) return@withContext null

        val decrypted = runCatching { decryptMediaUrl(chosen.encryptedUrl) }.getOrNull()
            ?: return@withContext null
        val qualityUrl = applyQualitySuffix(decrypted, quality)

        ResolvedStream(
            url = qualityUrl,
            mimeType = "audio/mp4",
            bitrate = when (quality) {
                AudioQuality.LOW -> 96_000
                AudioQuality.MEDIUM -> 160_000
                AudioQuality.HIGH -> 320_000
            },
            contentLength = -1L,
            userAgent = DESKTOP_UA,
            expiresAtMs = System.currentTimeMillis() + 3_600_000L
        )
    }

    /**
     * Fetches Audius open-network audio stream as an additional full-song fallback.
     */
    suspend fun resolveAudiusFallback(title: String, artist: String): ResolvedStream? =
        withContext(Dispatchers.IO) {
            val clean = cleanQueryText(title)
            if (clean.isBlank()) return@withContext null
            val q = "$clean $artist".trim()
            val url = "https://api.audius.co/v1/tracks/search".toHttpUrl().newBuilder()
                .addQueryParameter("query", q)
                .addQueryParameter("app_name", "sonora")
                .addQueryParameter("limit", "5")
                .build()
            val req = Request.Builder().url(url).header("User-Agent", DESKTOP_UA).build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                resp.body?.string().orEmpty()
            }
            val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: return@withContext null
            val data = root.saavnArr("data").orEmpty()
            val targetNorm = normalizeForMatch(clean)
            for (el in data) {
                val track = el.saavnObj() ?: continue
                val id = track.saavnStr("id") ?: continue
                val candTitle = normalizeForMatch(track.saavnStr("title").orEmpty())
                if (candTitle.contains(targetNorm) || targetNorm.contains(candTitle)) {
                    return@withContext ResolvedStream(
                        url = "https://api.audius.co/v1/tracks/$id/stream?app_name=sonora",
                        mimeType = "audio/mpeg",
                        bitrate = 320_000,
                        contentLength = -1L,
                        userAgent = DESKTOP_UA,
                        expiresAtMs = System.currentTimeMillis() + 1_800_000L
                    )
                }
            }
            null
        }

    /**
     * Fast direct catalog search returning playable full-length tracks (used to enrich/fallback search).
     */
    suspend fun searchSongs(query: String, limit: Int = 15): List<com.sonora.music.domain.Song> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val url = "https://www.jiosaavn.com/api.php".toHttpUrl().newBuilder()
                .addQueryParameter("__call", "search.getResults")
                .addQueryParameter("q", query.trim())
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("api_version", "4")
                .addQueryParameter("ctx", "web6dot0")
                .addQueryParameter("n", limit.toString())
                .addQueryParameter("p", "1")
                .build()
            val req = Request.Builder().url(url).header("User-Agent", DESKTOP_UA).build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                resp.body?.string().orEmpty()
            }
            val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: return@withContext emptyList()
            val out = mutableListOf<com.sonora.music.domain.Song>()
            for (el in root.saavnArr("results").orEmpty()) {
                val obj = el.saavnObj() ?: continue
                val id = obj.saavnStr("id") ?: continue
                val title = htmlUnescape(obj.saavnStr("title").orEmpty())
                if (title.isBlank()) continue
                val more = obj.saavnObj("more_info")
                val artist = htmlUnescape(
                    more?.saavnObj("artistMap")?.saavnArr("primary_artists")
                        ?.mapNotNull { it.saavnObj()?.saavnStr("name") }
                        ?.joinToString(", ")
                        .orEmpty()
                        .ifBlank { obj.saavnStr("subtitle").orEmpty() }
                )
                val album = more?.saavnStr("album")?.let(::htmlUnescape)
                val durMs = (more?.saavnStr("duration")?.toLongOrNull() ?: 0L) * 1000L
                val img = upgradeSaavnArt(obj.saavnStr("image"))
                out.add(
                    com.sonora.music.domain.Song(
                        id = "saavn_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = durMs,
                        thumbnailUrl = img
                    )
                )
            }
            out
        }

    /**
     * Fetches rich supplementary trending songs from JioSaavn Launch Data
     * so the Home screen is never sparse even on a brand-new install.
     */
    suspend fun fetchTrendingShelf(): List<HomeSection> = withContext(Dispatchers.IO) {
        val url = "https://www.jiosaavn.com/api.php?__call=webapi.getLaunchData&api_version=4&_format=json&_marker=0&ctx=web6dot0"
        val req = Request.Builder().url(url).header("User-Agent", DESKTOP_UA).build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext emptyList()
            resp.body?.string().orEmpty()
        }
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: return@withContext emptyList()

        val sections = mutableListOf<HomeSection>()
        val trendingSongs = mutableListOf<HomeShelfItem>()
        for (el in root.saavnArr("new_trending").orEmpty()) {
            val o = el.saavnObj() ?: continue
            val type = o.saavnStr("type") ?: continue
            if (type != "song") continue
            val id = o.saavnStr("id") ?: continue
            val title = htmlUnescape(o.saavnStr("title").orEmpty())
            if (title.isBlank()) continue
            val subtitle = htmlUnescape(o.saavnStr("subtitle").orEmpty())
            val img = upgradeSaavnArt(o.saavnStr("image"))
            val durMs = (o.saavnObj("more_info")?.saavnStr("duration")?.toLongOrNull() ?: 0L) * 1000L
            trendingSongs.add(
                HomeShelfItem(
                    id = "saavn_$id",
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = img,
                    type = ShelfItemType.SONG,
                    durationMs = durMs
                )
            )
        }
        if (trendingSongs.isNotEmpty()) {
            sections.add(HomeSection(title = "Top Trending", subtitle = "Instant high-quality streams", items = trendingSongs))
        }
        sections
    }

    private fun decryptMediaUrl(encryptedBase64: String): String {
        val keySpec = SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")
        val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec)
        val decoded = Base64.decode(encryptedBase64.trim(), Base64.DEFAULT)
        val decrypted = cipher.doFinal(decoded)
        return String(decrypted, Charsets.UTF_8).replaceFirst("^http://".toRegex(), "https://")
    }

    private fun applyQualitySuffix(url: String, quality: AudioQuality): String {
        val target = when (quality) {
            AudioQuality.LOW -> "_96.mp4"
            AudioQuality.MEDIUM -> "_160.mp4"
            AudioQuality.HIGH -> "_320.mp4"
        }
        return url
            .replace(Regex("_(96|160|320)\\.mp4"), target)
            .replace(Regex("_(96|160|320)\\.m4a"), target)
    }

    private fun computeMatchScore(
        targetTitleNorm: String,
        targetArtistNorm: String,
        targetDurSec: Long,
        candTitleNorm: String,
        candArtistNorm: String,
        candDurSec: Long
    ): Int {
        var score = 0
        when {
            candTitleNorm == targetTitleNorm -> score += 60
            candTitleNorm.startsWith(targetTitleNorm) || targetTitleNorm.startsWith(candTitleNorm) -> score += 45
            candTitleNorm.contains(targetTitleNorm) || targetTitleNorm.contains(candTitleNorm) -> score += 35
            else -> {
                val targetWords = targetTitleNorm.split(" ").filter { it.length >= 3 }.toSet()
                val candWords = candTitleNorm.split(" ").filter { it.length >= 3 }.toSet()
                val overlap = targetWords.intersect(candWords).size
                if (targetWords.isNotEmpty() && overlap > 0) {
                    score += (overlap * 30) / targetWords.size
                }
            }
        }
        if (targetArtistNorm.isNotBlank() && candArtistNorm.isNotBlank()) {
            when {
                candArtistNorm.contains(targetArtistNorm) -> score += 30
                else -> {
                    val aw = targetArtistNorm.split(" ").filter { it.length >= 3 }
                    if (aw.any { candArtistNorm.contains(it) }) score += 18
                }
            }
        }
        if (targetDurSec > 0L && candDurSec > 0L) {
            val diff = kotlin.math.abs(targetDurSec - candDurSec)
            when {
                diff <= 5L -> score += 15
                diff <= 15L -> score += 8
                diff > 60L -> score -= 15
            }
        }
        return score
    }

    private fun cleanQueryText(raw: String): String = raw
        .replace(Regex("\\s*\\((?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|Music Video|Lyric Video|Full Video)[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*\\[(?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|Music Video)[^]]*]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*\\(feat\\.[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*ft\\..*$", RegexOption.IGNORE_CASE), "")
        .trim()

    private fun normalizeForMatch(s: String): String = s
        .lowercase()
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun upgradeSaavnArt(url: String?): String? = url
        ?.replaceFirst("^http://".toRegex(), "https://")
        ?.replace("-150x150.", "-500x500.")
        ?.replace("-50x50.", "-500x500.")

    private fun htmlUnescape(raw: String): String = raw
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    private data class ScoredCandidate(val encryptedUrl: String, val score: Int)

    companion object {
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.0.0 Safari/537.36"
    }
}

private fun JsonElement.saavnObj(): JsonObject? = this as? JsonObject
private fun JsonObject.saavnObj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.saavnArr(key: String): JsonArray? = this[key] as? JsonArray
private fun JsonObject.saavnStr(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
