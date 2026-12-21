package com.sonora.music.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class PlaylistWithCount(
    val id: String,
    val name: String,
    val description: String,
    val thumbnailUrl: String?,
    val createdAt: Long,
    val isRemote: Boolean,
    val songCount: Int
)

@Dao
interface SongDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(song: SongEntity): Long

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SongEntity?>

    @Query("SELECT isLiked FROM songs WHERE id = :id LIMIT 1")
    fun observeIsLiked(id: String): Flow<Boolean?>

    @Query("SELECT * FROM songs WHERE isLiked = 1 ORDER BY likedAt DESC")
    fun observeLikedSongs(): Flow<List<SongEntity>>

    @Query("SELECT id FROM songs WHERE isLiked = 1")
    fun observeLikedSongIds(): Flow<List<String>>

    @Query("UPDATE songs SET isLiked = :liked, likedAt = :timestamp WHERE id = :id")
    suspend fun setLiked(id: String, liked: Boolean, timestamp: Long)

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun incrementPlayCount(id: String, timestamp: Long)

    @Query("UPDATE songs SET title = :title, artist = :artist, thumbnailUrl = COALESCE(:thumbnailUrl, thumbnailUrl), durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END WHERE id = :id")
    suspend fun refreshMetadata(id: String, title: String, artist: String, thumbnailUrl: String?, durationMs: Long)

    @Query("SELECT * FROM songs WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int = 30): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedAt DESC LIMIT :limit")
    fun observeMostPlayed(limit: Int = 20): Flow<List<SongEntity>>

    @Transaction
    suspend fun upsertPreservingState(song: SongEntity) {
        val inserted = insertIgnore(song)
        if (inserted == -1L) {
            refreshMetadata(song.id, song.title, song.artist, song.thumbnailUrl, song.durationMs)
        }
    }
}

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :id")
    suspend fun updatePlaylist(id: String, name: String, description: String)

    @Query("UPDATE playlists SET thumbnailUrl = :thumbnailUrl WHERE id = :id")
    suspend fun updateThumbnail(id: String, thumbnailUrl: String?)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylistById(id: String): PlaylistEntity?

    @Query(
        """
        SELECT p.id, p.name, p.description,
               COALESCE(p.thumbnailUrl, (
                   SELECT s.thumbnailUrl FROM playlist_songs ps
                   JOIN songs s ON s.id = ps.songId
                   WHERE ps.playlistId = p.id AND s.thumbnailUrl IS NOT NULL
                   ORDER BY ps.position ASC LIMIT 1
               )) AS thumbnailUrl,
               p.createdAt, p.isRemote,
               (SELECT COUNT(*) FROM playlist_songs ps WHERE ps.playlistId = p.id) AS songCount
        FROM playlists p
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylistsWithCount(): Flow<List<PlaylistWithCount>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSongToPlaylist(ref: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: String): Int

    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN playlist_songs ps ON ps.songId = s.id
        WHERE ps.playlistId = :playlistId
        ORDER BY ps.position ASC, ps.addedAt ASC
        """
    )
    fun observeSongsForPlaylist(playlistId: String): Flow<List<SongEntity>>

    @Query("SELECT playlistId FROM playlist_songs WHERE songId = :songId")
    fun observePlaylistIdsContaining(songId: String): Flow<List<String>>
}

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(entry: PlayHistoryEntity)

    @Query("DELETE FROM play_history")
    suspend fun clearAll()
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics_cache WHERE songId = :songId LIMIT 1")
    suspend fun getBySongId(songId: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LyricsCacheEntity)

    @Query("DELETE FROM lyrics_cache")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity)

    @Query("SELECT * FROM downloads WHERE songId = :songId LIMIT 1")
    suspend fun getBySongId(songId: String): DownloadEntity?

    @Query("DELETE FROM downloads WHERE songId = :songId")
    suspend fun deleteBySongId(songId: String)

    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN downloads d ON d.songId = s.id
        ORDER BY d.downloadedAt DESC
        """
    )
    fun observeDownloadedSongs(): Flow<List<SongEntity>>

    @Query("SELECT songId FROM downloads")
    fun observeDownloadedIds(): Flow<List<String>>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM downloads")
    fun observeTotalDownloadBytes(): Flow<Long>
}
