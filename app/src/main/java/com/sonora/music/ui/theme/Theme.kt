package com.sonora.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.sonora.music.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val DefaultAccent = Color(0xFFA78BFA)

data class SonoraExtraColors(
    val accent: Color = DefaultAccent,
    val surfaceElevated: Color = Color(0xFF14141A),
    val surfaceSubtle: Color = Color(0xFF0C0C10),
    val hairline: Color = Color(0xFF1F1F28),
    val textMuted: Color = Color(0xFF8E8E9E),
    val miniPlayerBackground: Color = Color(0xF0121218),
    val navBarBackground: Color = Color(0xF5000000),
    val isAmoled: Boolean = true
)

val LocalSonoraColors = staticCompositionLocalOf { SonoraExtraColors() }

private fun amoledColorScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.45f) Color(0xFF0B0B0F) else Color(0xFFFFFFFF),
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFF5F3FF),
    secondary = accent,
    onSecondary = Color(0xFF0B0B0F),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF0A0A0D),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF16161C),
    onSurfaceVariant = Color(0xFF9A9AA8),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF09090C),
    surfaceContainer = Color(0xFF111116),
    surfaceContainerHigh = Color(0xFF181820),
    surfaceContainerHighest = Color(0xFF22222C),
    outline = Color(0xFF2A2A35),
    outlineVariant = Color(0xFF1D1D26),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0000)
)

private fun charcoalColorScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.45f) Color(0xFF0E1015) else Color(0xFFFFFFFF),
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFF5F3FF),
    secondary = accent,
    onSecondary = Color(0xFF0E1015),
    background = Color(0xFF0F1014),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF15161C),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF1E2028),
    onSurfaceVariant = Color(0xFFA0A3B1),
    surfaceContainerLowest = Color(0xFF0B0C10),
    surfaceContainerLow = Color(0xFF13141A),
    surfaceContainer = Color(0xFF181A22),
    surfaceContainerHigh = Color(0xFF20222C),
    surfaceContainerHighest = Color(0xFF2A2D39),
    outline = Color(0xFF323644),
    outlineVariant = Color(0xFF232530),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0000)
)

private fun cleanLightColorScheme(accent: Color): ColorScheme {
    val tuned = darkenForLightMode(accent)
    return lightColorScheme(
        primary = tuned,
        onPrimary = Color.White,
        primaryContainer = tuned.copy(alpha = 0.14f),
        onPrimaryContainer = Color(0xFF18181F),
        secondary = tuned,
        onSecondary = Color.White,
        background = Color(0xFFFAFAFC),
        onBackground = Color(0xFF111118),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111118),
        surfaceVariant = Color(0xFFF0F0F5),
        onSurfaceVariant = Color(0xFF5D5D6E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6F6FA),
        surfaceContainer = Color(0xFFF0F0F6),
        surfaceContainerHigh = Color(0xFFE9E9F1),
        surfaceContainerHighest = Color(0xFFE1E1EB),
        outline = Color(0xFFCFCFD9),
        outlineVariant = Color(0xFFE5E5EE),
        error = Color(0xFFD93838),
        onError = Color.White
    )
}

private fun darkenForLightMode(color: Color): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(
        android.graphics.Color.rgb(
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        ),
        hsl
    )
    hsl[2] = hsl[2].coerceAtMost(0.46f)
    return Color(ColorUtils.HSLToColor(hsl))
}

val SonoraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

val SonoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonoraTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    dynamicAccentColor: Color = DefaultAccent,
    useDynamicAccent: Boolean = true,
    content: @Composable () -> Unit
) {
    val targetAccent = if (useDynamicAccent) dynamicAccentColor else DefaultAccent
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 550),
        label = "accentColor"
    )

    val colorScheme = when (themeMode) {
        ThemeMode.AMOLED -> amoledColorScheme(animatedAccent)
        ThemeMode.DARK -> charcoalColorScheme(animatedAccent)
        ThemeMode.LIGHT -> cleanLightColorScheme(animatedAccent)
    }

    val extraColors = when (themeMode) {
        ThemeMode.AMOLED -> SonoraExtraColors(
            accent = animatedAccent,
            surfaceElevated = Color(0xFF14141A),
            surfaceSubtle = Color(0xFF0A0A0E),
            hairline = Color(0xFF1E1E28),
            textMuted = Color(0xFF8C8C9C),
            miniPlayerBackground = Color(0xF5121218),
            navBarBackground = Color(0xF7000000),
            isAmoled = true
        )
        ThemeMode.DARK -> SonoraExtraColors(
            accent = animatedAccent,
            surfaceElevated = Color(0xFF1E2028),
            surfaceSubtle = Color(0xFF15161C),
            hairline = Color(0xFF282B36),
            textMuted = Color(0xFF9699A8),
            miniPlayerBackground = Color(0xF51C1E26),
            navBarBackground = Color(0xF70F1014),
            isAmoled = false
        )
        ThemeMode.LIGHT -> SonoraExtraColors(
            accent = darkenForLightMode(animatedAccent),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceSubtle = Color(0xFFF3F3F8),
            hairline = Color(0xFFE6E6EE),
            textMuted = Color(0xFF646474),
            miniPlayerBackground = Color(0xF7FFFFFF),
            navBarBackground = Color(0xFAFFFFFF),
            isAmoled = false
        )
    }

    CompositionLocalProvider(LocalSonoraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonoraTypography,
            shapes = SonoraShapes,
            content = content
        )
    }
}

suspend fun extractAccentColor(context: Context, imageUrl: String?): Color {
    if (imageUrl.isNullOrBlank()) return DefaultAccent
    return withContext(Dispatchers.IO) {
        runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(128)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            val bitmap: Bitmap = (result as? SuccessResult)?.image?.toBitmap() ?: return@withContext DefaultAccent
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val rawColor = palette.getVibrantColor(
                palette.getLightVibrantColor(
                    palette.getMutedColor(
                        palette.getDominantColor(0xFFA78BFA.toInt())
                    )
                )
            )
            // Ensure pleasant saturation & luminance on dark AMOLED backgrounds
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(rawColor, hsl)
            hsl[1] = hsl[1].coerceIn(0.35f, 0.85f)
            hsl[2] = hsl[2].coerceIn(0.55f, 0.78f)
            Color(ColorUtils.HSLToColor(hsl))
        }.getOrDefault(DefaultAccent)
    }
}
