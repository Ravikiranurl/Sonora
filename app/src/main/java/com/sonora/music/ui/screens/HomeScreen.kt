package com.sonora.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sonora.music.domain.HomeShelfItem
import com.sonora.music.domain.ShelfItemType
import com.sonora.music.domain.Song
import com.sonora.music.ui.HomeUiState
import com.sonora.music.ui.components.AnimatedEntrance
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EqualizerBars
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.GlassCard
import com.sonora.music.ui.components.LivePulseDot
import com.sonora.music.ui.components.LoadingShimmerCards
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.components.bounceClick
import com.sonora.music.ui.theme.LocalSonoraColors

/**
 * Clean, minimal, professional Home screen dedicated strictly to **Music** and **Albums**.
 * No greeting, no mood chips, no shortcut clutter, no promo bento grids.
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

    // Strictly separate Music (songs) and Albums from live feed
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
    val primaryAlbums = remember(allAlbums) { allAlbums.take(12) }
    val moreAlbums = remember(allAlbums) { allAlbums.drop(12).take(12) }
    val trackList = remember(allSongs, quickSongs) {
        val quickIds = quickSongs.map { it.id }.toSet()
        allSongs.filterNot { it.id in quickIds }.take(18)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 10.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Minimal Brand Header (no greeting)
        item {
            AnimatedEntrance(delayMs = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LivePulseDot(color = extra.accent)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = "Sonora",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlassCard(
                            shape = CircleShape,
                            tint = Color.White.copy(alpha = 0.07f),
                            borderAlpha = 0.14f,
                            modifier = Modifier
                                .size(38.dp)
                                .bounceClick(pressedScale = 0.9f, onClick = onQuickSearchClick)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.dp,
                                    color = if (isSignedIn) extra.accent else Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape
                                )
                                .background(Color.White.copy(alpha = 0.07f))
                                .bounceClick(pressedScale = 0.9f, onClick = onAccountClick),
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
                                    tint = if (isSignedIn) extra.accent else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        when {
            homeState.isLoading && homeState.sections.isEmpty() -> {
                item { LoadingShimmerCards() }
            }
            homeState.error != null && homeState.sections.isEmpty() -> {
                item { ErrorStateView(message = homeState.error, onRetry = onRetry) }
            }
            else -> {
                // 1. Compact Music Grid (Quick Picks)
                if (quickSongs.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 40) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(title = "Music")
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickSongs.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { song ->
                                                CompactMusicTile(
                                                    song = song,
                                                    isCurrent = song.id == currentSongId,
                                                    isPlaying = isPlaying,
                                                    onClick = { onPlaySong(song) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Clean Albums Horizontal Rail
                if (primaryAlbums.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 80) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(title = "Albums")
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(primaryAlbums, key = { "alb_${it.id}" }) { album ->
                                        CleanAlbumCard(
                                            item = album,
                                            onClick = { onShelfItemClick(album) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Clean Vertical Track List
                if (trackList.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 110) {
                            SectionHeader(title = "Tracks")
                        }
                    }
                    item {
                        AnimatedEntrance(delayMs = 130) {
                            GlassCard(
                                shape = RoundedCornerShape(22.dp),
                                fillAlpha = 0.52f,
                                borderAlpha = 0.1f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    trackList.forEachIndexed { idx, song ->
                                        val isCurrent = song.id == currentSongId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .bounceClick(pressedScale = 0.985f) { onPlaySong(song) }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(modifier = Modifier.size(50.dp)) {
                                                ArtworkImage(
                                                    url = song.thumbnailUrl,
                                                    contentDescription = song.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    shape = RoundedCornerShape(10.dp),
                                                    iconSize = 20.dp
                                                )
                                                if (isCurrent) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(RoundedCornerShape(10.dp))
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
                                                    color = extra.textMuted.copy(alpha = 0.75f),
                                                    modifier = Modifier.padding(end = 2.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onSongMore(song) },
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
                                                color = Color.White.copy(alpha = 0.055f),
                                                thickness = 0.5.dp,
                                                modifier = Modifier.padding(start = 74.dp, end = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. More Albums & Singles Rail
                if (moreAlbums.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "More Albums")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(moreAlbums, key = { "malb_${it.id}" }) { album ->
                                    CleanAlbumCard(
                                        item = album,
                                        onClick = { onShelfItemClick(album) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMusicTile(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    GlassCard(
        shape = RoundedCornerShape(14.dp),
        tint = if (isCurrent) extra.accent.copy(alpha = 0.18f) else Color.Unspecified,
        borderAlpha = if (isCurrent) 0.36f else 0.1f,
        fillAlpha = 0.58f,
        modifier = modifier
            .height(58.dp)
            .bounceClick(pressedScale = 0.96f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(58.dp)) {
                ArtworkImage(
                    url = song.thumbnailUrl,
                    contentDescription = song.title,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
                    iconSize = 18.dp
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerBars(color = extra.accent, isPlaying = isPlaying)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrent) extra.accent else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.displayArtist,
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CleanAlbumCard(
    item: HomeShelfItem,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Column(
        modifier = Modifier
            .width(152.dp)
            .bounceClick(pressedScale = 0.96f, onClick = onClick)
    ) {
        GlassCard(
            shape = RoundedCornerShape(16.dp),
            borderAlpha = 0.14f,
            fillAlpha = 0.35f,
            elevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            ArtworkImage(
                url = item.thumbnailUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                iconSize = 36.dp
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.subtitle.isNotBlank()) {
            Spacer(Modifier.height(1.dp))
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
