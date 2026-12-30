package com.why.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.why.app.ui.theme.WhyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WhyAppIcon(
    packageName: String,
    displayName: String,
    loadIcon: (String) -> Drawable?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val colors = WhyTheme.colors
    val shape = WhyTheme.shapes.control

    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = packageName) {
        value = withContext(Dispatchers.IO) {
            loadIcon(packageName)?.toSafeImageBitmap(sizePx = 96)
        }
    }

    val bitmap = bitmapState.value
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "$displayName icon",
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(WhyTheme.spacing.hairline, colors.border, shape),
            contentScale = ContentScale.Crop,
        )
    } else {
        val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(colors.surface)
                .border(WhyTheme.spacing.hairline, colors.border, shape),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = initial,
                style = WhyTheme.typography.monoLabel.copy(color = colors.textSecondary),
            )
        }
    }
}

private fun Drawable.toSafeImageBitmap(sizePx: Int): ImageBitmap {
    val w = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(sizePx) else sizePx
    val h = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(sizePx) else sizePx
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
