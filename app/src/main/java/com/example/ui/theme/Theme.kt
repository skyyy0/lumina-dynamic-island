package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.ThemePreference

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val baseFill: Color,
    val elevatedFill: Color,
    val dockFill: Color,
    val rimTop: Color,
    val rimMid: Color,
    val rimBottom: Color,
    val innerSheen: Color,
    val divider: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    baseFill = Color(0xCC0B1222),
    elevatedFill = Color(0xDD131E34),
    dockFill = Color(0xE00A101E),
    rimTop = Color(0x66FFFFFF),
    rimMid = Color(0x287DD3FC),
    rimBottom = Color(0x22FFFFFF),
    innerSheen = Color(0x18FFFFFF),
    divider = Color(0x1EFFFFFF),
    accentGlow = GlacialCyan,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    positive = EmeraldCharge,
    warning = AmberTimer,
    danger = RoseAlert
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    baseFill = Color(0xB8FFFFFF),
    elevatedFill = Color(0xDAFFFFFF),
    dockFill = Color(0xCCFFFFFF),
    rimTop = Color(0xF5FFFFFF),
    rimMid = Color(0x660EA5E9),
    rimBottom = Color(0x5594A3B8),
    innerSheen = Color(0x88FFFFFF),
    divider = Color(0x1A0F172A),
    accentGlow = CrystalSapphire,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    positive = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48)
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

private val DarkScheme = darkColorScheme(
    primary = SapphirePulse,
    onPrimary = Color(0xFF04111D),
    primaryContainer = Color(0xFF0E3452),
    onPrimaryContainer = SkyHighlight,
    secondary = IceViolet,
    onSecondary = Color(0xFF10132E),
    tertiary = EmeraldCharge,
    background = ObsidianVoid,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x1AFFFFFF),
    error = RoseAlert
)

private val LightScheme = lightColorScheme(
    primary = CrystalSapphire,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF075985),
    secondary = CrystalViolet,
    onSecondary = Color.White,
    tertiary = Color(0xFF059669),
    background = CrystalCanvas,
    onBackground = LightTextPrimary,
    surface = CrystalSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = CrystalSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0x330F172A),
    outlineVariant = Color(0x170F172A),
    error = Color(0xFFE11D48)
)

private val LuminaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun LuminaTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }
    val colors = if (isDark) DarkScheme else LightScheme
    val glass = if (isDark) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalGlassPalette provides glass) {
        MaterialTheme(
            colorScheme = colors,
            typography = LuminaTypography,
            shapes = LuminaShapes,
            content = content
        )
    }
}
