package com.why.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.why.app.ui.theme.WhyTheme

enum class WhyButtonVariant {
    Primary,
    Secondary,
    Ghost,
    Destructive,
}

@Composable
fun WhyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: WhyButtonVariant = WhyButtonVariant.Primary,
    enabled: Boolean = true,
) {
    val colors = WhyTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val targetContainer = when (variant) {
        WhyButtonVariant.Primary -> colors.accent
        WhyButtonVariant.Secondary -> if (pressed) colors.surfaceElevated else colors.surface
        WhyButtonVariant.Ghost -> if (pressed) colors.surface else Color.Transparent
        WhyButtonVariant.Destructive -> Color.Transparent
    }
    val targetBorder = when (variant) {
        WhyButtonVariant.Primary -> colors.accent
        WhyButtonVariant.Secondary -> if (pressed) colors.borderStrong else colors.border
        WhyButtonVariant.Ghost -> Color.Transparent
        WhyButtonVariant.Destructive -> colors.destructive.copy(alpha = if (pressed) 0.9f else 0.5f)
    }
    val contentColor = when (variant) {
        WhyButtonVariant.Primary -> colors.onAccent
        WhyButtonVariant.Secondary -> colors.textPrimary
        WhyButtonVariant.Ghost -> colors.textSecondary
        WhyButtonVariant.Destructive -> colors.destructive
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 120),
        label = "WhyButtonContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(durationMillis = 120),
        label = "WhyButtonBorder",
    )

    val shape = WhyTheme.shapes.control

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(containerColor)
            .border(
                width = WhyTheme.spacing.hairline,
                color = borderColor,
                shape = shape,
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = WhyTheme.spacing.md, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = WhyTheme.typography.label.copy(color = contentColor),
        )
    }
}
