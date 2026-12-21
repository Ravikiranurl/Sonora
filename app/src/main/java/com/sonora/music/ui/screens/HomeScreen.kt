package com.sonora.music.ui.screens

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.sonora.music.ui.components.ShelfItemCard
import com.sonora.music.ui.components.bounceClick
import com.sonora.music.ui.theme.LocalSonoraColors
import java.util.Calendar

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentlyPlayed: List<Song>,
    likedCount: Int,
    downloadCount: Int,
    likedIds: Set<String>,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    accountAvatarUrl: String?,
    isSignedIn: Boolean,
    bottomPadding: PaddingValues,
    onMoodClick: (String?) -> Unit,
    onShelfItemClick: (HomeShelfItem) -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayQueue: (List<Song>, String, Boolean) -> Unit,
    onToggleLike: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onQuickSearchClick: () -> Unit,
    onVibeSearch: (String) -> Unit,
    onOpenLiked: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLibrary: () -> Unit,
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
            else -> "Late night session"
        }
    }

    val allFeedSongs = remember(homeState.sections) {
        homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.SONG }
            .distinctBy { it.id }
            .map { it.toSong() }
    }

    val heroItems = remember(homeState.sections) {
        val songsWithArt = homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.SONG && !it.thumbnailUrl.isNullOrBlank() }
            .distinctBy { it.id }
            .take(5)
        if (songsWithArt.isNotEmpty()) songsWithArt
        else homeState.sections.flatMap { it.items }.distinctBy { it.id }.take(5)
    }

    val quickPicks = remember(recentlyPlayed, allFeedSongs) {
        (recentlyPlayed + allFeedSongs).distinctBy { it.id }.take(6)
    }

    val topCharts = remember(allFeedSongs) {
        allFeedSongs.take(8)
    }

    val hotStackSongs = remember(allFeedSongs, quickPicks) {
        val ids = quickPicks.map { it.id }.toSet()
        val fresh = allFeedSongs.filterNot { it.id in ids }
        (if (fresh.size >= 5) fresh else allFeedSongs).take(5)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 6.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Sleek Glass Top Bar
        item {
            AnimatedEntrance(delayMs = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LivePulseDot(color = extra.accent)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "SONORA",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.accent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlassIconCircle(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            onClick = onRetry
                        )
                        GlassIconCircle(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search",
                            onClick = onQuickSearchClick
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.5.dp,
                                    color = if (isSignedIn) extra.accent else Color.White.copy(alpha = 0.2f),
                                    shape = CircleShape
                                )
                                .background(
                                    if (isSignedIn) extra.accent.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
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
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Glass Mood Pills
        if (homeState.moods.isNotEmpty()) {
            item {
                AnimatedEntrance(delayMs = 50) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            GlassMoodChip("For you", homeState.selectedMoodParams == null) { onMoodClick(null) }
                        }
                        items(homeState.moods, key = { it.params }) { mood ->
                            GlassMoodChip(mood.title, homeState.selectedMoodParams == mood.params) { onMoodClick(mood.params) }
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
                // 3. Swipeable Full-Bleed Blurred Glass Hero Pager
                if (heroItems.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 90) {
                            val pagerState = rememberPagerState(pageCount = { heroItems.size })
                            val badges = listOf("FEATURED NOW", "TRENDING #1", "NEW DROP", "ON REPEAT", "EDITOR PICK")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalPager(
                                    state = pagerState,
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    pageSpacing = 12.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) { page ->
                                    val item = heroItems[page]
                                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                                    HeroGlassSlide(
                                        item = item,
                                        badge = badges.getOrElse(page) { "FEATURED" },
                                        isLiked = item.id in likedIds,
                                        pageOffset = pageOffset,
                                        onPlay = { onShelfItemClick(item) },
                                        onLike = {
                                            if (item.type == ShelfItemType.SONG) onToggleLike(item.toSong())
                                        }
                                    )
                                }
                                // Stretching animated pill pagination dots
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(heroItems.size) { index ->
                                        val selected = pagerState.currentPage == index
                                        val dotWidth by animateDpAsState(
                                            targetValue = if (selected) 24.dp else 7.dp,
                                            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                                            label = "heroDotW"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 3.dp)
                                                .height(6.dp)
                                                .width(dotWidth)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) extra.accent
                                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. 4-Tile Glass Shortcut Strip ("Quick Access")
                item {
                    AnimatedEntrance(delayMs = 130) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShortcutGlassTile(
                                icon = Icons.Rounded.AutoAwesome,
                                label = "Surprise",
                                sub = "Shuffle",
                                tint = extra.accent,
                                onClick = {
                                    if (allFeedSongs.isNotEmpty()) {
                                        onPlayQueue(allFeedSongs.shuffled(), "Surprise Mix", true)
                                    } else onQuickSearchClick()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutGlassTile(
                                icon = Icons.Rounded.Favorite,
                                label = "Liked",
                                sub = "$likedCount",
                                tint = Color(0xFFFF6B9D),
                                onClick = onOpenLiked,
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutGlassTile(
                                icon = Icons.Rounded.DownloadDone,
                                label = "Offline",
                                sub = "$downloadCount",
                                tint = Color(0xFF4ADE80),
                                onClick = onOpenDownloads,
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutGlassTile(
                                icon = Icons.Rounded.FolderOpen,
                                label = "Device",
                                sub = "Local",
                                tint = Color(0xFF60A5FA),
                                onClick = onOpenLibrary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 5. Quick Mix 2×3 Frosted Glass Grid
                if (quickPicks.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 170) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = if (recentlyPlayed.isNotEmpty()) "Jump back in" else "Quick picks",
                                    subtitle = "Instant glass-smooth playback"
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickPicks.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { song ->
                                                QuickGlassTile(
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

                // 6. Ranked Editorial "Top Charts" Rail (#1, #2, #3...)
                if (topCharts.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 200) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = "Top charts",
                                    subtitle = "Most played right now"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(topCharts, key = { idx, s -> "chart_${s.id}_$idx" }) { idx, song ->
                                        RankedChartCard(
                                            rank = idx + 1,
                                            song = song,
                                            isCurrent = song.id == currentSongId,
                                            onClick = { onPlaySong(song) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Frosted Glass "Hot Right Now" Track Stack with Play All / Shuffle header
                if (hotStackSongs.isNotEmpty()) {
                    item {
                        AnimatedEntrance(delayMs = 230) {
                            GlassCard(
                                shape = RoundedCornerShape(24.dp),
                                fillAlpha = 0.65f,
                                borderAlpha = 0.18f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.padding(vertical = 14.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Hot right now",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "Tap any track to stream instantly",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = extra.textMuted
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.1f))
                                                    .bounceClick(pressedScale = 0.9f) {
                                                        onPlayQueue(hotStackSongs, "Hot Right Now", true)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(18.dp))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(extra.accent)
                                                    .bounceClick(pressedScale = 0.9f) {
                                                        onPlayQueue(hotStackSongs, "Hot Right Now", false)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, "Play all", tint = Color(0xFF0A0A0D), modifier = Modifier.size(21.dp))
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    hotStackSongs.forEachIndexed { idx, song ->
                                        val isCurrent = song.id == currentSongId
                                        val isLiked = song.id in likedIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .bounceClick(pressedScale = 0.98f) { onPlaySong(song) }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(modifier = Modifier.size(48.dp)) {
                                                ArtworkImage(song.thumbnailUrl, song.title, Modifier.fillMaxSize(), RoundedCornerShape(10.dp), 18.dp)
                                                if (isCurrent) {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.55f)),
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
                                                Text(
                                                    text = song.displayArtist,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = extra.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { onToggleLike(song) }, modifier = Modifier.size(34.dp)) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                                    contentDescription = "Like",
                                                    tint = if (isLiked) extra.accent else extra.textMuted,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(onClick = { onSongMore(song) }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.Rounded.MoreVert, "More", tint = extra.textMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (idx < hotStackSongs.lastIndex) {
                                            HorizontalDivider(
                                                color = Color.White.copy(alpha = 0.06f),
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. 2×2 Glass Discovery Bento Grid
                item {
                    AnimatedEntrance(delayMs = 250) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "Explore by vibe", subtitle = "Jump straight into a mood")
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    VibeBentoCard(
                                        title = "Chill & Focus",
                                        subtitle = "Lo-fi & ambient",
                                        icon = Icons.Rounded.Headphones,
                                        glow = Color(0xFF818CF8),
                                        onClick = { onVibeSearch("chill lofi focus") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    VibeBentoCard(
                                        title = "Workout Boost",
                                        subtitle = "High energy hits",
                                        icon = Icons.Rounded.FitnessCenter,
                                        glow = Color(0xFFFB7185),
                                        onClick = { onVibeSearch("workout hype music") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    VibeBentoCard(
                                        title = "Night Drive",
                                        subtitle = "Synth & bass",
                                        icon = Icons.Rounded.DirectionsCar,
                                        glow = Color(0xFF38BDF8),
                                        onClick = { onVibeSearch("late night drive synthwave") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    VibeBentoCard(
                                        title = "Global Hits",
                                        subtitle = "World top songs",
                                        icon = Icons.Rounded.Public,
                                        glow = Color(0xFF34D399),
                                        onClick = { onVibeSearch("global top hits") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 9. All Live Carousels (Home + Explore + Top Trending)
                items(homeState.sections, key = { "sec_${it.title}_${it.items.size}" }) { section ->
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

                // 10. Clean Glass Footer Refresh Button
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(
                            shape = CircleShape,
                            tint = Color.White.copy(alpha = 0.08f),
                            borderAlpha = 0.2f,
                            modifier = Modifier.bounceClick(pressedScale = 0.94f, onClick = onRetry)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Refresh fresh picks", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroGlassSlide(
    item: HomeShelfItem,
    badge: String,
    isLiked: Boolean,
    pageOffset: Float,
    onPlay: () -> Unit,
    onLike: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(24.dp) else Modifier
    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "heroLike"
    )

    GlassCard(
        shape = RoundedCornerShape(26.dp),
        borderAlpha = 0.24f,
        elevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .graphicsLayer {
                val absOff = kotlin.math.abs(pageOffset)
                val s = 1f - absOff * 0.04f
                scaleX = s
                scaleY = s
                alpha = 1f - absOff * 0.22f
            }
            .bounceClick(pressedScale = 0.97f, onClick = onPlay)
    ) {
        if (!item.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.18f)
                    .then(blurMod)
                    .alpha(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.72f else 0.55f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        0f to Color.Black.copy(alpha = 0.85f),
                        0.6f to Color.Black.copy(alpha = 0.48f),
                        1f to extra.accent.copy(alpha = 0.26f)
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassCard(
                    shape = CircleShape,
                    tint = extra.accent.copy(alpha = 0.25f),
                    borderAlpha = 0.35f
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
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
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPlay,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0A0A0D)
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Play", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    if (item.type == ShelfItemType.SONG) {
                        GlassCard(
                            shape = CircleShape,
                            tint = if (isLiked) extra.accent.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.14f),
                            borderAlpha = 0.25f,
                            modifier = Modifier
                                .size(38.dp)
                                .scale(likeScale)
                                .bounceClick(pressedScale = 0.85f, onClick = onLike)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (isLiked) extra.accent else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            ArtworkImage(
                url = item.thumbnailUrl,
                contentDescription = item.title,
                modifier = Modifier
                    .size(126.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                iconSize = 36.dp
            )
        }
    }
}

@Composable
private fun ShortcutGlassTile(
    icon: ImageVector,
    label: String,
    sub: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        fillAlpha = 0.65f,
        borderAlpha = 0.16f,
        modifier = modifier
            .height(82.dp)
            .bounceClick(pressedScale = 0.92f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to tint.copy(alpha = 0.2f),
                        1f to Color.Transparent
                    )
                )
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                Column {
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    Text(sub, style = MaterialTheme.typography.labelSmall, color = LocalSonoraColors.current.textMuted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun QuickGlassTile(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    GlassCard(
        shape = RoundedCornerShape(14.dp),
        tint = if (isCurrent) extra.accent.copy(alpha = 0.22f) else Color.Unspecified,
        borderAlpha = if (isCurrent) 0.45f else 0.14f,
        fillAlpha = 0.66f,
        modifier = modifier
            .height(58.dp)
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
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
                    iconSize = 20.dp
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
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
private fun RankedChartCard(
    rank: Int,
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Box(
        modifier = Modifier
            .width(164.dp)
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Box(modifier = Modifier.fillMaxWidth().height(142.dp)) {
                // Big translucent editorial rank numeral behind album art
                Text(
                    text = rank.toString(),
                    fontSize = 94.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isCurrent) extra.accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-4).dp, y = 14.dp)
                )
                ArtworkImage(
                    url = song.thumbnailUrl,
                    contentDescription = song.title,
                    modifier = Modifier
                        .size(126.dp)
                        .align(Alignment.TopEnd)
                        .border(
                            1.dp,
                            if (isCurrent) extra.accent else Color.White.copy(alpha = 0.16f),
                            RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    iconSize = 32.dp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) extra.accent else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 18.dp)
            )
            Text(
                text = song.displayArtist,
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 18.dp)
            )
        }
    }
}

@Composable
private fun VibeBentoCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    glow: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        borderAlpha = 0.2f,
        fillAlpha = 0.72f,
        modifier = modifier
            .height(98.dp)
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        0f to glow.copy(alpha = 0.32f),
                        1f to Color.Transparent
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(glow.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = glow, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.68f), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun GlassMoodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    GlassCard(
        shape = CircleShape,
        tint = if (selected) extra.accent else Color.White.copy(alpha = 0.08f),
        borderAlpha = if (selected) 0.5f else 0.16f,
        modifier = Modifier.bounceClick(pressedScale = 0.92f, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF0A0A0D) else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun GlassIconCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    GlassCard(
        shape = CircleShape,
        tint = Color.White.copy(alpha = 0.08f),
        borderAlpha = 0.16f,
        modifier = Modifier
            .size(40.dp)
            .bounceClick(pressedScale = 0.88f, onClick = onClick)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(19.dp))
        }
    }
}
