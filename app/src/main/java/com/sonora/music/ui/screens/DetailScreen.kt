package com.sonora.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sonora.music.domain.DetailType
import com.sonora.music.domain.Song
import com.sonora.music.ui.DetailUiState
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.components.SongRow
import com.sonora.music.ui.theme.LocalSonoraColors

@Composable
fun DetailScreen(
    detailState: DetailUiState,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayAll: (List<Song>, Int, String, Boolean) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onEditPlaylist: (String, String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            detailState.isLoading -> {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = extra.accent)
                }
            }
            detailState.error != null && detailState.data == null -> {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                }
                ErrorStateView(message = detailState.error, onRetry = onRetry)
            }
            detailState.data != null -> {
                val data = detailState.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
                ) {
                    // Hero Header
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to extra.accent.copy(alpha = 0.24f),
                                        1f to Color.Transparent
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(onClick = onBack) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                                    }
                                    if (data.isUserCreated) {
                                        Row {
                                            IconButton(onClick = { onEditPlaylist(data.id, data.title, data.description.orEmpty()) }) {
                                                Icon(Icons.Rounded.Edit, "Rename playlist")
                                            }
                                            IconButton(onClick = { onDeletePlaylist(data.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }

                                ArtworkImage(
                                    url = data.thumbnailUrl,
                                    contentDescription = data.title,
                                    modifier = Modifier
                                        .size(196.dp)
                                        .shadow(20.dp, if (data.type == DetailType.ARTIST) CircleShape else RoundedCornerShape(20.dp)),
                                    shape = if (data.type == DetailType.ARTIST) CircleShape else RoundedCornerShape(20.dp),
                                    iconSize = 54.dp,
                                    isArtist = data.type == DetailType.ARTIST
                                )

                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = data.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (data.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = data.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extra.textMuted,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                                data.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extra.textMuted.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }

                                if (data.songs.isNotEmpty()) {
                                    Spacer(Modifier.height(18.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Button(
                                            onClick = { onPlayAll(data.songs, 0, data.title, false) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = extra.accent),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Play")
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayAll(data.songs, 0, data.title, true) },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Shuffle")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                            }
                        }
                    }

                    if (data.songs.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.MusicNote,
                                title = "No songs here yet",
                                subtitle = when (data.type) {
                                    DetailType.LIKED -> "Tap the heart icon on any track to save it here."
                                    DetailType.DOWNLOADS -> "Download songs from the options menu for offline listening."
                                    else -> "Add tracks from Search or Home to get started."
                                }
                            )
                        }
                    } else {
                        itemsIndexed(data.songs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                            SongRow(
                                song = song,
                                indexNumber = if (data.type == DetailType.ALBUM) idx + 1 else null,
                                isCurrent = song.id == currentSongId,
                                isPlaying = isPlaying,
                                isDownloaded = song.id in downloadedIds,
                                onClick = { onPlayAll(data.songs, idx, data.title, false) },
                                onMoreClick = { onSongMore(song) }
                            )
                        }
                    }

                    // Artist Albums rail
                    if (data.relatedAlbums.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(20.dp))
                            SectionHeader(title = "Albums & Releases")
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(data.relatedAlbums, key = { it.browseId }) { album ->
                                    Column(
                                        modifier = Modifier
                                            .width(146.dp)
                                            .clickable { onOpenAlbum(album.browseId) }
                                    ) {
                                        ArtworkImage(
                                            url = album.thumbnailUrl,
                                            contentDescription = album.title,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        album.year?.let {
                                            Text(it, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
