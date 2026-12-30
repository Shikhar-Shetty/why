package com.why.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.why.app.ui.theme.WhyTheme

@Composable
fun WhyDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable () -> Unit,
) {
    val colors = WhyTheme.colors
    val shape = WhyTheme.shapes.dialog

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = WhyTheme.spacing.lg)
                .clip(shape)
                .background(colors.surfaceElevated)
                .border(
                    width = WhyTheme.spacing.hairline,
                    color = colors.borderStrong,
                    shape = shape,
                )
                .padding(WhyTheme.spacing.lg),
        ) {
            BasicText(
                text = title,
                style = WhyTheme.typography.title.copy(color = colors.textPrimary),
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(WhyTheme.spacing.xxs))
                BasicText(
                    text = subtitle,
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
            }

            Spacer(modifier = Modifier.height(WhyTheme.spacing.md))
            content()

            Spacer(modifier = Modifier.height(WhyTheme.spacing.lg))
            WhyDivider()
            Spacer(modifier = Modifier.height(WhyTheme.spacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                actions()
            }
        }
    }
}
