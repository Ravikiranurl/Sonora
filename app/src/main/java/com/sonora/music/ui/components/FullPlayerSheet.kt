package com.sonora.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.Equalizer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonora.music.domain.PlaybackRepeatMode
import com.sonora.music.domain.SleepTimerOption
import com.sonora.music.domain.Song
import com.sonora.music.domain.findActiveLyricIndex
import com.sonora.music.domain.formatDuration
import com.sonora.music.playback.EqPreset
import com.sonora.music.playback.EqSettings
import com.sonora.music.playback.PlayerUiState
import com.sonora.music.ui.LyricsUiState
import com.sonora.music.ui.theme.LocalSonoraColors
import kotlin.math.abs

private enum class PlayerPanelTab { NONE, LYRICS, EQ, AUDIO, QUEUE }

@Composable
fun FullPlayerOverlay(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    eqSettings: EqSettings,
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
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onEqBassBoostChange: (Int) -> Unit,
    onResetEq: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(PlayerPanelTab.NONE) }
    var dragDownAccum by remember { mutableFloatStateOf(0f) }

    var artDragX by remember { mutableFloatStateOf(0f) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    val realProgress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isSeeking) seekFraction else realProgress
    val displayPosMs = if (isSeeking) (seekFraction * playerState.durationMs).toLong() else playerState.positionMs

    // Crisp solid OLED background with subtle top accent tint (ZERO blur, ZERO heavy GPU overdraw)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to extra.accent.copy(alpha = 0.22f),
                    0.42f to Color(0xFF0A0A0D),
                    1.0f to Color(0xFF000000)
                )
            )
            .pointerInput(activeTab) {
                if (activeTab == PlayerPanelTab.NONE) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDownAccum = 0f },
                        onVerticalDrag = { _, delta -> if (delta > 0) dragDownAccum += delta },
                        onDragEnd = {
                            if (dragDownAccum > 120f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                            dragDownAccum = 0f
                        }
                    )
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
            Spacer(Modifier.height(6.dp))

            // Clean Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Minimize", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.54f),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = playerState.queueSourceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoreOptions()
                    }
                ) {
                    Icon(Icons.Rounded.MoreHoriz, "Options", tint = Color.White)
                }
            }

            // Center Panel (Swipeable Art / Lyrics / EQ / Audio / Queue)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(170, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(130))
                    },
                    label = "playerTab"
                ) { tab ->
                    when (tab) {
                        PlayerPanelTab.NONE -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .pointerInput(song.id) {
                                            detectHorizontalDragGestures(
                                                onHorizontalDrag = { _, delta -> artDragX += delta },
                                                onDragEnd = {
                                                    when {
                                                        artDragX < -95f -> {
                                                            swipeDirection = 1
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipNext()
                                                        }
                                                        artDragX > 95f -> {
                                                            swipeDirection = -1
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipPrevious()
                                                        }
                                                    }
                                                    artDragX = 0f
                                                },
                                                onDragCancel = { artDragX = 0f }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = song,
                                        transitionSpec = {
                                            (slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { it / 2 * swipeDirection } + fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(170)) { -it / 2 * swipeDirection } + fadeOut(tween(140)))
                                        },
                                        label = "swipeCover"
                                    ) { target ->
                                        ArtworkImage(
                                            url = target.highResThumbnailUrl,
                                            contentDescription = target.title,
                                            modifier = Modifier
                                                .fillMaxWidth(0.95f)
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    translationX = artDragX * 0.55f
                                                    alpha = 1f - (abs(artDragX) / 560f).coerceIn(0f, 0.35f)
                                                }
                                                .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                                            shape = RoundedCornerShape(16.dp),
                                            iconSize = 68.dp
                                        )
                                    }
                                }
                            }
                        }

                        PlayerPanelTab.LYRICS -> LyricsPanel(lyricsState, playerState.positionMs, onSeek)

                        PlayerPanelTab.EQ -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                item {
                                    EqualizerControlsContent(
                                        eqSettings = eqSettings,
                                        onToggleEnabled = onToggleEqEnabled,
                                        onSelectPreset = onSelectEqPreset,
                                        onBandChange = onEqBandChange,
                                        onBassBoostChange = onEqBassBoostChange,
                                        onReset = onResetEq
                                    )
                                }
                            }
                        }

                        PlayerPanelTab.AUDIO -> AudioControlsPanel(
                            playerState.playbackSpeed,
                            playerState.sleepTimerOption,
                            playerState.sleepTimerRemainingSec,
                            skipSilence,
                            onSetSpeed,
                            onSetSleepTimer,
                            onToggleSkipSilence
                        )

                        PlayerPanelTab.QUEUE -> QueuePanel(
                            playerState.queue,
                            playerState.currentIndex,
                            playerState.isPlaying,
                            onSelectQueueIndex,
                            onMoveQueueItem,
                            onRemoveQueueItem,
                            onClearQueue
                        )
                    }
                }
            }

            // Inline Error Banner
            playerState.errorMessage?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB4B4), modifier = Modifier.weight(1f))
                    TextButton(onClick = onRetry) { Text("Retry", color = Color.White) }
                }
            }

            // Track Title / Artist / Like
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = song,
                    transitionSpec = {
                        (slideInHorizontally(tween(180)) { it / 5 * swipeDirection } + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(tween(140)) { -it / 5 * swipeDirection } + fadeOut(tween(120)))
                    },
                    label = "playerTitle",
                    modifier = Modifier.weight(1f)
                ) { target ->
                    Column {
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = target.displayArtist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleLike()
                    }
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) extra.accent else Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Seek Slider
            Slider(
                value = sliderValue,
                onValueChange = { isSeeking = true; seekFraction = it },
                onValueChangeFinished = {
                    isSeeking = false
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeek((seekFraction * playerState.durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDuration(displayPosMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                if (playerState.sleepTimerOption != SleepTimerOption.OFF) {
                    val timerText = if (playerState.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        "Timer: End of track"
                    } else {
                        "Timer %d:%02d".format(playerState.sleepTimerRemainingSec / 60, playerState.sleepTimerRemainingSec % 60)
                    }
                    Text(timerText, style = MaterialTheme.typography.labelSmall, color = extra.accent)
                }
                Text(formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
            }

            Spacer(Modifier.height(10.dp))

            // Primary Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShuffle()
                    }
                ) {
                    Icon(
                        Icons.Rounded.Shuffle, "Shuffle",
                        tint = if (playerState.shuffleEnabled) extra.accent else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = {
                        swipeDirection = -1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipPrevious()
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isBuffering && !playerState.isPlaying) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = Color.Black)
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        swipeDirection = 1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipNext()
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleRepeat()
                    }
                ) {
                    val icon = if (playerState.repeatMode == PlaybackRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(
                        icon, "Repeat",
                        tint = if (playerState.repeatMode != PlaybackRepeatMode.OFF) extra.accent else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Clean Bottom Utility Tabs: Lyrics | EQ | Audio | Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141418))
                    .border(0.6.dp, Color(0xFF23232B), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PlayerTabChip(Icons.Outlined.Lyrics, "Lyrics", activeTab == PlayerPanelTab.LYRICS, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.LYRICS) PlayerPanelTab.NONE else PlayerPanelTab.LYRICS
                }
                PlayerTabChip(Icons.Rounded.Equalizer, "EQ", activeTab == PlayerPanelTab.EQ, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.EQ) PlayerPanelTab.NONE else PlayerPanelTab.EQ
                }
                PlayerTabChip(Icons.Rounded.Tune, "Audio", activeTab == PlayerPanelTab.AUDIO, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.AUDIO) PlayerPanelTab.NONE else PlayerPanelTab.AUDIO
                }
                PlayerTabChip(Icons.AutoMirrored.Outlined.QueueMusic, "Queue", activeTab == PlayerPanelTab.QUEUE, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.QUEUE) PlayerPanelTab.NONE else PlayerPanelTab.QUEUE
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PlayerTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, label, tint = if (selected) extra.accent else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White else Color.White.copy(alpha = 0.6f))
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
    val haptic = LocalHapticFeedback.current

    when {
        lyricsState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = extra.accent, strokeWidth = 2.dp)
        }
        lyricsState.result.isInstrumental -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Instrumental track", style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.7f))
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
                contentPadding = PaddingValues(vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(lines) { index, line ->
                    val isActive = index == activeIndex
                    Text(
                        text = line.text.ifBlank { "♪" },
                        style = if (isActive) {
                            MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                        },
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.35f),
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek(line.timeMs)
                            }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
        !lyricsState.result.plainLyrics.isNullOrBlank() -> {
            LazyColumn(contentPadding = PaddingValues(vertical = 20.dp), modifier = Modifier.fillMaxSize()) {
                item {
                    Text(
                        text = lyricsState.result.plainLyrics,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 28.sp),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lyrics, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("No lyrics available", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.6f))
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
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Up Next (${queue.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
            if (queue.size > 1) {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                    }
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", color = extra.accent)
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                val isCurrent = index == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) extra.accent.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp)) {
                        ArtworkImage(song.thumbnailUrl, song.title, Modifier.fillMaxSize(), RoundedCornerShape(8.dp), 18.dp)
                        if (isCurrent) {
                            Box(
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.55f)),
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
    val haptic = LocalHapticFeedback.current
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.forEach { sp ->
                        val selected = abs(currentSpeed - sp) < 0.05f
                        Surface(
                            shape = CircleShape,
                            color = if (selected) Color.White else Color(0xFF1A1A20),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetSpeed(sp)
                                }
                        ) {
                            Text(
                                text = "${sp}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.Black else Color.White,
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
                    Icon(Icons.Outlined.Timer, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                SleepTimerOption.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { opt ->
                            val selected = sleepTimerOption == opt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) extra.accent.copy(alpha = 0.2f) else Color(0xFF16161C))
                                    .border(0.6.dp, if (selected) extra.accent else Color(0xFF25252D), RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetSleepTimer(opt)
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (selected && opt.durationMinutes != null && opt.durationMinutes > 0 && sleepTimerRemainingSec > 0) {
                                        "%d:%02d left".format(sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60)
                                    } else opt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) extra.accent else Color.White
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF16161C))
                    .border(0.6.dp, Color(0xFF25252D), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Skip Silence", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Trim quiet gaps in audio tracks", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                }
                Switch(
                    checked = skipSilence,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSkipSilence(it)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
                )
            }
        }
    }
}
