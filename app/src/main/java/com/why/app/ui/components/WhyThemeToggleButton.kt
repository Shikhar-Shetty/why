package com.why.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.why.app.ui.theme.WhyTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Icon-only light/dark theme toggle drawn with crisp geometric strokes.
 * Shows a sun icon when dark (tap for light) and a crescent moon when light (tap for dark).
 */
@Composable
fun WhyThemeToggleButton(
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WhyTheme.colors
    val shape = WhyTheme.shapes.control
    val description = if (isDarkTheme) "Switch to light theme" else "Switch to dark theme"

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(shape)
            .background(colors.surface)
            .border(WhyTheme.spacing.hairline, colors.border, shape)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val stroke = 1.6.dp.toPx()
            val iconColor = colors.textPrimary
            val cx = size.width / 2f
            val cy = size.height / 2f

            if (isDarkTheme) {
                // Sun icon
                val coreRadius = size.minDimension * 0.22f
                drawCircle(
                    color = iconColor,
                    radius = coreRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
                val innerR = size.minDimension * 0.34f
                val outerR = size.minDimension * 0.47f
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * (PI / 180.0)
                    val sx = cx + (innerR * cos(angle)).toFloat()
                    val sy = cy + (innerR * sin(angle)).toFloat()
                    val ex = cx + (outerR * cos(angle)).toFloat()
                    val ey = cy + (outerR * sin(angle)).toFloat()
                    drawLine(
                        color = iconColor,
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            } else {
                // Minimal crescent moon icon
                val r = size.minDimension * 0.36f
                drawCircle(
                    color = iconColor,
                    radius = r,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = colors.surface,
                    radius = r * 0.85f,
                    center = Offset(cx + r * 0.45f, cy - r * 0.35f),
                )
            }
        }
    }
}
