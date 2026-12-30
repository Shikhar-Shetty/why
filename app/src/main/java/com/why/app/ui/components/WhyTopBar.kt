package com.why.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.why.app.ui.theme.WhyTheme

@Composable
fun WhyTopBar(
    title: String,
    modifier: Modifier = Modifier,
    metaLabel: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = WhyTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = WhyTheme.spacing.screenHorizontal,
                    vertical = WhyTheme.spacing.md,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(WhyTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                }
                Column(verticalArrangement = Arrangement.spacedBy(WhyTheme.spacing.xxs)) {
                    BasicText(
                        text = title,
                        style = WhyTheme.typography.title.copy(color = colors.textPrimary),
                    )
                    if (metaLabel != null) {
                        BasicText(
                            text = metaLabel.uppercase(),
                            style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
                        )
                    }
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        WhyDivider()
    }
}
