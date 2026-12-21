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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.LoadingShimmerCards
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.components.ShelfItemCard
import com.sonora.music.ui.components.SongRow
import com.sonora.music.ui.theme.LocalSonoraColors
import java.util.Calendar

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentlyPlayed: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    accountAvatarUrl: String?,
    isSignedIn: Boolean,
    bottomPadding: PaddingValues,
    onMoodClick: (String?) -> Unit,
    onShelfItemClick: (HomeShelfItem) -> Unit,
    onPlaySong: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onQuickSearchClick: () -> Unit,
    onAccountClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            in 18..22 -> "Good evening"
            else -> "Late night vibes"
        }
    }

    // Build guaranteed non-empty playable song pool for Featured Spotlight, Quick Picks & Top Picks
    val allFeedSongs = remember(homeState.sections) {
        homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.SONG }
            .distinctBy { it.id }
            .map { it.toSong() }
    }

    val featuredItem = remember(homeState.sections, homeState.selectedMoodParams) {
        if (homeState.selectedMoodParams == null) {
            homeState.sections
                .flatMap { it.items }
                .firstOrNull { it.type == ShelfItemType.SONG && !it.thumbnailUrl.isNullOrBlank() }
                ?: homeState.sections.flatMap { it.items }.firstOrNull()
        } else {
            homeState.sections.flatMap { it.items }.firstOrNull()
        }
    }

    val quickPicks = remember(recentlyPlayed, allFeedSongs) {
        val combined = (recentlyPlayed + allFeedSongs).distinctBy { it.id }
        combined.take(6)
    }

    val quickListSongs = remember(allFeedSongs, quickPicks) {
        val quickIds = quickPicks.map { it.id }.toSet()
        val remaining = allFeedSongs.filterNot { it.id in quickIds }
        (if (remaining.size >= 5) remaining else allFeedSongs).take(5)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 6.dp,
            bottom = bottomPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Compact Editorial Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to extra.accent.copy(alpha = 0.16f),
                            1f to Color.Transparent
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "SONORA",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh feed",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onQuickSearchClick,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSignedIn) extra.accent.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                )
                                .clickable(onClick = onAccountClick),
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
                                    contentDescription = if (isSignedIn) "Account" else "Sign in",
                                    tint = if (isSignedIn) extra.accent else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mood filter chips
        if (homeState.moods.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        MoodPill(
                            label = "For you",
                            selected = homeState.selectedMoodParams == null,
                            onClick = { onMoodClick(null) }
                        )
                    }
                    items(homeState.moods, key = { it.params }) { mood ->
                        MoodPill(
                            label = mood.title,
                            selected = homeState.selectedMoodParams == mood.params,
                            onClick = { onMoodClick(mood.params) }
                        )
                    }
                }
            }
        }

        // Loading / Error / Lush Full Content
        when {
            homeState.isLoading && homeState.sections.isEmpty() -> {
                item { LoadingShimmerCards() }
            }
            homeState.error != null && homeState.sections.isEmpty() -> {
                item {
                    ErrorStateView(
                        message = homeState.error,
                        onRetry = onRetry
                    )
                }
            }
            else -> {
                // Featured Hero Spotlight Card (eliminates dead top space immediately!)
                if (featuredItem != null) {
                    item {
                        FeaturedHeroCard(
                            item = featuredItem,
                            onPlay = { onShelfItemClick(featuredItem) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // Quick Picks 2-column grid (always filled from history + live feed)
                if (quickPicks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = if (recentlyPlayed.isNotEmpty()) "Jump back in" else "Quick picks"
                            )
                            val rows = quickPicks.chunked(2)
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rows.forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { song ->
                                            QuickResumeTile(
                                                song = song,
                                                isCurrent = song.id == currentSongId,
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

                // First 2 Carousels (e.g. Home / Top Trending)
                val firstBatch = homeState.sections.take(2)
                items(firstBatch, key = { "first_${it.title}_${it.items.size}" }) { section ->
                    CarouselSectionBlock(section.title, section.subtitle, section.items, onShelfItemClick)
                }

                // Inline Playable Track List ("Hot Right Now") for instant 1-tap listening
                if (quickListSongs.isNotEmpty()) {
                    item {
                        Column {
                            SectionHeader(
                                title = "Hot right now",
                                subtitle = "Tap any track to stream instantly",
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            quickListSongs.forEach { song ->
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
                    }
                }

                // Remaining Carousels (New Albums & Singles, Trending, New Music Videos, etc.)
                val remainingBatch = homeState.sections.drop(2)
                items(remainingBatch, key = { "rest_${it.title}_${it.items.size}" }) { section ->
                    CarouselSectionBlock(section.title, section.subtitle, section.items, onShelfItemClick)
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroCard(
    item: HomeShelfItem,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(extra.surfaceElevated)
            .border(1.dp, extra.hairline, RoundedCornerShape(22.dp))
            .clickable(onClick = onPlay)
    ) {
        if (!item.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Rich dark scrim for effortless readability on AMOLED
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.88f),
                        0.55f to Color.Black.copy(alpha = 0.62f),
                        1.0f to extra.accent.copy(alpha = 0.25f)
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = extra.accent.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = "FEATURED NOW",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.accent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extra.accent,
                        contentColor = Color(0xFF0A0A0D)
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Play now", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            ArtworkImage(
                url = item.thumbnailUrl,
                contentDescription = item.title,
                modifier = Modifier.size(116.dp),
                shape = RoundedCornerShape(16.dp),
                iconSize = 36.dp
            )
        }
    }
}

@Composable
private fun CarouselSectionBlock(
    title: String,
    subtitle: String?,
    items: List<HomeShelfItem>,
    onShelfItemClick: (HomeShelfItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = title, subtitle = subtitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${title}_${it.id}" }) { shelfItem ->
                ShelfItemCard(
                    item = shelfItem,
                    onClick = { onShelfItemClick(shelfItem) }
                )
            }
        }
    }
}

@Composable
private fun MoodPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Surface(
        shape = CircleShape,
        color = if (selected) extra.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        modifier = Modifier
            .border(
                width = 1.dp,
                color = if (selected) extra.accent else extra.hairline,
                shape = CircleShape
            )
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun QuickResumeTile(
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isCurrent) extra.accent.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)
            )
            .border(
                1.dp,
                if (isCurrent) extra.accent.copy(alpha = 0.55f) else extra.hairline,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(
            url = song.thumbnailUrl,
            contentDescription = song.title,
            modifier = Modifier.size(54.dp),
            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
            iconSize = 20.dp
        )
        Spacer(Modifier.width(9.dp))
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
