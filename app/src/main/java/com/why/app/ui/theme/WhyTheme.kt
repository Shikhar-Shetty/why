package com.why.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalWhyColors = staticCompositionLocalOf { WhyDarkColors }
val LocalWhyTypography = staticCompositionLocalOf { DefaultWhyTypography }
val LocalWhySpacing = staticCompositionLocalOf { DefaultWhySpacing }
val LocalWhyShapes = staticCompositionLocalOf { DefaultWhyShapes }

object WhyTheme {
    val colors: WhyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWhyColors.current

    val typography: WhyTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalWhyTypography.current

    val spacing: WhySpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalWhySpacing.current

    val shapes: WhyShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalWhyShapes.current
}

@Composable
private fun animateColor(target: Color): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 180),
        label = "WhyThemeColor",
    ).value

@Composable
fun WhyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) WhyDarkColors else WhyLightColors

    val animatedColors = WhyColors(
        isDark = palette.isDark,
        background = animateColor(palette.background),
        surface = animateColor(palette.surface),
        surfaceElevated = animateColor(palette.surfaceElevated),
        border = animateColor(palette.border),
        borderStrong = animateColor(palette.borderStrong),
        divider = animateColor(palette.divider),
        textPrimary = animateColor(palette.textPrimary),
        textSecondary = animateColor(palette.textSecondary),
        textTertiary = animateColor(palette.textTertiary),
        accent = animateColor(palette.accent),
        onAccent = animateColor(palette.onAccent),
        destructive = animateColor(palette.destructive),
        scrim = animateColor(palette.scrim),
    )

    CompositionLocalProvider(
        LocalWhyColors provides animatedColors,
        LocalWhyTypography provides DefaultWhyTypography,
        LocalWhySpacing provides DefaultWhySpacing,
        LocalWhyShapes provides DefaultWhyShapes,
        content = content,
    )
}
