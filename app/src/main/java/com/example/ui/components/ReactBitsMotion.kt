package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Traveling optical sheen text inspired by ReactBits ShinyText.
 * Renders sheen purely inside the GPU draw phase for zero per-frame recompositions.
 */
@Composable
fun ShimmerText(
    text: String,
    style: TextStyle,
    baseColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier,
    durationMs: Int = 4200
) {
    val infinite = rememberInfiniteTransition(label = "shimmer_text")
    val shift by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    Text(
        text = text,
        style = style,
        color = baseColor,
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val bandWidth = size.width * 0.45f
                val startX = shift * (size.width + bandWidth) - bandWidth
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlightColor.copy(alpha = 0.9f), Color.Transparent),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, size.height)
                    ),
                    blendMode = BlendMode.SrcAtop
                )
            }
    )
}

/**
 * Rolling odometer numeric display inspired by ReactBits AnimatedCounter.
 */
@Composable
fun OdometerText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier) {
        text.forEachIndexed { idx, char ->
            AnimatedContent(
                targetState = char,
                transitionSpec = {
                    val dir = if (targetState >= initialState) 1 else -1
                    (slideInVertically(spring(dampingRatio = 0.78f, stiffness = 460f)) { it / 2 * dir } +
                        fadeIn(tween(140)))
                        .togetherWith(
                            slideOutVertically(tween(120)) { -it / 2 * dir } +
                                fadeOut(tween(100))
                        )
                },
                label = "odometer_digit_$idx"
            ) { ch ->
                Text(text = ch.toString(), style = style, color = color)
            }
        }
    }
}

/**
 * Subtle orbiting specular border highlight inspired by ReactBits StarBorder
 * and Refero dark glass utility hairline borders.
 */
fun Modifier.specularOrbitBorder(
    active: Boolean,
    cornerRadius: Dp = 28.dp,
    accentColor: Color = Color(0xFF7DD3FC),
    strokeWidth: Dp = 1.1.dp
): Modifier = composed {
    if (!active) return@composed this
    val infinite = rememberInfiniteTransition(label = "orbit_border")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    drawWithContent {
        drawContent()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.58f
        val ry = size.height * 0.58f
        val sx = cx + cos(angle) * rx
        val sy = cy + sin(angle) * ry
        val ex = cx - cos(angle) * rx
        val ey = cy - sin(angle) * ry
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    accentColor.copy(alpha = 0.42f),
                    Color.Transparent,
                    Color.Transparent
                ),
                start = Offset(sx, sy),
                end = Offset(ex, ey)
            ),
            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
            style = Stroke(width = strokeWidth.toPx())
        )
    }
}

/**
 * Touch-reactive optical spotlight highlight inspired by ReactBits SpotlightCard.
 */
fun Modifier.touchSpotlight(
    accentColor: Color = Color(0xFF7DD3FC),
    alpha: Float = 0.16f
): Modifier = composed {
    var spot by remember { mutableStateOf<Offset?>(null) }
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    spot = down.position
                    waitForUpOrCancellation()
                    spot = null
                }
            }
        }
        .drawWithContent {
            drawContent()
            val pos = spot ?: return@drawWithContent
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = alpha),
                        Color.Transparent
                    ),
                    center = pos,
                    radius = size.maxDimension * 0.48f
                ),
                center = pos,
                radius = size.maxDimension * 0.48f
            )
        }
}
