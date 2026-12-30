package com.why.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Monochromatic matte black and off-white color palette for Why.
 * Intentionally flat with zero gradients and crisp contrast ratios for accessibility.
 */
@Immutable
data class WhyColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderStrong: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val destructive: Color,
    val scrim: Color,
)

val WhyDarkColors = WhyColors(
    isDark = true,
    background = Color(0xFF0A0A0A),
    surface = Color(0xFF111111),
    surfaceElevated = Color(0xFF181818),
    border = Color(0xFF242424),
    borderStrong = Color(0xFF3A3A3A),
    divider = Color(0xFF1C1C1C),
    textPrimary = Color(0xFFF2F1ED),
    textSecondary = Color(0xFF9A9A95),
    textTertiary = Color(0xFF666661),
    accent = Color(0xFFF2F1ED),
    onAccent = Color(0xFF0A0A0A),
    destructive = Color(0xFFD9534F),
    scrim = Color(0xB3000000),
)

val WhyLightColors = WhyColors(
    isDark = false,
    background = Color(0xFFF5F4F0),
    surface = Color(0xFFECEBE6),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0xFFD6D4CE),
    borderStrong = Color(0xFFB5B2AA),
    divider = Color(0xFFE0DED8),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF5A5955),
    textTertiary = Color(0xFF8A8882),
    accent = Color(0xFF111111),
    onAccent = Color(0xFFF5F4F0),
    destructive = Color(0xFFB8322E),
    scrim = Color(0x66111111),
)
