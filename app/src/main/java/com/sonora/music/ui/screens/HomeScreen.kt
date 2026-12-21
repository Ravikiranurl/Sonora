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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sonora.music.domain.HomeShelfItem
import com.sonora.music.domain.ShelfItemType
import com.sonora.music.domain.Song
import com.sonora.music.ui.HomeUiState
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EqualizerBars
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.LoadingShimmerCards
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.theme.LocalSonoraColors

private enum class HomeFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums")
}

/**
 * Ultra-fast, crisp, zero-blur OLED Home screen dedicated strictly to **Songs** and **Albums**.
 * No greeting, no clutter, instant haptic filtering.
 */
@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentlyPlayed: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    accountAvatarUrl: String?,
    isSignedIn: Boolean,
    bottomPadding: PaddingValues,
    onShelfItemClick: (HomeShelfItem) -> Unit,
    onPlaySong: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onQuickSearchClick: () -> Unit,
    onAccountClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    var filter by remember { mutableStateOf(HomeFilter.ALL) }

    val allSongs = remember(homeState.sections, recentlyPlayed) {
        val feedSongs = homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.SONG }
            .map { it.toSong() }
        (recentlyPlayed + feedSongs).distinctBy { it.id }
    }

    val allAlbums = remember(homeState.sections) {
        homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.ALBUM }
            .distinctBy { it.id }
    }

    val quickSongs = remember(allSongs) { allSongs.take(6) }
    val trackList = remember(allSongs, quickSongs, filter) {
        if (filter == HomeFilter.SONGS) allSongs
        else {
            val quickIds = quickSongs.map { it.id }.toSet()
            allSongs.filterNot { it.id in quickIds }.take(20)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal crisp brand bar (NO greeting)
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sonora",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickSearchClick()
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (isSignedIn) 1.5.dp else 0.75.dp,
                                color = if (isSignedIn) extra.accent else extra.hairline,
                                shape = CircleShape
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAccountClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSignedIn && !accountAvatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = accountAvatarUrl,
                                contentDescription = "Account",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Account",
                                tint = if (isSignedIn) extra.accent else extra.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Crisp 3-pill filter row: All | Songs | Albums
        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeFilter.entries.forEach { tab ->
                    val selected = filter == tab
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.onBackground
                                else extra.surfaceElevated
                            )
                            .border(
                                0.6.dp,
                                if (selected) MaterialTheme.colorScheme.onBackground else extra.hairline,
                                CircleShape
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filter = tab
                            }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        when {
            homeState.isLoading && homeState.sections.isEmpty() -> {
                item(key = "loading") { LoadingShimmerCards() }
            }
            homeState.error != null && homeState.sections.isEmpty() -> {
                item(key = "error") { ErrorStateView(message = homeState.error, onRetry = onRetry) }
            }
            else -> {
                // Quick 2×3 Music grid (All view only)
                if (filter == HomeFilter.ALL && quickSongs.isNotEmpty()) {
                    item(key = "quick_grid") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickSongs.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { song ->
                                        FastQuickTile(
                                            song = song,
                                            isCurrent = song.id == currentSongId,
                                            isPlaying = isPlaying,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlaySong(song)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Albums Section
                if (filter != HomeFilter.SONGS && allAlbums.isNotEmpty()) {
                    item(key = "albums_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "Albums")
                            if (filter == HomeFilter.ALBUMS) {
                                // Clean 2-column album grid when Albums filter is active
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    allAlbums.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            pair.forEach { album ->
                                                AlbumCard(
                                                    item = album,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onShelfItemClick(album)
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(allAlbums.take(16), key = { "alb_${it.id}" }) { album ->
                                        AlbumCard(
                                            item = album,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onShelfItemClick(album)
                                            },
                                            modifier = Modifier.width(148.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Songs List
                if (filter != HomeFilter.ALBUMS && trackList.isNotEmpty()) {
                    item(key = "songs_header") {
                        SectionHeader(title = if (filter == HomeFilter.SONGS) "All Songs" else "Songs")
                    }
                    itemsIndexed(trackList, key = { idx, s -> "trk_${s.id}_$idx" }) { idx, song ->
                        val isCurrent = song.id == currentSongId
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlaySong(song)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(50.dp)) {
                                    ArtworkImage(
                                        url = song.thumbnailUrl,
                                        contentDescription = song.title,
                                        modifier = Modifier.fillMaxSize(),
                                        shape = RoundedCornerShape(8.dp),
                                        iconSize = 18.dp
                                    )
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.Black.copy(alpha = 0.52f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            EqualizerBars(extra.accent, isPlaying)
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) extra.accent else MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(1.dp))
                                    Text(
                                        text = song.displayArtist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extra.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (song.formattedDuration.isNotEmpty()) {
                                    Text(
                                        text = song.formattedDuration,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.textMuted,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSongMore(song)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Options",
                                        tint = extra.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < trackList.lastIndex) {
                                HorizontalDivider(
                                    color = extra.hairline.copy(alpha = 0.55f),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 78.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FastQuickTile(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isCurrent) extra.accent.copy(alpha = 0.16f) else extra.surfaceElevated)
            .border(
                width = 0.6.dp,
                color = if (isCurrent) extra.accent.copy(alpha = 0.45f) else extra.hairline,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(52.dp)) {
            ArtworkImage(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                iconSize = 18.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBars(color = extra.accent, isPlaying = isPlaying)
                }
            }
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.labelLarge,
            color = if (isCurrent) extra.accent else MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

@Composable
private fun AlbumCard(
    item: HomeShelfItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        ArtworkImage(
            url = item.thumbnailUrl,
            contentDescription = item.title,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(0.6.dp, extra.hairline, RoundedCornerShape(10.dp)),
            shape = RoundedCornerShape(10.dp),
            iconSize = 32.dp
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
