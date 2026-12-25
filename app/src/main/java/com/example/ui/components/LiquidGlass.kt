package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.WaveformStyle
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Multi-layer optical Liquid Glass surface: translucent base tint, vertical
 * sheen gradient, angled specular refractive rim border, and delicate top meniscus highlight.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = false,
    intensity: Float = 0.85f,
    accentRim: Color? = null
): Modifier {
    val g = LocalGlassPalette.current
    val fill = if (elevated) g.elevatedFill else g.baseFill
    val adjustedFill = fill.copy(alpha = (fill.alpha * (0.65f + 0.35f * intensity)).coerceIn(0.3f, 0.96f))
    val rimTopColor = (accentRim?.copy(alpha = 0.45f) ?: g.rimTop)
        .copy(alpha = ((accentRim?.let { 0.50f } ?: g.rimTop.alpha) * (0.5f + 0.5f * intensity)).coerceIn(0.15f, 0.95f))
    val rimMidColor = accentRim?.copy(alpha = 0.28f * intensity) ?: g.rimMid.copy(alpha = g.rimMid.alpha * intensity)
    val rimBottomColor = g.rimBottom.copy(alpha = g.rimBottom.alpha * intensity)

    return this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    g.innerSheen.copy(alpha = g.innerSheen.alpha * intensity),
                    adjustedFill,
                    adjustedFill.copy(alpha = (adjustedFill.alpha * 0.94f).coerceIn(0.25f, 0.95f))
                )
            ),
            shape = shape
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    rimTopColor,
                    rimMidColor,
                    Color.Transparent,
                    rimBottomColor
                ),
                start = Offset(0f, 0f),
                end = Offset(900f, 650f)
            ),
            shape = shape
        )
        .drawWithContent {
            drawContent()
            // Subtle top glass meniscus specular line
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = (if (g.isDark) 0.22f else 0.72f) * intensity),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.14f, 1.dp.toPx()),
                end = Offset(size.width * 0.86f, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
}

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val g = LocalGlassPalette.current
    val backdropRes = if (g.isDark) R.drawable.img_liquid_backdrop else R.drawable.img_crystal_backdrop
    val previewPainter = if (LocalInspectionMode.current) painterResource(backdropRes) else null

    val infinite = rememberInfiniteTransition(label = "ambient_drift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift_phase"
    )

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = backdropRes,
            contentDescription = stringResource(R.string.cd_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Static atmospheric veil (cached once, zero per-frame allocation)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (g.isDark) Color(0x5204070F) else Color(0x28F2F6FC))
        )
        // GPU-translated optical caustic glow (cached brush, translated via RenderNode)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = size.width * (-0.28f + 0.56f * drift)
                    translationY = size.height * (-0.34f + 0.10f * sin(drift * PI.toFloat()))
                }
                .drawWithCache {
                    val radius = size.width * 0.72f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            g.accentGlow.copy(alpha = if (g.isDark) 0.12f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = radius
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = glowBrush,
                            radius = radius,
                            center = Offset(size.width * 0.5f, size.height * 0.5f)
                        )
                    }
                }
        )
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentRim: Color? = null,
    cornerRadius: Dp = 26.dp,
    contentPadding: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(cornerRadius),
                elevated = elevated,
                accentRim = accentRim
            )
            .touchSpotlight(accentColor = accentRim ?: LocalGlassPalette.current.accentGlow, alpha = 0.12f)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val g = LocalGlassPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) accentColor else if (g.isDark) Color(0x33FFFFFF) else Color(0x280F172A),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "switch_thumb"
    )
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .size(width = 52.dp, height = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(
                    width = 0.8.dp,
                    color = Color.White.copy(alpha = if (checked) 0.45f else 0.18f),
                    shape = CircleShape
                )
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = with(density) { thumbOffset.toPx() }
                        translationY = with(density) { 2.dp.toPx() }
                    }
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White, Color(0xFFEAF2FA))
                        )
                    )
                    .border(0.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            )
        }
    }
}

data class LiquidNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String
)

/**
 * Floating iOS 26 Liquid Glass capsule navigation dock with spring-sliding glass lens indicator.
 */
@Composable
fun LiquidGlassNavDock(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .liquidGlass(shape = CircleShape, elevated = true, intensity = 0.95f)
                .padding(5.dp)
        ) {
            val itemWidth = maxWidth / items.size
            val density = LocalDensity.current
            val pillOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 440f),
                label = "nav_lens_offset"
            )

            // Sliding optical glass lens pill (GPU translationX — zero relayout during tab switch)
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = with(density) { pillOffset.toPx() } }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (g.isDark) {
                                listOf(Color(0x36FFFFFF), Color(0x1E7DD3FC))
                            } else {
                                listOf(Color(0xFFFFFFFF), Color(0xDCE0F2FE))
                            }
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (g.isDark) Color(0x55FFFFFF) else Color(0xFF0EA5E9).copy(alpha = 0.35f),
                        shape = CircleShape
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (selected) {
                            if (g.isDark) Color.White else Color(0xFF0369A1)
                        } else g.textSecondary,
                        animationSpec = tween(220),
                        label = "nav_item_tint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .testTag(item.testTag)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(index) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 10.5.sp
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassParameterSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "slider"
) {
    val g = LocalGlassPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = g.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .testTag("${testTagPrefix}_dec")
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (g.isDark) Color(0x1FFFFFFF) else Color(0x140F172A))
                        .border(0.8.dp, g.divider, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "−",
                        color = g.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = if (g.isDark) Color(0x28FFFFFF) else Color(0x1F0F172A)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_bar")
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .testTag("${testTagPrefix}_inc")
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (g.isDark) Color(0x1FFFFFFF) else Color(0x140F172A))
                        .border(0.8.dp, g.divider, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        color = g.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Authentic iOS Dynamic Island live audio waveform visualizer.
 */
@Composable
fun AudioWaveformVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    style: WaveformStyle = WaveformStyle.FLUID_BARS,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "island_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val playFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.25f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 320f),
        label = "wave_play_factor"
    )

    when (style) {
        WaveformStyle.FLUID_BARS -> {
            Canvas(modifier = modifier.size(width = 24.dp, height = 16.dp)) {
                val barCount = 6
                val barW = size.width / (barCount * 1.95f)
                val gap = (size.width - barW * barCount) / (barCount - 1)
                for (i in 0 until barCount) {
                    val osc = (sin(phase * 1.8f + WAVEFORM_OFFSETS[i]) * 0.5f + 0.5f)
                    val hRatio = (0.22f + osc * 0.76f * playFactor) * WAVEFORM_WEIGHTS[i]
                    val barH = (size.height * hRatio).coerceAtLeast(2.6.dp.toPx())
                    val x = i * (barW + gap)
                    val y = (size.height - barH) / 2f
                    val barTint = if (i % 2 == 0) accentColor else Color.White.copy(alpha = 0.88f)
                    drawRoundRect(
                        color = barTint.copy(alpha = 0.68f + 0.32f * osc),
                        topLeft = Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }
        WaveformStyle.MINIMAL_DOT -> {
            Canvas(modifier = modifier.size(16.dp)) {
                val pulse = if (isPlaying) (0.75f + 0.25f * sin(phase * 2f)) else 0.55f
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f * pulse),
                    radius = size.minDimension * 0.5f * pulse
                )
                drawCircle(
                    color = accentColor,
                    radius = size.minDimension * 0.26f
                )
            }
        }
        WaveformStyle.PULSE_RING -> {
            Canvas(modifier = modifier.size(18.dp)) {
                val ring = if (isPlaying) (0.68f + 0.28f * (sin(phase * 2f) * 0.5f + 0.5f)) else 0.6f
                drawCircle(
                    color = accentColor.copy(alpha = 0.85f),
                    radius = size.minDimension * 0.34f * ring,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = accentColor,
                    radius = size.minDimension * 0.14f
                )
            }
        }
    }
}

private val WAVEFORM_OFFSETS = floatArrayOf(0.0f, 1.1f, 2.2f, 3.5f, 4.7f, 5.8f)
private val WAVEFORM_WEIGHTS = floatArrayOf(0.56f, 0.88f, 1.0f, 0.92f, 0.78f, 0.50f)
