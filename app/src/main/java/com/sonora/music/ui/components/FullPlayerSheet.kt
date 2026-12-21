package com.sonora.music.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sonora.music.domain.PlaybackRepeatMode
import com.sonora.music.domain.SleepTimerOption
import com.sonora.music.domain.Song
import com.sonora.music.domain.findActiveLyricIndex
import com.sonora.music.domain.formatDuration
import com.sonora.music.playback.PlayerUiState
import com.sonora.music.ui.LyricsUiState
import com.sonora.music.ui.theme.LocalSonoraColors

private enum class PlayerPanelTab { NONE, LYRICS, QUEUE, AUDIO }

@Composable
fun FullPlayerOverlay(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    isLiked: Boolean,
    skipSilence: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreOptions: () -> Unit,
    onRetry: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return
    val extra = LocalSonoraColors.current
    var activeTab by remember { mutableStateOf(PlayerPanelTab.NONE) }
    var dragDownAccum by remember { mutableFloatStateOf(0f) }

    val topGlow by animateColorAsState(
        targetValue = extra.accent.copy(alpha = 0.42f),
        animationSpec = tween(800),
        label = "playerGlow"
    )

    val auraTransition = rememberInfiniteTransition(label = "coverAura")
    val auraScale by auraTransition.animateFloat(
        initialValue = 0.92f, targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auraScale"
    )

    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    val realProgress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isSeeking) seekFraction else realProgress
    val displayPosMs = if (isSeeking) (seekFraction * playerState.durationMs).toLong() else playerState.positionMs

    val artworkScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1f else 0.89f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessLow),
        label = "artScale"
    )

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium),
        label = "likeScale"
    )

    val blurBgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(64.dp) else Modifier

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050508))
            .pointerInput(activeTab) {
                if (activeTab == PlayerPanelTab.NONE) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDownAccum = 0f },
                        onVerticalDrag = { _, delta -> if (delta > 0) dragDownAccum += delta },
                        onDragEnd = {
                            if (dragDownAccum > 130f) onDismiss()
                            dragDownAccum = 0f
                        }
                    )
                }
            }
    ) {
        // Full-bleed blurred album art background
        if (!song.highResThumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = song.highResThumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.22f)
                    .then(blurBgModifier)
                    .alpha(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.52f else 0.24f)
            )
        }
        // Rich liquid gradient scrim over blurred art
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to topGlow.copy(alpha = 0.38f),
                        0.45f to Color(0xCC06060A),
                        1.0f to Color(0xF8000000)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.32f))
            )
            Spacer(Modifier.height(10.dp))

            // Glass Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCard(
                    shape = CircleShape,
                    tint = Color.White.copy(alpha = 0.1f),
                    borderAlpha = 0.2f,
                    modifier = Modifier
                        .size(40.dp)
                        .bounceClick(pressedScale = 0.88f, onClick = onDismiss)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Minimize", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.accent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = playerState.queueSourceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassCard(
                    shape = CircleShape,
                    tint = Color.White.copy(alpha = 0.1f),
                    borderAlpha = 0.2f,
                    modifier = Modifier
                        .size(40.dp)
                        .bounceClick(pressedScale = 0.88f, onClick = onMoreOptions)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MoreHoriz, "Options", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Center Dynamic Panel (Artwork / Lyrics / Queue / Audio)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f))
                    },
                    label = "playerPanel"
                ) { tab ->
                    when (tab) {
                        PlayerPanelTab.NONE -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                // Breathing glowing halo behind artwork when playing
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .aspectRatio(1f)
                                        .scale(if (playerState.isPlaying) auraScale else 0.8f)
                                        .alpha(if (playerState.isPlaying) 0.55f else 0.15f)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                0f to extra.accent.copy(alpha = 0.65f),
                                                0.65f to extra.accent.copy(alpha = 0.15f),
                                                1f to Color.Transparent
                                            )
                                        )
                                )
                                ArtworkImage(
                                    url = song.highResThumbnailUrl,
                                    contentDescription = song.title,
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .aspectRatio(1f)
                                        .scale(artworkScale)
                                        .shadow(34.dp, RoundedCornerShape(28.dp), ambientColor = extra.accent.copy(alpha = 0.4f))
                                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp)),
                                    shape = RoundedCornerShape(28.dp),
                                    iconSize = 72.dp
                                )
                            }
                        }

                        PlayerPanelTab.LYRICS -> LyricsPanel(lyricsState, playerState.positionMs, onSeek)
                        PlayerPanelTab.QUEUE -> QueuePanel(
                            playerState.queue,
                            playerState.currentIndex,
                            playerState.isPlaying,
                            onSelectQueueIndex,
                            onMoveQueueItem,
                            onRemoveQueueItem,
                            onClearQueue
                        )
                        PlayerPanelTab.AUDIO -> AudioControlsPanel(
                            playerState.playbackSpeed,
                            playerState.sleepTimerOption,
                            playerState.sleepTimerRemainingSec,
                            skipSilence,
                            onSetSpeed,
                            onSetSleepTimer,
                            onToggleSkipSilence
                        )
                    }
                }
            }

            // Inline Error Banner
            playerState.errorMessage?.let { err ->
                GlassCard(
                    shape = RoundedCornerShape(14.dp),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                    borderAlpha = 0.25f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB4B4), modifier = Modifier.weight(1f))
                        TextButton(onClick = onRetry) { Text("Retry", color = Color.White) }
                    }
                }
            }

            // Title / Artist / Animated Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = song.displayArtist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassCard(
                    shape = CircleShape,
                    tint = if (isLiked) extra.accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                    borderAlpha = if (isLiked) 0.45f else 0.16f,
                    modifier = Modifier
                        .size(46.dp)
                        .scale(likeScale)
                        .bounceClick(pressedScale = 0.85f, onClick = onToggleLike)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = if (isLiked) extra.accent else Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Seek Slider + Timestamps
            Slider(
                value = sliderValue,
                onValueChange = { isSeeking = true; seekFraction = it },
                onValueChangeFinished = {
                    isSeeking = false
                    onSeek((seekFraction * playerState.durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = extra.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDuration(displayPosMs), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
                if (playerState.sleepTimerOption != SleepTimerOption.OFF) {
                    val timerText = if (playerState.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        "Timer: End of track"
                    } else {
                        "Timer %d:%02d".format(playerState.sleepTimerRemainingSec / 60, playerState.sleepTimerRemainingSec % 60)
                    }
                    Text(timerText, style = MaterialTheme.typography.labelSmall, color = extra.accent)
                }
                Text(formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
            }

            Spacer(Modifier.height(14.dp))

            // Primary Glass Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle, "Shuffle",
                        tint = if (playerState.shuffleEnabled) extra.accent else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(23.dp)
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(54.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(24.dp, CircleShape, ambientColor = extra.accent.copy(alpha = 0.55f))
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color.White, Color(0xFFEAE8FF))
                            )
                        )
                        .bounceClick(pressedScale = 0.90f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isBuffering && !playerState.isPlaying) {
                        CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 3.dp, color = Color.Black)
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color(0xFF0A0A0D),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(54.dp)) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    val icon = if (playerState.repeatMode == PlaybackRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(
                        icon, "Repeat",
                        tint = if (playerState.repeatMode != PlaybackRepeatMode.OFF) extra.accent else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Frosted Glass Segmented Utility Bar
            GlassCard(
                shape = CircleShape,
                tint = Color.White.copy(alpha = 0.08f),
                borderAlpha = 0.18f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    UtilityTabChip(
                        icon = Icons.Outlined.Lyrics,
                        label = "Lyrics",
                        selected = activeTab == PlayerPanelTab.LYRICS,
                        onClick = { activeTab = if (activeTab == PlayerPanelTab.LYRICS) PlayerPanelTab.NONE else PlayerPanelTab.LYRICS },
                        modifier = Modifier.weight(1f)
                    )
                    UtilityTabChip(
                        icon = Icons.Rounded.Tune,
                        label = "Audio",
                        selected = activeTab == PlayerPanelTab.AUDIO,
                        onClick = { activeTab = if (activeTab == PlayerPanelTab.AUDIO) PlayerPanelTab.NONE else PlayerPanelTab.AUDIO },
                        modifier = Modifier.weight(1f)
                    )
                    UtilityTabChip(
                        icon = Icons.AutoMirrored.Outlined.QueueMusic,
                        label = "Queue",
                        selected = activeTab == PlayerPanelTab.QUEUE,
                        onClick = { activeTab = if (activeTab == PlayerPanelTab.QUEUE) PlayerPanelTab.NONE else PlayerPanelTab.QUEUE },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun UtilityTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) extra.accent.copy(alpha = 0.28f) else Color.Transparent)
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, label, tint = if (selected) extra.accent else Color.White.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) extra.accent else Color.White.copy(alpha = 0.65f))
    }
}

@Composable
private fun LyricsPanel(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeek: (Long) -> Unit
) {
    val extra = LocalSonoraColors.current
    val listState = rememberLazyListState()

    when {
        lyricsState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = extra.accent, strokeWidth = 2.5.dp)
        }
        lyricsState.result.isInstrumental -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Instrumental track ♪", style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.7f))
        }
        lyricsState.result.hasSynced -> {
            val lines = lyricsState.result.syncedLines
            val activeIndex = findActiveLyricIndex(lines, positionMs)

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 40.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(lines) { index, line ->
                    val isActive = index == activeIndex
                    val scale by animateFloatAsState(
                        targetValue = if (isActive) 1.03f else 0.98f,
                        animationSpec = spring(dampingRatio = 0.8f),
                        label = "lyricScale"
                    )
                    Text(
                        text = line.text.ifBlank { "♪" },
                        style = if (isActive) {
                            MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                        },
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.36f),
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSeek(line.timeMs) }
                            .padding(vertical = 2.dp)
                    )
                }
                item {
                    Text(
                        text = "Synced lyrics via ${lyricsState.result.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
        !lyricsState.result.plainLyrics.isNullOrBlank() -> {
            LazyColumn(contentPadding = PaddingValues(vertical = 24.dp), modifier = Modifier.fillMaxSize()) {
                item {
                    Text(
                        text = lyricsState.result.plainLyrics,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 30.sp),
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }
        }
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lyrics, null, tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("No lyrics found for this track", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.65f))
            }
        }
    }
}

@Composable
private fun QueuePanel(
    queue: List<Song>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelect: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Up Next (${queue.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
            if (queue.size > 1) {
                TextButton(onClick = onClear) {
                    Icon(Icons.Rounded.DeleteSweep, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", color = extra.accent)
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                val isCurrent = index == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCurrent) extra.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                        .clickable { onSelect(index) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp)) {
                        ArtworkImage(song.thumbnailUrl, song.title, Modifier.fillMaxSize(), RoundedCornerShape(10.dp), 18.dp)
                        if (isCurrent) {
                            Box(
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                EqualizerBars(color = extra.accent, isPlaying = isPlaying)
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) extra.accent else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!isCurrent) {
                        if (index > 0) {
                            IconButton(onClick = { onMove(index, index - 1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                            }
                        }
                        if (index < queue.lastIndex) {
                            IconButton(onClick = { onMove(index, index + 1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioControlsPanel(
    currentSpeed: Float,
    sleepTimerOption: SleepTimerOption,
    sleepTimerRemainingSec: Int,
    skipSilence: Boolean,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit
) {
    val extra = LocalSonoraColors.current
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.forEach { sp ->
                        val selected = kotlin.math.abs(currentSpeed - sp) < 0.05f
                        Surface(
                            shape = CircleShape,
                            color = if (selected) extra.accent else Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick(pressedScale = 0.92f) { onSetSpeed(sp) }
                        ) {
                            Text(
                                text = "${sp}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color(0xFF0A0A0D) else Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, null, tint = extra.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                SleepTimerOption.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { opt ->
                            val selected = sleepTimerOption == opt
                            GlassCard(
                                shape = RoundedCornerShape(14.dp),
                                tint = if (selected) extra.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                                borderAlpha = if (selected) 0.55f else 0.14f,
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick(pressedScale = 0.94f) { onSetSleepTimer(opt) }
                            ) {
                                Text(
                                    text = if (selected && opt.durationMinutes != null && opt.durationMinutes > 0 && sleepTimerRemainingSec > 0) {
                                        "%d:%02d left".format(sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60)
                                    } else opt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) extra.accent else Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
        item {
            GlassCard(
                shape = RoundedCornerShape(16.dp),
                tint = Color.White.copy(alpha = 0.08f),
                borderAlpha = 0.16f
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Skip Silence", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Trim quiet gaps in audio tracks", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                    }
                    Switch(checked = skipSilence, onCheckedChange = onToggleSkipSilence, colors = SwitchDefaults.colors(checkedTrackColor = extra.accent))
                }
            }
        }
    }
}
