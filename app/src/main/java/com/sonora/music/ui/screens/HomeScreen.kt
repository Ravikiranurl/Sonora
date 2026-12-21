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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sonora.music.domain.HomeShelfItem
import com.sonora.music.domain.Song
import com.sonora.music.ui.HomeUiState
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.LoadingShimmerCards
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.components.ShelfItemCard
import com.sonora.music.ui.theme.LocalSonoraColors
import java.util.Calendar

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentlyPlayed: List<Song>,
    currentSongId: String?,
    bottomPadding: PaddingValues,
    onMoodClick: (String?) -> Unit,
    onShelfItemClick: (HomeShelfItem) -> Unit,
    onPlaySong: (Song) -> Unit,
    onQuickSearchClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            in 18..22 -> "Good evening"
            else -> "Late night listening"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Editorial Top Header with subtle ambient glow
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to extra.accent.copy(alpha = 0.14f),
                            1f to Color.Transparent
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh feed",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onQuickSearchClick,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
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

        // Quick Resume 2-column grid from listening history
        if (recentlyPlayed.isNotEmpty() && homeState.selectedMoodParams == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Jump back in")
                    val quickItems = recentlyPlayed.take(6).chunked(2)
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickItems.forEach { pair ->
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

        // Loading / Error / Live InnerTube Sections
        when {
            homeState.isLoading -> {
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
                items(homeState.sections, key = { "${it.title}_${it.items.size}" }) { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = section.title, subtitle = section.subtitle)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(section.items, key = { "${section.title}_${it.id}" }) { shelfItem ->
                                ShelfItemCard(
                                    item = shelfItem,
                                    onClick = { onShelfItemClick(shelfItem) }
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
private fun MoodPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Surface(
        shape = CircleShape,
        color = if (selected) extra.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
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
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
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
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isCurrent) extra.accent.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            )
            .border(
                1.dp,
                if (isCurrent) extra.accent.copy(alpha = 0.5f) else extra.hairline,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(
            url = song.thumbnailUrl,
            contentDescription = song.title,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
            iconSize = 20.dp
        )
        Spacer(Modifier.width(10.dp))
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
