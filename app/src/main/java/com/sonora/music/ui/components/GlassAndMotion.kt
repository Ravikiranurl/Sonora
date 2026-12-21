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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sonora.music.ui.theme.LocalSonoraColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Refined, restrained tactile press animation — crisp and responsive like native iOS/Android flagship apps.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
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
 * Clean staggered slide-up + fade-in entrance with smooth deceleration.
 */
@Composable
fun AnimatedEntrance(
    delayMs: Int = 0,
    offsetYDp: Float = 14f,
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
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "entranceAlpha"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else offsetYDp,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = Spring.StiffnessMediumLow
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
 * Refined, ultra-clean frosted glass container with subtle hairline specular border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    tint: Color = Color.Unspecified,
    borderAlpha: Float = 0.12f,
    fillAlpha: Float = 0.68f,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val baseFill = if (tint != Color.Unspecified) tint else {
        if (isLight) Color.White.copy(alpha = 0.84f)
        else Color(0xFF141418).copy(alpha = fillAlpha)
    }
    val topBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = borderAlpha)
    val bottomBorder = if (isLight) Color.Black.copy(alpha = 0.04f) else Color.White.copy(alpha = borderAlpha * 0.35f)

    Box(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0f to baseFill.copy(alpha = (baseFill.alpha + 0.06f).coerceAtMost(0.96f)),
                    1f to baseFill
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    0f to topBorder,
                    1f to bottomBorder
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Tasteful, subtle GPU-blurred ambient glow behind the OLED black canvas.
 * Smoothly shifts hue to match the currently playing track without overpowering the music.
 */
@Composable
fun AuroraAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val extra = LocalSonoraColors.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val glowColor by animateColorAsState(
        targetValue = extra.accent,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "ambientHue"
    )

    val transition = rememberInfiniteTransition(label = "ambientDrift")
    val driftX by transition.animateFloat(
        initialValue = -22f, targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(12000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftX"
    )
    val driftY by transition.animateFloat(
        initialValue = -14f, targetValue = 22f,
        animationSpec = infiniteRepeatable(tween(14000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftY"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )

    val alphaScale = (if (isLight) 0.12f else 0.16f) * intensity
    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(100.dp) else Modifier

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(driftX.roundToInt() - 100, driftY.roundToInt() - 180) }
                .size(380.dp)
                .scale(breathe)
                .then(blurMod)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0f to glowColor.copy(alpha = alphaScale),
                        0.55f to glowColor.copy(alpha = alphaScale * 0.3f),
                        1f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .offset { IntOffset((180 - driftX).roundToInt(), 1480) }
                .size(340.dp)
                .scale(2f - breathe)
                .then(blurMod)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0f to glowColor.copy(alpha = alphaScale * 0.45f),
                        1f to Color.Transparent
                    )
                )
        )
    }
}

@Composable
fun LivePulseDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val scale by transition.animateFloat(
        initialValue = 0.85f, targetValue = 1.65f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "dotRingScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.6f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "dotRingAlpha"
    )
    Box(modifier = modifier.size(10.dp), contentAlignment = Alignment.Center) {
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
                .size(5.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun rememberGlassShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "glassShimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
    val highlight = Color.White.copy(alpha = 0.1f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 320f, 0f),
        end = Offset(translate, 220f)
    )
}
