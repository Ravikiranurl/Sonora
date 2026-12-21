package com.sonora.music.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sonora.music.domain.DetailType
import com.sonora.music.domain.SearchFilter
import com.sonora.music.domain.Song
import com.sonora.music.ui.SearchUiState
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.components.SongRow
import com.sonora.music.ui.theme.LocalSonoraColors

@Composable
fun SearchScreen(
    searchState: SearchUiState,
    recentSearches: List<String>,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onFilterSelect: (SearchFilter) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenDetail: (String, DetailType) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Search",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))

        // Clean Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(50.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f))
                .border(1.dp, extra.hairline, CircleShape)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = extra.textMuted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchState.query.isEmpty()) {
                    Text(
                        text = "Songs, artists, albums, playlists...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.textMuted
                    )
                }
                BasicTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(extra.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearch(searchState.query)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchState.query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Close, "Clear", tint = extra.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                val selected = searchState.activeFilter == filter
                Surface(
                    shape = CircleShape,
                    color = if (selected) extra.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .border(1.dp, if (selected) extra.accent else extra.hairline, CircleShape)
                        .clip(CircleShape)
                        .clickable { onFilterSelect(filter) }
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            )
        ) {
            // Instant Suggestions
            if (!searchState.hasSearched && searchState.suggestions.isNotEmpty()) {
                items(searchState.suggestions) { suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                keyboard?.hide()
                                onSearch(suggestion)
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Rounded.NorthWest,
                            null,
                            tint = extra.textMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onQueryChange(suggestion) }
                        )
                    }
                }
            } else if (!searchState.hasSearched && searchState.query.isBlank() && searchState.activeFilter != SearchFilter.LOCAL) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Recent searches", style = MaterialTheme.typography.titleMedium, color = extra.textMuted)
                            TextButton(onClick = onClearRecents) { Text("Clear all") }
                        }
                    }
                    items(recentSearches) { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboard?.hide()
                                    onSearch(term)
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(term, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveRecent(term) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = "Find your next track",
                            subtitle = "Search YouTube Music ad-free or switch to \"On Device\" for local audio."
                        )
                    }
                }
            } else if (searchState.isSearching) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = extra.accent, strokeWidth = 2.5.dp)
                    }
                }
            } else if (searchState.error != null) {
                item {
                    ErrorStateView(
                        message = searchState.error,
                        onRetry = { onSearch(searchState.query) }
                    )
                }
            } else if (searchState.results.isEmpty) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No results found",
                        subtitle = if (searchState.activeFilter == SearchFilter.LOCAL) {
                            "No matching audio files on your device."
                        } else {
                            "Try a different keyword or filter."
                        }
                    )
                }
            } else {
                val res = searchState.results

                if (res.songs.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Songs", modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(res.songs, key = { "song_${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onPlaySong(song) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }

                if (res.artists.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Artists", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    }
                    items(res.artists, key = { "artist_${it.browseId}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(artist.browseId, DetailType.ARTIST) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                url = artist.thumbnailUrl,
                                contentDescription = artist.name,
                                modifier = Modifier.size(52.dp),
                                shape = CircleShape,
                                isArtist = true
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                artist.subscribers?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (res.albums.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Albums", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    }
                    items(res.albums, key = { "album_${it.browseId}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(album.browseId, DetailType.ALBUM) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                url = album.thumbnailUrl,
                                contentDescription = album.title,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(album.artist.takeIf { it.isNotBlank() }, album.year).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (res.playlists.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Playlists", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    }
                    items(res.playlists, key = { "pl_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(pl.id, DetailType.PLAYLIST) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                url = pl.thumbnailUrl,
                                contentDescription = pl.title,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (pl.subtitle.isNotBlank()) {
                                    Text(pl.subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
