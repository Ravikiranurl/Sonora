package com.sonora.music.data

import com.sonora.music.data.db.PlayHistoryEntity
import com.sonora.music.data.db.PlaylistEntity
import com.sonora.music.data.db.PlaylistSongCrossRef
import com.sonora.music.data.db.PlaylistWithCount
import com.sonora.music.data.db.SongEntity
import com.sonora.music.data.db.SonoraDatabase
import com.sonora.music.data.download.OfflineDownloadManager
import com.sonora.music.data.innertube.HomeFeedResult
import com.sonora.music.data.innertube.InnerTubeClient
import com.sonora.music.data.innertube.YouTubeAccountInfo
import com.sonora.music.data.local.LocalMusicRepository
import com.sonora.music.data.lyrics.LyricsClient
import com.sonora.music.data.prefs.AppPreferences
import com.sonora.music.data.prefs.UserSettings
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.DetailPageData
import com.sonora.music.domain.DownloadInfo
import com.sonora.music.domain.LyricsResult
import com.sonora.music.domain.SearchFilter
import com.sonora.music.domain.SearchResults
import com.sonora.music.domain.Song
import com.sonora.music.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

class MusicRepository(
    private val db: SonoraDatabase,
    val innerTube: InnerTubeClient,
    private val lyricsClient: LyricsClient,
    private val localMusicRepo: LocalMusicRepository,
    val downloadManager: OfflineDownloadManager,
    private val prefs: AppPreferences
) {
    val settings: Flow<UserSettings> = prefs.settings

    val likedSongs: Flow<List<Song>> = db.songDao().observeLikedSongs().map { list -> list.map { it.toDomain() } }
    val likedSongIds: Flow<Set<String>> = db.songDao().observeLikedSongIds().map { it.toSet() }
    val recentlyPlayed: Flow<List<Song>> = db.songDao().observeRecentlyPlayed(30).map { list -> list.map { it.toDomain() } }
    val playlists: Flow<List<PlaylistWithCount>> = db.playlistDao().observePlaylistsWithCount()
    val downloadedSongs: Flow<List<Song>> = db.downloadDao().observeDownloadedSongs().map { list -> list.map { it.toDomain() } }
    val downloadedIds: Flow<Set<String>> = downloadManager.downloadedIds.map { it.toSet() }
    val downloadTotalBytes: Flow<Long> = downloadManager.totalBytes
    val activeDownloads: StateFlow<Map<String, DownloadInfo>> = downloadManager.activeDownloads

    suspend fun fetchHome(params: String? = null): HomeFeedResult = innerTube.fetchHome(params)
    suspend fun fetchSearchSuggestions(query: String): List<String> = innerTube.fetchSearchSuggestions(query)
    suspend fun search(query: String, filter: SearchFilter): SearchResults = innerTube.search(query, filter)
    suspend fun fetchRadio(videoId: String): List<Song> = innerTube.fetchNextRadio(videoId)
    suspend fun fetchAlbumOrPlaylist(browseId: String): DetailPageData = innerTube.fetchAlbumOrPlaylist(browseId)
    suspend fun fetchArtist(browseId: String): DetailPageData = innerTube.fetchArtist(browseId)
    suspend fun fetchLyrics(song: Song): LyricsResult = lyricsClient.getLyrics(song)
    suspend fun scanLocalAudio(): List<Song> = localMusicRepo.scanDeviceAudio()

    suspend fun recordPlay(song: Song) {
        val now = System.currentTimeMillis()
        db.songDao().upsertPreservingState(SongEntity.fromDomain(song))
        db.songDao().incrementPlayCount(song.id, now)
        db.historyDao().insert(PlayHistoryEntity(songId = song.id, playedAt = now))
    }

    suspend fun toggleLike(song: Song): Boolean {
        val existing = db.songDao().getById(song.id)
        return if (existing == null) {
            db.songDao().insertIgnore(SongEntity.fromDomain(song, isLiked = true, likedAt = System.currentTimeMillis()))
            true
        } else {
            val newState = !existing.isLiked
            db.songDao().setLiked(song.id, newState, if (newState) System.currentTimeMillis() else 0L)
            newState
        }
    }

    suspend fun createPlaylist(name: String, description: String = ""): String {
        val id = "user_${UUID.randomUUID()}"
        db.playlistDao().insertPlaylist(
            PlaylistEntity(id = id, name = name.trim(), description = description.trim(), isRemote = false)
        )
        return id
    }

    suspend fun renamePlaylist(id: String, name: String, description: String = "") {
        db.playlistDao().updatePlaylist(id, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(id: String) {
        db.playlistDao().deletePlaylist(id)
    }

    suspend fun addSongToPlaylist(playlistId: String, song: Song) {
        db.songDao().upsertPreservingState(SongEntity.fromDomain(song))
        val nextPos = db.playlistDao().nextPosition(playlistId)
        db.playlistDao().addSongToPlaylist(
            PlaylistSongCrossRef(playlistId = playlistId, songId = song.id, position = nextPos)
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) {
        db.playlistDao().removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun getPlaylistMeta(playlistId: String): PlaylistEntity? =
        db.playlistDao().getPlaylistById(playlistId)

    fun observeSongsForPlaylist(playlistId: String): Flow<List<Song>> =
        db.playlistDao().observeSongsForPlaylist(playlistId).map { list -> list.map { it.toDomain() } }

    fun observePlaylistIdsContaining(songId: String): Flow<Set<String>> =
        db.playlistDao().observePlaylistIdsContaining(songId).map { it.toSet() }

    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDynamicAccent(enabled: Boolean) = prefs.setDynamicAccent(enabled)
    suspend fun setAudioQuality(quality: AudioQuality) = prefs.setAudioQuality(quality)
    suspend fun setSkipSilence(enabled: Boolean) = prefs.setSkipSilence(enabled)
    suspend fun setAutoplayRadio(enabled: Boolean) = prefs.setAutoplayRadio(enabled)
    suspend fun setEqSettings(eq: com.sonora.music.playback.EqSettings) = prefs.setEqSettings(eq)
    suspend fun addRecentSearch(query: String) = prefs.addRecentSearch(query)
    suspend fun removeRecentSearch(query: String) = prefs.removeRecentSearch(query)
    suspend fun clearRecentSearches() = prefs.clearRecentSearches()

    suspend fun clearLyricsCache() = db.lyricsDao().clearAll()
    suspend fun clearHistory() = db.historyDao().clearAll()

    fun applyAuthCookie(cookie: String?) {
        innerTube.authCookie = cookie?.takeIf { it.isNotBlank() }
    }

    suspend fun saveYouTubeLogin(cookie: String): YouTubeAccountInfo? {
        innerTube.authCookie = cookie
        val info = runCatching { innerTube.fetchAccountInfo() }.getOrNull()
        prefs.setYouTubeAccount(
            cookie = cookie,
            name = info?.name ?: "YouTube Music Account",
            handle = info?.handle.orEmpty(),
            avatarUrl = info?.avatarUrl
        )
        return info
    }

    suspend fun signOutYouTube() {
        innerTube.authCookie = null
        prefs.clearYouTubeAccount()
    }
}
