package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.CutoutPreset
import com.example.core.model.IslandConfig
import com.example.core.model.IslandExpansionMode
import com.example.core.model.IslandOverlayContent
import com.example.core.model.MediaTrackInfo
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.GlassParameterSlider
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMetricStyle
import kotlin.math.roundToInt

@Composable
fun CalibrationScreen(
    config: IslandConfig,
    isServiceRunning: Boolean,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit,
    onApplyPreset: (CutoutPreset) -> Unit,
    onReset: () -> Unit,
    onForceOverlayExpand: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    var testExpanded by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onForceOverlayExpand(false) }
    }

    val previewContent = remember(testExpanded) {
        if (testExpanded) {
            IslandOverlayContent.Media(
                MediaTrackInfo(
                    packageName = "calibration.preview",
                    appName = "Uji Ukuran",
                    title = "Pratinjau Mode Luas",
                    artist = "Sesuaikan lebar & posisi",
                    accentColorArgb = 0xFF38BDF8L,
                    durationMs = 180_000L,
                    positionMs = 64_000L,
                    isPlaying = true
                )
            )
        } else {
            IslandOverlayContent.Idle
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cal_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = g.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.cal_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = g.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isServiceRunning) EmeraldCharge.copy(alpha = 0.2f)
                                else g.accentGlow.copy(alpha = 0.16f)
                            )
                            .border(
                                0.8.dp,
                                if (isServiceRunning) EmeraldCharge.copy(alpha = 0.55f)
                                else g.accentGlow.copy(alpha = 0.45f),
                                CircleShape
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (isServiceRunning) R.string.cal_live_badge
                                else R.string.cal_preview_badge
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = if (isServiceRunning) EmeraldCharge else g.accentGlow
                        )
                    }
                }
            }

            // Live Alignment Reticle Canvas
            item {
                LiquidGlassCard(elevated = true, contentPadding = 12.dp, cornerRadius = 30.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (testExpanded) 196.dp else 132.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        if (g.isDark) listOf(Color(0xFF0A1120), Color(0xFF060911))
                                        else listOf(Color(0xFFDDE7F3), Color(0xFFEDF2F8))
                                    )
                                )
                                .border(0.8.dp, g.divider, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            // Precision reticle crosshair grid
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                                val lineColor = if (g.isDark) Color(0x287DD3FC) else Color(0x330284C7)
                                // Center vertical axis
                                drawLine(
                                    color = lineColor,
                                    start = Offset(size.width / 2f, 0f),
                                    end = Offset(size.width / 2f, size.height),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dash
                                )
                                // Subtle horizontal grid lines
                                for (i in 1..3) {
                                    val y = size.height * (i / 4f)
                                    drawLine(
                                        color = lineColor.copy(alpha = 0.55f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 0.8.dp.toPx()
                                    )
                                }
                                // Camera punch-hole reference marker at top center
                                drawCircle(
                                    color = if (g.isDark) Color(0x55FFFFFF) else Color(0x550F172A),
                                    radius = 9.dp.toPx(),
                                    center = Offset(size.width / 2f, 22.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }

                            // Live mirrored Dynamic Island capsule
                            DynamicIslandPill(
                                config = config,
                                content = previewContent,
                                expansionMode = if (testExpanded) IslandExpansionMode.EXPANDED else IslandExpansionMode.COMPACT,
                                maxExpandedWidthDp = 320f,
                                onTap = {
                                    testExpanded = !testExpanded
                                    onForceOverlayExpand(testExpanded)
                                },
                                modifier = Modifier.graphicsLayer {
                                    translationX = (if (testExpanded) 0f else config.offsetXDp * 0.65f).dp.toPx()
                                    translationY = (config.offsetYDp * 0.8f + 4f).coerceAtLeast(2f).dp.toPx()
                                }
                            )

                            // Live telemetry coordinates bar at bottom of reticle
                            Text(
                                text = "X:${config.offsetXDp.roundToInt()}  Y:${config.offsetYDp.roundToInt()}  ${config.compactWidthDp.roundToInt()}×${config.compactHeightDp.roundToInt()}dp  R:${config.cornerRadiusDp.roundToInt()}",
                                style = MonoMetricStyle.copy(fontSize = 10.5.sp),
                                color = g.textSecondary,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                                    .clip(CircleShape)
                                    .background(if (g.isDark) Color(0x99050912) else Color(0xB8FFFFFF))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        // Action row under reticle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CalibrationActionChip(
                                icon = if (testExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                label = stringResource(
                                    if (testExpanded) R.string.cal_collapse_toggle
                                    else R.string.cal_expand_toggle
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cal_toggle_expand"),
                                onClick = {
                                    testExpanded = !testExpanded
                                    onForceOverlayExpand(testExpanded)
                                }
                            )
                            CalibrationActionChip(
                                icon = Icons.Rounded.CenterFocusStrong,
                                label = "Tengah X",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cal_center_x"),
                                onClick = { onUpdateConfig { it.copy(offsetXDp = 0f) } }
                            )
                        }
                    }
                }
            }

            // Cutout Presets
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.cal_presets),
                        style = MaterialTheme.typography.titleMedium,
                        color = g.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CutoutPreset.entries.forEach { preset ->
                            val isActive = config.offsetXDp.roundToInt() == preset.offsetXDp.roundToInt() &&
                                config.compactWidthDp.roundToInt() == preset.widthDp.roundToInt() &&
                                config.compactHeightDp.roundToInt() == preset.heightDp.roundToInt()
                            Column(
                                modifier = Modifier
                                    .liquidGlass(
                                        shape = RoundedCornerShape(20.dp),
                                        accentRim = if (isActive) MaterialTheme.colorScheme.primary else null
                                    )
                                    .testTag("preset_${preset.id}")
                                    .clickable { onApplyPreset(preset) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else g.textPrimary
                                )
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = g.textTertiary
                                )
                            }
                        }
                    }
                }
            }

            // Position & Dimensions Card
            item {
                LiquidGlassCard(contentPadding = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Posisi & Dimensi",
                            style = MaterialTheme.typography.titleMedium,
                            color = g.textPrimary
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_pos_x),
                            valueText = "${config.offsetXDp.roundToInt()} dp",
                            value = config.offsetXDp,
                            range = -140f..140f,
                            onValueChange = { v -> onUpdateConfig { it.copy(offsetXDp = v) } },
                            onDecrement = { onUpdateConfig { it.copy(offsetXDp = (it.offsetXDp - 1f).coerceIn(-140f, 140f)) } },
                            onIncrement = { onUpdateConfig { it.copy(offsetXDp = (it.offsetXDp + 1f).coerceIn(-140f, 140f)) } },
                            testTagPrefix = "pos_x"
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_pos_y),
                            valueText = "${config.offsetYDp.roundToInt()} dp",
                            value = config.offsetYDp,
                            range = -12f..120f,
                            onValueChange = { v -> onUpdateConfig { it.copy(offsetYDp = v) } },
                            onDecrement = { onUpdateConfig { it.copy(offsetYDp = (it.offsetYDp - 1f).coerceIn(-12f, 120f)) } },
                            onIncrement = { onUpdateConfig { it.copy(offsetYDp = (it.offsetYDp + 1f).coerceIn(-12f, 120f)) } },
                            testTagPrefix = "pos_y"
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_width),
                            valueText = "${config.compactWidthDp.roundToInt()} dp",
                            value = config.compactWidthDp,
                            range = 72f..240f,
                            onValueChange = { v -> onUpdateConfig { it.copy(compactWidthDp = v) } },
                            onDecrement = { onUpdateConfig { it.copy(compactWidthDp = (it.compactWidthDp - 2f).coerceIn(72f, 240f)) } },
                            onIncrement = { onUpdateConfig { it.copy(compactWidthDp = (it.compactWidthDp + 2f).coerceIn(72f, 240f)) } },
                            testTagPrefix = "width"
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_height),
                            valueText = "${config.compactHeightDp.roundToInt()} dp",
                            value = config.compactHeightDp,
                            range = 24f..54f,
                            onValueChange = { v -> onUpdateConfig { it.copy(compactHeightDp = v) } },
                            onDecrement = { onUpdateConfig { it.copy(compactHeightDp = (it.compactHeightDp - 1f).coerceIn(24f, 54f)) } },
                            onIncrement = { onUpdateConfig { it.copy(compactHeightDp = (it.compactHeightDp + 1f).coerceIn(24f, 54f)) } },
                            testTagPrefix = "height"
                        )
                    }
                }
            }

            // Optics & Scale Card
            item {
                LiquidGlassCard(contentPadding = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Skala & Optik Kaca",
                            style = MaterialTheme.typography.titleMedium,
                            color = g.textPrimary
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_scale),
                            valueText = "%.2f×".format(config.scale),
                            value = config.scale,
                            range = 0.75f..1.45f,
                            onValueChange = { v -> onUpdateConfig { it.copy(scale = v) } },
                            onDecrement = { onUpdateConfig { it.copy(scale = (it.scale - 0.02f).coerceIn(0.75f, 1.45f)) } },
                            onIncrement = { onUpdateConfig { it.copy(scale = (it.scale + 0.02f).coerceIn(0.75f, 1.45f)) } },
                            testTagPrefix = "scale"
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_radius),
                            valueText = "${config.cornerRadiusDp.roundToInt()} dp",
                            value = config.cornerRadiusDp,
                            range = 10f..34f,
                            onValueChange = { v -> onUpdateConfig { it.copy(cornerRadiusDp = v) } },
                            onDecrement = { onUpdateConfig { it.copy(cornerRadiusDp = (it.cornerRadiusDp - 1f).coerceIn(10f, 34f)) } },
                            onIncrement = { onUpdateConfig { it.copy(cornerRadiusDp = (it.cornerRadiusDp + 1f).coerceIn(10f, 34f)) } },
                            testTagPrefix = "radius"
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_expanded_scale),
                            valueText = "${(config.expandedWidthScale * 100).roundToInt()}%",
                            value = config.expandedWidthScale,
                            range = 0.82f..1.12f,
                            onValueChange = { v -> onUpdateConfig { it.copy(expandedWidthScale = v) } },
                            onDecrement = { onUpdateConfig { it.copy(expandedWidthScale = (it.expandedWidthScale - 0.02f).coerceIn(0.82f, 1.12f)) } },
                            onIncrement = { onUpdateConfig { it.copy(expandedWidthScale = (it.expandedWidthScale + 0.02f).coerceIn(0.82f, 1.12f)) } },
                            testTagPrefix = "exp_scale"
                        )
                        GlassParameterSlider(
                            label = stringResource(R.string.cal_glass_intensity),
                            valueText = "${(config.glassIntensity * 100).roundToInt()}%",
                            value = config.glassIntensity,
                            range = 0.25f..1.0f,
                            onValueChange = { v -> onUpdateConfig { it.copy(glassIntensity = v) } },
                            onDecrement = { onUpdateConfig { it.copy(glassIntensity = (it.glassIntensity - 0.05f).coerceIn(0.25f, 1.0f)) } },
                            onIncrement = { onUpdateConfig { it.copy(glassIntensity = (it.glassIntensity + 0.05f).coerceIn(0.25f, 1.0f)) } },
                            testTagPrefix = "glass_int"
                        )

                        Spacer(Modifier.height(4.dp))

                        // Auto-collapse duration selector
                        Text(
                            text = stringResource(R.string.cal_auto_collapse),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = g.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3 to "3 dtk", 5 to "5 dtk", 8 to "8 dtk", 0 to "Manual").forEach { (sec, label) ->
                                val selected = config.autoCollapseSeconds == sec
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else if (g.isDark) Color(0x14FFFFFF) else Color(0x0E0F172A)
                                        )
                                        .border(
                                            0.8.dp,
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                            else g.divider,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onUpdateConfig { it.copy(autoCollapseSeconds = sec) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else g.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reset Calibration button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .liquidGlass(shape = CircleShape)
                        .testTag("cal_reset_btn")
                        .clickable(onClick = onReset),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.cal_reset),
                        tint = g.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.cal_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = g.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (g.isDark) Color(0x16FFFFFF) else Color(0x120F172A))
            .border(0.8.dp, g.divider, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
            color = g.textPrimary
        )
    }
}
