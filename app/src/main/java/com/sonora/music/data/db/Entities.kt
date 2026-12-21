package com.sonora.music.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sonora.music.domain.Song

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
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
    val year: String? = null,
    val isLiked: Boolean = false,
    val likedAt: Long = 0L,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L
) {
    fun toDomain(): Song = Song(
        id = id,
        title = title,
        artist = artist,
        artistId = artistId,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        thumbnailUrl = thumbnailUrl,
        isExplicit = isExplicit,
        isLocal = isLocal,
        localUri = localUri,
        year = year
    )

    companion object {
        fun fromDomain(song: Song, isLiked: Boolean = false, likedAt: Long = 0L): SongEntity =
            SongEntity(
                id = song.id,
                title = song.title,
                artist = song.artist,
                artistId = song.artistId,
                album = song.album,
                albumId = song.albumId,
                durationMs = song.durationMs,
                thumbnailUrl = song.thumbnailUrl,
                isExplicit = song.isExplicit,
                isLocal = song.isLocal,
                localUri = song.localUri,
                year = song.year,
                isLiked = isLiked,
                likedAt = likedAt
            )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val thumbnailUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRemote: Boolean = false
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: String,
    val songId: String,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0L,
    val songId: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val songId: String,
    val syncedLrc: String? = null,
    val plainLyrics: String? = null,
    val isInstrumental: Boolean = false,
    val source: String = "LRCLIB",
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val songId: String,
    val filePath: String,
    val sizeBytes: Long = 0L,
    val downloadedAt: Long = System.currentTimeMillis()
)
