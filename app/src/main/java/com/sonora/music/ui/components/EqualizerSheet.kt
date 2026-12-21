package com.sonora.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sonora.music.playback.EqPreset
import com.sonora.music.playback.EqSettings
import com.sonora.music.ui.theme.LocalSonoraColors
import kotlin.math.roundToInt

@Composable
fun EqualizerControlsContent(
    eqSettings: EqSettings,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (index: Int, valueDb: Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    val presets = EqPreset.entries.filter { it != EqPreset.CUSTOM }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row: icon + title + reset + enable switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Equalizer, null, tint = extra.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Equalizer", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (eqSettings.enabled) "${eqSettings.preset.label} preset active" else "Disabled",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReset()
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Rounded.Refresh, "Reset EQ", tint = extra.textMuted, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(4.dp))
            Switch(
                checked = eqSettings.enabled,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleEnabled(it)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
            )
        }

        // Preset pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                val selected = eqSettings.preset == preset && eqSettings.enabled
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .border(
                            0.75.dp,
                            if (selected) MaterialTheme.colorScheme.onBackground else extra.hairline,
                            CircleShape
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPreset(preset)
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // 5-Band EQ sliders (compact horizontal rows for flawless touch accuracy on phones!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(extra.surfaceElevated)
                .border(0.75.dp, extra.hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EqSettings.BAND_LABELS.forEachIndexed { idx, label ->
                val valueDb = eqSettings.bandsDb.getOrElse(idx) { 0f }
                val rounded = valueDb.roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.textMuted,
                        modifier = Modifier.width(50.dp)
                    )
                    Slider(
                        value = valueDb,
                        onValueChange = { onBandChange(idx, it) },
                        onValueChangeFinished = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        valueRange = -12f..12f,
                        enabled = eqSettings.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = if (eqSettings.enabled) MaterialTheme.colorScheme.onBackground else extra.textMuted,
                            activeTrackColor = if (eqSettings.enabled) extra.accent else extra.hairline,
                            inactiveTrackColor = extra.hairline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (rounded > 0) "+$rounded dB" else "$rounded dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (eqSettings.enabled) MaterialTheme.colorScheme.onBackground else extra.textMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(46.dp)
                    )
                }
            }
        }

        // Bass Boost Slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(extra.surfaceElevated)
                .border(0.75.dp, extra.hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bass Boost", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${eqSettings.bassBoostPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (eqSettings.enabled) extra.accent else extra.textMuted
                )
            }
            Slider(
                value = eqSettings.bassBoostPercent.toFloat(),
                onValueChange = { onBassBoostChange(it.roundToInt()) },
                onValueChangeFinished = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                valueRange = 0f..100f,
                enabled = eqSettings.enabled,
                colors = SliderDefaults.colors(
                    thumbColor = if (eqSettings.enabled) MaterialTheme.colorScheme.onBackground else extra.textMuted,
                    activeTrackColor = if (eqSettings.enabled) extra.accent else extra.hairline,
                    inactiveTrackColor = extra.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    eqSettings: EqSettings,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (index: Int, valueDb: Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onReset: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extra.surfaceSubtle,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(extra.hairline)
            )
        }
    ) {
        EqualizerControlsContent(
            eqSettings = eqSettings,
            onToggleEnabled = onToggleEnabled,
            onSelectPreset = onSelectPreset,
            onBandChange = onBandChange,
            onBassBoostChange = onBassBoostChange,
            onReset = onReset,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 28.dp)
        )
    }
}
