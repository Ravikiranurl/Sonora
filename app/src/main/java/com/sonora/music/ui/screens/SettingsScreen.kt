package com.sonora.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sonora.music.BuildConfig
import com.sonora.music.data.prefs.UserSettings
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.ThemeMode
import com.sonora.music.domain.formatBytes
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.theme.LocalSonoraColors

@Composable
fun SettingsScreen(
    settings: UserSettings,
    downloadBytes: Long,
    bottomPadding: PaddingValues,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicAccentChange: (Boolean) -> Unit,
    onAudioQualityChange: (AudioQuality) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onAutoplayRadioChange: (Boolean) -> Unit,
    onClearLyricsCache: () -> Unit,
    onClearHistory: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalSonoraColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(
            top = 12.dp,
            start = 16.dp,
            end = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.displaySmall)
        }

        // YouTube Music / Google Account Section
        item {
            SettingsGroupCard(title = "YouTube Music Account") {
                if (settings.isSignedIn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            url = settings.ytAccountAvatarUrl,
                            contentDescription = settings.ytAccountName ?: "Account",
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            isArtist = true,
                            iconSize = 26.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.ytAccountName ?: "YouTube Music",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.ytAccountHandle?.takeIf { it.isNotBlank() } ?: "Connected via Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onSignOutClick,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sign out", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = extra.accent,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sign in with Google", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Connect your YouTube Music account for personalized picks and improved playback.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textMuted
                                )
                            }
                        }
                        Button(
                            onClick = onSignInClick,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = extra.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in to YouTube Music")
                        }
                    }
                }
            }
        }

        // Appearance Section
        item {
            SettingsGroupCard(title = "Appearance") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, null, tint = extra.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Theme", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) extra.accent else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onThemeModeChange(mode) }
                            ) {
                                Text(
                                    text = when (mode) {
                                        ThemeMode.AMOLED -> "AMOLED"
                                        ThemeMode.DARK -> "Dark"
                                        ThemeMode.LIGHT -> "Light"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.hairline)
                SettingsToggleRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Dynamic album accent",
                    subtitle = "Tint controls and gradients from playing artwork",
                    checked = settings.dynamicAccent,
                    onCheckedChange = onDynamicAccentChange
                )
            }
        }

        // Playback & Audio Section
        item {
            SettingsGroupCard(title = "Playback & Audio") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.GraphicEq, null, tint = extra.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Streaming quality", style = MaterialTheme.typography.titleMedium)
                    }
                    AudioQuality.entries.forEach { q ->
                        val selected = settings.audioQuality == q
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) extra.accent.copy(alpha = 0.14f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (selected) extra.accent.copy(alpha = 0.5f) else extra.hairline,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onAudioQualityChange(q) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = q.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) extra.accent else MaterialTheme.colorScheme.onBackground
                            )
                            if (selected) {
                                Text("Active", style = MaterialTheme.typography.labelSmall, color = extra.accent)
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.hairline)
                SettingsActionRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Equalizer & Bass Boost",
                    subtitle = if (settings.eqSettings.enabled) {
                        "Active • ${settings.eqSettings.preset.label} preset"
                    } else {
                        "5-band EQ, presets & bass boost"
                    },
                    onClick = onOpenEqualizer
                )
                HorizontalDivider(color = extra.hairline)
                SettingsToggleRow(
                    icon = Icons.Outlined.GraphicEq,
                    title = "Skip silence",
                    subtitle = "Automatically shorten quiet pauses between notes",
                    checked = settings.skipSilence,
                    onCheckedChange = onSkipSilenceChange
                )
                HorizontalDivider(color = extra.hairline)
                SettingsToggleRow(
                    icon = Icons.Outlined.Radio,
                    title = "Autoplay radio",
                    subtitle = "Queue similar tracks when a single song ends",
                    checked = settings.autoplayRadio,
                    onCheckedChange = onAutoplayRadioChange
                )
            }
        }

        // Storage & Privacy
        item {
            SettingsGroupCard(title = "Storage & Data") {
                SettingsActionRow(
                    icon = Icons.Outlined.Storage,
                    title = "Offline downloads",
                    subtitle = "${formatBytes(downloadBytes)} used on device",
                    onClick = {}
                )
                HorizontalDivider(color = extra.hairline)
                SettingsActionRow(
                    icon = Icons.Outlined.Lyrics,
                    title = "Clear lyrics cache",
                    subtitle = "Remove saved synced lyrics from local database",
                    onClick = onClearLyricsCache
                )
                HorizontalDivider(color = extra.hairline)
                SettingsActionRow(
                    icon = Icons.Outlined.History,
                    title = "Clear listening history",
                    subtitle = "Remove your recent playback entries",
                    onClick = onClearHistory
                )
            }
        }

        // About
        item {
            SettingsGroupCard(title = "About") {
                SettingsActionRow(
                    icon = Icons.Outlined.Code,
                    title = "Sonora Music",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} • Open Source (MIT)",
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Ravikiranurl/Sonora"))
                            context.startActivity(intent)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val extra = LocalSonoraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = extra.textMuted,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(extra.surfaceElevated)
                .border(1.dp, extra.hairline, RoundedCornerShape(18.dp))
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = extra.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = extra.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
        }
    }
}
