package com.why.app.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.why.app.ui.theme.WhyTheme

@Composable
fun WhySectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text.uppercase(),
        modifier = modifier,
        style = WhyTheme.typography.monoLabel.copy(
            color = WhyTheme.colors.textTertiary,
        ),
    )
}
