package com.why.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WhyHomeNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.46f)
            lineTo(w * 0.86f, h * 0.86f)
            lineTo(w * 0.14f, h * 0.86f)
            close()
        }
        drawPath(path = path, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.40f, h * 0.86f),
            end = Offset(w * 0.40f, h * 0.62f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.60f, h * 0.86f),
            end = Offset(w * 0.60f, h * 0.62f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun WhyAppsNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = 1.7.dp.toPx())
        val w = this.size.width
        val h = this.size.height
        val cell = w * 0.31f
        val r = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        val left = w * 0.13f
        val right = w * 0.56f
        val top = h * 0.13f
        val bottom = h * 0.56f

        drawRoundRect(tint, Offset(left, top), Size(cell, cell), r, style = stroke)
        drawRoundRect(tint, Offset(right, top), Size(cell, cell), r, style = stroke)
        drawRoundRect(tint, Offset(left, bottom), Size(cell, cell), r, style = stroke)
        drawRoundRect(tint, Offset(right, bottom), Size(cell, cell), r, style = stroke)
    }
}

@Composable
fun WhyReviewNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Baseline
        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.84f),
            end = Offset(w * 0.88f, h * 0.84f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        // Three vertical bars
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.84f),
            end = Offset(w * 0.28f, h * 0.52f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.84f),
            end = Offset(w * 0.50f, h * 0.24f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.84f),
            end = Offset(w * 0.72f, h * 0.40f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun WhySettingsNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = 1.7.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val rows = listOf(0.28f to 0.36f, 0.50f to 0.66f, 0.72f to 0.44f)
        rows.forEach { (yFrac, knobFrac) ->
            val y = h * yFrac
            val kx = w * knobFrac
            drawLine(
                color = tint,
                start = Offset(w * 0.14f, y),
                end = Offset(w * 0.86f, y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = tint,
                radius = 2.6.dp.toPx(),
                center = Offset(kx, y),
            )
        }
    }
}

@Composable
fun WhyWindowsNavIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = 1.7.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w * 0.50f, h * 0.50f)
        drawCircle(
            color = tint,
            radius = w * 0.36f,
            center = center,
            style = Stroke(width = strokeWidth),
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(w * 0.50f, h * 0.28f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(w * 0.66f, h * 0.56f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}
