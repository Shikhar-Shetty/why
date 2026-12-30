package com.why.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Minimal corner radii inspired by Linear and Nothing OS.
 * Avoids large pill/card rounding in favor of crisp architectural geometry.
 */
@Immutable
data class WhyShapes(
    val none: Shape = RoundedCornerShape(0.dp),
    val subtle: Shape = RoundedCornerShape(2.dp),
    val control: Shape = RoundedCornerShape(4.dp),
    val dialog: Shape = RoundedCornerShape(6.dp),
)

val DefaultWhyShapes = WhyShapes()
