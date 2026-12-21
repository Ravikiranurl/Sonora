package com.sonora.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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

    val bgBase = MaterialTheme.colorScheme.background
    val topGlow by animateColorAsState(
        targetValue = if (extra.isAmoled) {
            extra.accent.copy(alpha = 0.28f)
        } else {
            extra.accent.copy(alpha = 0.22f)
        },
        animationSpec = tween(700),
        label = "playerGlow"
    )
    val midGlow = bgBase.copy(alpha = 0.92f)

    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    val realProgress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isSeeking) seekFraction else realProgress
    val displayPosMs = if (isSeeking) (seekFraction * playerState.durationMs).toLong() else playerState.positionMs

    val artworkScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1f else 0.91f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "artScale"
    )

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "likeScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to topGlow,
                    0.48f to midGlow,
                    1.0f to bgBase
                )
            )
            .pointerInput(activeTab) {
                if (activeTab == PlayerPanelTab.NONE) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDownAccum = 0f },
                        onVerticalDrag = { _, delta -> if (delta > 0) dragDownAccum += delta },
                        onDragEnd = {
                            if (dragDownAccum > 140f) onDismiss()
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
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f))
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textMuted,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = playerState.queueSourceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onMoreOptions) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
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
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "playerPanel"
                ) { tab ->
                    when (tab) {
                        PlayerPanelTab.NONE -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                ArtworkImage(
                                    url = song.highResThumbnailUrl,
                                    contentDescription = song.title,
                                    modifier = Modifier
                                        .fillMaxWidth(0.94f)
                                        .aspectRatio(1f)
                                        .scale(artworkScale)
                                        .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = extra.accent.copy(alpha = 0.25f)),
                                    shape = RoundedCornerShape(24.dp),
                                    iconSize = 72.dp
                                )
                            }
                        }

                        PlayerPanelTab.LYRICS -> {
                            LyricsPanel(
                                lyricsState = lyricsState,
                                positionMs = playerState.positionMs,
                                onSeek = onSeek
                            )
                        }

                        PlayerPanelTab.QUEUE -> {
                            QueuePanel(
                                queue = playerState.queue,
                                currentIndex = playerState.currentIndex,
                                isPlaying = playerState.isPlaying,
                                onSelect = onSelectQueueIndex,
                                onMove = onMoveQueueItem,
                                onRemove = onRemoveQueueItem,
                                onClear = onClearQueue
                            )
                        }

                        PlayerPanelTab.AUDIO -> {
                            AudioControlsPanel(
                                currentSpeed = playerState.playbackSpeed,
                                sleepTimerOption = playerState.sleepTimerOption,
                                sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                                skipSilence = skipSilence,
                                onSetSpeed = onSetSpeed,
                                onSetSleepTimer = onSetSleepTimer,
                                onToggleSkipSilence = onToggleSkipSilence
                            )
                        }
                    }
                }
            }

            // Inline Error Banner if stream resolution fails
            playerState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry) {
                            Text("Retry", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Track Title / Artist / Like
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = song.displayArtist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.scale(likeScale)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) extra.accent else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Seek Bar + Tabular Timestamps
            Slider(
                value = sliderValue,
                onValueChange = {
                    isSeeking = true
                    seekFraction = it
                },
                onValueChangeFinished = {
                    isSeeking = false
                    onSeek((seekFraction * playerState.durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.onBackground,
                    activeTrackColor = extra.accent,
                    inactiveTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(displayPosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.textMuted
                )
                if (playerState.sleepTimerOption != SleepTimerOption.OFF) {
                    val timerText = if (playerState.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        "Timer: End of track"
                    } else {
                        val min = playerState.sleepTimerRemainingSec / 60
                        val sec = playerState.sleepTimerRemainingSec % 60
                        "Timer %d:%02d".format(min, sec)
                    }
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.accent
                    )
                }
                Text(
                    text = formatDuration(playerState.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.textMuted
                )
            }

            Spacer(Modifier.height(14.dp))

            // Primary Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.shuffleEnabled) extra.accent else extra.textMuted,
                        modifier = Modifier.size(23.dp)
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onBackground)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isBuffering && !playerState.isPlaying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.background
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    val icon = if (playerState.repeatMode == PlaybackRepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Repeat",
                        tint = if (playerState.repeatMode != PlaybackRepeatMode.OFF) extra.accent else extra.textMuted,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Bottom Segmented Utility Tabs (Lyrics / Audio / Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(1.dp, extra.hairline, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                UtilityTabChip(
                    icon = Icons.Outlined.Lyrics,
                    label = "Lyrics",
                    selected = activeTab == PlayerPanelTab.LYRICS,
                    onClick = {
                        activeTab = if (activeTab == PlayerPanelTab.LYRICS) PlayerPanelTab.NONE else PlayerPanelTab.LYRICS
                    },
                    modifier = Modifier.weight(1f)
                )
                UtilityTabChip(
                    icon = Icons.Rounded.Tune,
                    label = "Audio",
                    selected = activeTab == PlayerPanelTab.AUDIO,
                    onClick = {
                        activeTab = if (activeTab == PlayerPanelTab.AUDIO) PlayerPanelTab.NONE else PlayerPanelTab.AUDIO
                    },
                    modifier = Modifier.weight(1f)
                )
                UtilityTabChip(
                    icon = Icons.AutoMirrored.Outlined.QueueMusic,
                    label = "Queue",
                    selected = activeTab == PlayerPanelTab.QUEUE,
                    onClick = {
                        activeTab = if (activeTab == PlayerPanelTab.QUEUE) PlayerPanelTab.NONE else PlayerPanelTab.QUEUE
                    },
                    modifier = Modifier.weight(1f)
                )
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
            .background(if (selected) extra.accent.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) extra.accent else extra.textMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) extra.accent else extra.textMuted
        )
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
        lyricsState.isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = extra.accent, strokeWidth = 2.5.dp)
            }
        }
        lyricsState.result.isInstrumental -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Instrumental track", style = MaterialTheme.typography.titleLarge, color = extra.textMuted)
            }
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
                contentPadding = PaddingValues(vertical = 36.dp),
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
                        color = if (isActive) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            extra.textMuted.copy(alpha = 0.55f)
                        },
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSeek(line.timeMs) }
                            .padding(vertical = 2.dp)
                    )
                }
                item {
                    Text(
                        text = "Synced lyrics via ${lyricsState.result.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textMuted.copy(alpha = 0.5f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
        !lyricsState.result.plainLyrics.isNullOrBlank() -> {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = lyricsState.result.plainLyrics,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 30.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                    )
                }
            }
        }
        else -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Lyrics, null, tint = extra.textMuted.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No lyrics found for this track", style = MaterialTheme.typography.bodyLarge, color = extra.textMuted)
                }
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Up Next (${queue.size})",
                style = MaterialTheme.typography.titleLarge
            )
            if (queue.size > 1) {
                TextButton(onClick = onClear) {
                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear")
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                val isCurrent = index == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCurrent) extra.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp)) {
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
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                EqualizerBars(color = extra.accent, isPlaying = isPlaying)
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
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
                    if (!isCurrent) {
                        if (index > 0) {
                            IconButton(onClick = { onMove(index, index - 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (index < queue.lastIndex) {
                            IconButton(onClick = { onMove(index, index + 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = extra.textMuted, modifier = Modifier.size(16.dp))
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speeds.forEach { sp ->
                        val selected = kotlin.math.abs(currentSpeed - sp) < 0.05f
                        Surface(
                            shape = CircleShape,
                            color = if (selected) extra.accent else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetSpeed(sp) }
                        ) {
                            Text(
                                text = "${sp}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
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
                    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge)
                }
                val chunked = SleepTimerOption.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunked.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { opt ->
                                val selected = sleepTimerOption == opt
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) extra.accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            1.dp,
                                            if (selected) extra.accent else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSetSleepTimer(opt) }
                                ) {
                                    Text(
                                        text = if (selected && opt.durationMinutes != null && opt.durationMinutes > 0 && sleepTimerRemainingSec > 0) {
                                            "%d:%02d left".format(sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60)
                                        } else opt.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) extra.accent else MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Skip Silence", style = MaterialTheme.typography.titleMedium)
                    Text("Trim quiet gaps in audio tracks", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
                }
                Switch(
                    checked = skipSilence,
                    onCheckedChange = onToggleSkipSilence,
                    colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
                )
            }
        }
    }
}
