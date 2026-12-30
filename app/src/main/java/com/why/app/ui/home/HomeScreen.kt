package com.why.app.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.why.app.domain.model.WhyEntry
import com.why.app.ui.components.WhyButton
import com.why.app.ui.components.WhyButtonVariant
import com.why.app.ui.components.WhyDialog
import com.why.app.ui.components.WhyDivider
import com.why.app.ui.components.WhySectionHeader
import com.why.app.ui.components.WhyTextField
import com.why.app.ui.components.WhyTopBar
import com.why.app.ui.theme.WhyTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleTheme: () -> Unit,
    onDraftTitleChange: (String) -> Unit,
    onAddEntryClick: () -> Unit,
    onDismissDialog: () -> Unit,
    onSubmitDraft: () -> Unit,
    onToggleArchived: (WhyEntry) -> Unit,
    onDeleteEntry: (WhyEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        WhyTopBar(
            title = "Why",
            metaLabel = "foundation · ${if (uiState.isDarkTheme) "dark" else "light"}",
            trailing = {
                WhyButton(
                    label = if (uiState.isDarkTheme) "Light" else "Dark",
                    onClick = onToggleTheme,
                    variant = WhyButtonVariant.Secondary,
                )
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .animateContentSize(animationSpec = tween(durationMillis = 160)),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            item(key = "intro") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    BasicText(
                        text = "Built with restraint.",
                        style = WhyTheme.typography.display.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "Custom Jetpack Compose design system backed by Room, Hilt, and Kotlin Flow.",
                        style = WhyTheme.typography.body.copy(color = colors.textSecondary),
                    )
                }
            }

            item(key = "composer") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    WhyDivider()
                    Spacer(modifier = Modifier.height(spacing.xs))
                    WhySectionHeader(text = "Entries · Room + SQLite")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WhyTextField(
                            value = uiState.draftTitle,
                            onValueChange = onDraftTitleChange,
                            placeholder = "Add a starter entry…",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onSubmitDraft() }),
                        )
                        WhyButton(
                            label = "Add",
                            onClick = onSubmitDraft,
                            enabled = uiState.draftTitle.isNotBlank(),
                            variant = WhyButtonVariant.Primary,
                        )
                    }
                }
            }

            if (uiState.entries.isEmpty()) {
                item(key = "empty_entries") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = spacing.hairline,
                                color = colors.border,
                                shape = WhyTheme.shapes.subtle,
                            )
                            .padding(spacing.lg),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                            BasicText(
                                text = "No local entries yet.",
                                style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                            )
                            BasicText(
                                text = "Add one above or use the dialog preview below to verify Room persistence.",
                                style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.entries,
                    key = { it.id },
                ) { entry ->
                    WhyEntryRow(
                        entry = entry,
                        onToggleArchived = { onToggleArchived(entry) },
                        onDelete = { onDeleteEntry(entry) },
                    )
                }
            }

            item(key = "design_system_preview") {
                DesignSystemPreviewSection(
                    onOpenDialog = onAddEntryClick,
                )
            }
        }
    }

    if (uiState.isAddDialogOpen) {
        WhyDialog(
            title = "New Entry",
            subtitle = "Persisted locally via Room and exposed through Flow.",
            onDismissRequest = onDismissDialog,
            content = {
                WhyTextField(
                    value = uiState.draftTitle,
                    onValueChange = onDraftTitleChange,
                    label = "Title",
                    placeholder = "Why does this matter?",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmitDraft() }),
                )
            },
            actions = {
                WhyButton(
                    label = "Cancel",
                    onClick = onDismissDialog,
                    variant = WhyButtonVariant.Ghost,
                )
                Spacer(modifier = Modifier.width(spacing.xs))
                WhyButton(
                    label = "Save",
                    onClick = onSubmitDraft,
                    enabled = uiState.draftTitle.isNotBlank(),
                    variant = WhyButtonVariant.Primary,
                )
            },
        )
    }
}

@Composable
private fun WhyEntryRow(
    entry: WhyEntry,
    onToggleArchived: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing
    val formatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timestamp = remember(entry.createdAtMillis) {
        formatter.format(Date(entry.createdAtMillis))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleArchived)
                .padding(vertical = spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                BasicText(
                    text = entry.title,
                    style = WhyTheme.typography.heading.copy(
                        color = if (entry.isArchived) colors.textTertiary else colors.textPrimary,
                        textDecoration = if (entry.isArchived) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                )
                BasicText(
                    text = "${if (entry.isArchived) "ARCHIVED" else "ACTIVE"} · $timestamp",
                    style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
                )
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            WhyButton(
                label = "Remove",
                onClick = onDelete,
                variant = WhyButtonVariant.Ghost,
            )
        }
        WhyDivider()
    }
}

@Composable
private fun DesignSystemPreviewSection(
    onOpenDialog: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        WhyDivider()
        Spacer(modifier = Modifier.height(spacing.xs))
        WhySectionHeader(text = "Design System Preview")

        // Palette tokens strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            ColorTokenChip(label = "BG", color = colors.background, modifier = Modifier.weight(1f))
            ColorTokenChip(label = "SURF", color = colors.surface, modifier = Modifier.weight(1f))
            ColorTokenChip(label = "ELEV", color = colors.surfaceElevated, modifier = Modifier.weight(1f))
            ColorTokenChip(label = "ACC", color = colors.accent, modifier = Modifier.weight(1f))
        }

        // Button variants
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            WhyButton(
                label = "Dialog",
                onClick = onOpenDialog,
                variant = WhyButtonVariant.Primary,
                modifier = Modifier.weight(1f),
            )
            WhyButton(
                label = "Secondary",
                onClick = {},
                variant = WhyButtonVariant.Secondary,
                modifier = Modifier.weight(1f),
            )
            WhyButton(
                label = "Ghost",
                onClick = {},
                variant = WhyButtonVariant.Ghost,
                modifier = Modifier.weight(1f),
            )
        }

        // Typography specimen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = spacing.hairline,
                    color = colors.border,
                    shape = WhyTheme.shapes.subtle,
                )
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            BasicText(
                text = "TYPOGRAPHY TOKENS",
                style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
            )
            BasicText(
                text = "Title · Medium 20sp",
                style = WhyTheme.typography.title.copy(color = colors.textPrimary),
            )
            BasicText(
                text = "Body · Regular 14sp — matte black and off-white, zero gradients.",
                style = WhyTheme.typography.body.copy(color = colors.textSecondary),
            )
            BasicText(
                text = "MONO 12SP · COM.WHY.APP · SDK 36",
                style = WhyTheme.typography.monoValue.copy(color = colors.textTertiary),
            )
        }
    }
}

@Composable
private fun ColorTokenChip(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(WhyTheme.shapes.subtle)
                .background(color)
                .border(
                    width = spacing.hairline,
                    color = colors.borderStrong,
                    shape = WhyTheme.shapes.subtle,
                ),
        )
        BasicText(
            text = label,
            style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
        )
    }
}
