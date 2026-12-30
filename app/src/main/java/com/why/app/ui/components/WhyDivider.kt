package com.why.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.why.app.ui.theme.WhyTheme

@Composable
fun WhyDivider(
    modifier: Modifier = Modifier,
    color: Color = WhyTheme.colors.divider,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(WhyTheme.spacing.hairline)
            .background(color),
    )
}

@Composable
fun WhyVerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = WhyTheme.colors.divider,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(WhyTheme.spacing.hairline)
            .background(color),
    )
}
