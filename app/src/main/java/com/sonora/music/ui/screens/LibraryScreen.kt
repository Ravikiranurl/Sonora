package com.sonora.music.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sonora.music.data.db.PlaylistWithCount
import com.sonora.music.domain.Song
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.SongRow
import com.sonora.music.ui.theme.LocalSonoraColors

private enum class LibraryTab(val label: String) {
    OVERVIEW("All"),
    PLAYLISTS("Playlists"),
    LOCAL("On Device"),
    HISTORY("History")
}

@Composable
fun LibraryScreen(
    likedCount: Int,
    downloadCount: Int,
    playlists: List<PlaylistWithCount>,
    localSongs: List<Song>,
    recentlyPlayed: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: PaddingValues,
    onCreatePlaylist: () -> Unit,
    onOpenLiked: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onScanLocal: () -> Unit,
    onPlaySong: (Song, List<Song>, String) -> Unit,
    onSongMore: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalSonoraColors.current
    var activeTab by remember { mutableStateOf(LibraryTab.OVERVIEW) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) onScanLocal()
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) onScanLocal()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Library", style = MaterialTheme.typography.displaySmall)
                IconButton(
                    onClick = onCreatePlaylist,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extra.accent.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.Add, "New playlist", tint = extra.accent)
                }
            }
        }

        // Filter pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryTab.entries) { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = CircleShape,
                        color = if (selected) extra.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .border(1.dp, if (selected) extra.accent else extra.hairline, CircleShape)
                            .clip(CircleShape)
                            .clickable { activeTab = tab }
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        when (activeTab) {
            LibraryTab.OVERVIEW -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LibraryFeatureCard(
                            title = "Liked Songs",
                            subtitle = "$likedCount tracks",
                            icon = Icons.Rounded.Favorite,
                            gradientColors = listOf(extra.accent.copy(alpha = 0.5f), extra.surfaceElevated),
                            onClick = onOpenLiked,
                            modifier = Modifier.weight(1f)
                        )
                        LibraryFeatureCard(
                            title = "Downloads",
                            subtitle = "$downloadCount offline",
                            icon = Icons.Rounded.DownloadDone,
                            gradientColors = listOf(Color(0xFF1E3A5F).copy(alpha = 0.65f), extra.surfaceElevated),
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Playlists Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Your Playlists", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${playlists.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = extra.textMuted
                        )
                    }
                }
                if (playlists.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            title = "No playlists yet",
                            subtitle = "Create a custom playlist to organize your favorite tracks.",
                            actionLabel = "Create playlist",
                            onAction = onCreatePlaylist
                        )
                    }
                } else {
                    items(playlists, key = { it.id }) { pl ->
                        PlaylistListRow(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                    }
                }

                // Recently played preview
                if (recentlyPlayed.isNotEmpty()) {
                    item {
                        Text(
                            text = "Recently Played",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )
                    }
                    items(recentlyPlayed.take(6), key = { "lib_recent_${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onPlaySong(song, recentlyPlayed, "Recently Played") },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                if (playlists.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            title = "Build your collection",
                            subtitle = "Tap below to create your first playlist.",
                            actionLabel = "New playlist",
                            onAction = onCreatePlaylist
                        )
                    }
                } else {
                    items(playlists, key = { it.id }) { pl ->
                        PlaylistListRow(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                    }
                }
            }

            LibraryTab.LOCAL -> {
                if (!hasAudioPermission) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Play local music",
                            subtitle = "Allow audio permission so Sonora can display MP3, FLAC, and M4A files saved on your phone.",
                            actionLabel = "Grant permission",
                            onAction = { permissionLauncher.launch(audioPermission) }
                        )
                    }
                } else if (localSongs.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "No local tracks found",
                            subtitle = "Songs stored on your device will appear here.",
                            actionLabel = "Rescan",
                            onAction = onScanLocal
                        )
                    }
                } else {
                    items(localSongs, key = { it.id }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            onClick = { onPlaySong(song, localSongs, "On Device") },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (recentlyPlayed.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.History,
                            title = "No listening history",
                            subtitle = "Tracks you play will show up here automatically."
                        )
                    }
                } else {
                    items(recentlyPlayed, key = { "hist_${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onPlaySong(song, recentlyPlayed, "History") },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    Column(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, extra.hairline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun PlaylistListRow(
    playlist: PlaylistWithCount,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(
            url = playlist.thumbnailUrl,
            contentDescription = playlist.name,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${playlist.songCount} ${if (playlist.songCount == 1) "song" else "songs"}",
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted
            )
        }
    }
}
