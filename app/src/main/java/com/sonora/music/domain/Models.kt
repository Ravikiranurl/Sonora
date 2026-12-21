package com.sonora.music.domain

import kotlinx.serialization.Serializable

@Serializable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val album: String? = null,
    val albumId: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
    val isExplicit: Boolean = false,
    val isLocal: Boolean = false,
    val localUri: String? = null,
    val year: String? = null
) {
    val displayArtist: String
        get() = artist.ifBlank { "Unknown Artist" }

    val formattedDuration: String
        get() = if (durationMs > 0L) formatDuration(durationMs) else ""

    val highResThumbnailUrl: String?
        get() = upgradeThumbnailQuality(thumbnailUrl)
}

@Serializable
data class HomeShelfItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String? = null,
    val type: ShelfItemType = ShelfItemType.SONG,
    val browseId: String? = null,
    val playlistId: String? = null,
    val artistId: String? = null,
    val durationMs: Long = 0L,
    val isExplicit: Boolean = false
) {
    fun toSong(): Song = Song(
        id = id,
        title = title,
        artist = subtitle,
        artistId = artistId,
        albumId = browseId,
        durationMs = durationMs,
        thumbnailUrl = thumbnailUrl,
        isExplicit = isExplicit
    )
}

@Serializable
enum class ShelfItemType {
    SONG,
    ALBUM,
    PLAYLIST,
    ARTIST
}

@Serializable
data class HomeSection(
    val title: String,
    val subtitle: String? = null,
    val items: List<HomeShelfItem>
)

@Serializable
data class MoodChip(
    val title: String,
    val params: String
)

@Serializable
data class AlbumSummary(
    val browseId: String,
    val title: String,
    val artist: String,
    val year: String? = null,
    val thumbnailUrl: String? = null,
    val isExplicit: Boolean = false
)

@Serializable
data class ArtistSummary(
    val browseId: String,
    val name: String,
    val subscribers: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
data class PlaylistSummary(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val songCount: Int = 0,
    val isUserCreated: Boolean = false
)

data class DetailPageData(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val type: DetailType,
    val songs: List<Song> = emptyList(),
    val relatedAlbums: List<AlbumSummary> = emptyList(),
    val year: String? = null,
    val isUserCreated: Boolean = false
)

enum class DetailType {
    ALBUM,
    PLAYLIST,
    ARTIST,
    LIKED,
    DOWNLOADS
}

enum class SearchFilter(val label: String, val params: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    VIDEOS("Videos", "EgWKAQIQAWoKEAkQBRAKEAMQBA%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D"),
    ARTISTS("Artists", "EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D"),
    PLAYLISTS("Playlists", "EgeKAQQoAEABagoQAxAEEAoQCRAF"),
    LOCAL("On Device", null)
}

data class SearchResults(
    val songs: List<Song> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList()
) {
    val isEmpty: Boolean
        get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty()
}

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LyricsResult(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null,
    val isInstrumental: Boolean = false,
    val source: String = "LRCLIB"
) {
    val hasSynced: Boolean get() = syncedLines.isNotEmpty()
    val hasAny: Boolean get() = hasSynced || !plainLyrics.isNullOrBlank() || isInstrumental
}

enum class ThemeMode(val label: String) {
    AMOLED("AMOLED Black"),
    DARK("Charcoal Dark"),
    LIGHT("Light")
}

enum class AudioQuality(val label: String, val targetBitrateKbps: Int) {
    LOW("Data Saver (~64 kbps)", 64),
    MEDIUM("Balanced (~128 kbps)", 128),
    HIGH("High (~160+ kbps)", 320)
}

enum class PlaybackRepeatMode {
    OFF,
    ALL,
    ONE
}

enum class DownloadState {
    IDLE,
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class DownloadInfo(
    val songId: String,
    val state: DownloadState,
    val progress: Float = 0f,
    val localPath: String? = null,
    val sizeBytes: Long = 0L
)

enum class SleepTimerOption(val label: String, val durationMinutes: Int?) {
    OFF("Off", null),
    MIN_15("15 minutes", 15),
    MIN_30("30 minutes", 30),
    MIN_45("45 minutes", 45),
    MIN_60("1 hour", 60),
    END_OF_TRACK("End of track", -1)
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun parseDurationText(text: String?): Long {
    if (text.isNullOrBlank()) return 0L
    val cleaned = text.trim()
    val parts = cleaned.split(":").mapNotNull { it.trim().toLongOrNull() }
    return when (parts.size) {
        2 -> (parts[0] * 60L + parts[1]) * 1000L
        3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
        else -> 0L
    }
}

fun upgradeThumbnailQuality(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return url
        .replace(Regex("=w\\d+-h\\d+[^&]*"), "=w544-h544-l90-rj")
        .replace(Regex("=s\\d+[^&]*"), "=s544-c-k-c0x00ffffff-no-rj")
}

fun parseLrcLyrics(lrcText: String): List<LyricLine> {
    val timeTagRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    val result = mutableListOf<LyricLine>()
    for (raw in lrcText.lineSequence()) {
        val matches = timeTagRegex.findAll(raw).toList()
        if (matches.isEmpty()) continue
        val lyricText = raw.replace(timeTagRegex, "").trim()
        for (match in matches) {
            val min = match.groupValues[1].toLongOrNull() ?: continue
            val sec = match.groupValues[2].toLongOrNull() ?: continue
            val fracRaw = match.groupValues[3]
            val ms = when (fracRaw.length) {
                0 -> 0L
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                else -> fracRaw.take(3).toLongOrNull() ?: 0L
            }
            val totalMs = min * 60_000L + sec * 1_000L + ms
            result.add(LyricLine(totalMs, lyricText))
        }
    }
    return result.sortedBy { it.timeMs }
}

fun findActiveLyricIndex(lines: List<LyricLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var low = 0
    var high = lines.lastIndex
    var answer = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (lines[mid].timeMs <= positionMs) {
            answer = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return answer
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> "%.2f GB".format(gb)
        mb >= 1.0 -> "%.1f MB".format(mb)
        else -> "%.0f KB".format(kb)
    }
}
