package com.why.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class WhySpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
    val hairline: Dp = 1.dp,
    val screenHorizontal: Dp = 20.dp,
    val minTouchTarget: Dp = 48.dp,
)

val DefaultWhySpacing = WhySpacing()
