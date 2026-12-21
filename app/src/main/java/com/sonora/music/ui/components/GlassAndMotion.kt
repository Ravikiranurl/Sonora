package com.sonora.music.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sonora.music.ui.theme.LocalSonoraColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Tactile spring bounce scale on press — gives every interactive element a luxury feel.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Subtle staggered slide-up + fade-in entrance animation for cards, sections, and rows.
 */
@Composable
fun AnimatedEntrance(
    delayMs: Int = 0,
    offsetYDp: Float = 18f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "entranceAlpha"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else offsetYDp,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessLow
        ),
        label = "entranceY"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        }
    ) {
        content()
    }
}

/**
 * Multi-layered frosted glass surface with translucent fill, specular top highlight border,
 * and subtle depth — tuned for pure black AMOLED & light themes alike.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tint: Color = Color.Unspecified,
    borderAlpha: Float = 0.16f,
    fillAlpha: Float = 0.72f,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val extra = LocalSonoraColors.current
    val isLight = !extra.isAmoled && MaterialTheme.colorScheme.background.red > 0.7f
    val baseFill = if (tint != Color.Unspecified) tint else {
        if (isLight) Color.White.copy(alpha = 0.82f)
        else Color(0xFF16161F).copy(alpha = fillAlpha)
    }
    val topHighlight = if (isLight) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = borderAlpha)
    val bottomEdge = if (isLight) Color.Black.copy(alpha = 0.08f) else extra.accent.copy(alpha = borderAlpha * 0.65f)

    Box(
        modifier = modifier
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, ambientColor = extra.accent.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.6f)) else Modifier)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0f to baseFill.copy(alpha = (baseFill.alpha + 0.08f).coerceAtMost(0.95f)),
                    1f to baseFill
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    0f to topHighlight,
                    0.5f to Color.White.copy(alpha = if (isLight) 0.25f else 0.05f),
                    1f to bottomEdge
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Ambient breathing Aurora glow backdrop drifting lazily behind the entire app.
 * Uses real GPU blur on Android 12+ (API 31+) and smooth radial gradients on older devices.
 */
@Composable
fun AuroraAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val extra = LocalSonoraColors.current
    val isLight = !extra.isAmoled && MaterialTheme.colorScheme.background.red > 0.7f
    val primaryGlow by animateColorAsState(
        targetValue = extra.accent,
        animationSpec = tween(durationMillis = 1200),
        label = "auroraPrimary"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = Color(
            red = (extra.accent.red * 0.55f + 0.25f).coerceIn(0f, 1f),
            green = (extra.accent.green * 0.4f + 0.15f).coerceIn(0f, 1f),
            blue = (extra.accent.blue * 0.85f + 0.15f).coerceIn(0f, 1f),
            alpha = 1f
        ),
        animationSpec = tween(durationMillis = 1400),
        label = "auroraSecondary"
    )

    val transition = rememberInfiniteTransition(label = "aurora")
    val driftX by transition.animateFloat(
        initialValue = -28f, targetValue = 36f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftX"
    )
    val driftY by transition.animateFloat(
        initialValue = -18f, targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(11500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftY"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(7500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val orbAlpha = (if (isLight) 0.18f else 0.24f) * intensity
    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(90.dp) else Modifier

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top-left primary accent aurora orb
        Box(
            modifier = Modifier
                .offset { IntOffset(driftX.roundToInt() - 120, driftY.roundToInt() - 140) }
                .size(340.dp)
                .scale(pulse)
                .then(blurMod)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0f to primaryGlow.copy(alpha = orbAlpha),
                        0.6f to primaryGlow.copy(alpha = orbAlpha * 0.3f),
                        1f to Color.Transparent
                    )
                )
        )
        // Top-right cool complementary aurora orb
        Box(
            modifier = Modifier
                .offset { IntOffset((220 - driftX * 0.8f).roundToInt(), (110 + driftY).roundToInt()) }
                .size(280.dp)
                .scale(2f - pulse)
                .then(blurMod)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0f to secondaryGlow.copy(alpha = orbAlpha * 0.72f),
                        0.65f to secondaryGlow.copy(alpha = orbAlpha * 0.18f),
                        1f to Color.Transparent
                    )
                )
        )
        // Bottom subtle glow behind floating glass dock
        Box(
            modifier = Modifier
                .offset { IntOffset((60 + driftX * 0.5f).roundToInt(), 1550) }
                .size(320.dp)
                .then(blurMod)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0f to primaryGlow.copy(alpha = orbAlpha * 0.38f),
                        1f to Color.Transparent
                    )
                )
        )
    }
}

/**
 * Gently pulsing live dot indicator (used next to SONORA wordmark & live badges).
 */
@Composable
fun LivePulseDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val scale by transition.animateFloat(
        initialValue = 0.8f, targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "dotRingScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.7f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "dotRingAlpha"
    )
    Box(modifier = modifier.size(10.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .scale(scale)
                .alpha(alpha)
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Smooth shimmer brush for glass loading skeletons.
 */
@Composable
fun rememberGlassShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "glassShimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    val highlight = Color.White.copy(alpha = 0.14f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = androidx.compose.ui.geometry.Offset(translate - 320f, 0f),
        end = androidx.compose.ui.geometry.Offset(translate, 240f)
    )
}
