package com.why.app.ui.intervention

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.why.app.domain.model.SessionState
import com.why.app.ui.components.WhyButton
import com.why.app.ui.components.WhyButtonVariant
import com.why.app.ui.components.WhyDivider
import com.why.app.ui.components.WhySectionHeader
import com.why.app.ui.components.WhyTextField
import com.why.app.ui.theme.WhyTheme
import kotlinx.coroutines.delay

@Composable
fun InterventionScreen(
    uiState: InterventionUiState,
    onReasonChange: (String) -> Unit,
    onPresetDurationSelected: (Int) -> Unit,
    onCustomDurationChange: (String) -> Unit,
    onChallengeSubmissionChange: (String) -> Unit,
    onHideMemorySequence: () -> Unit,
    onReplayMemorySequence: () -> Unit,
    onStartSession: () -> Unit,
    onSubmitChallenge: () -> Unit,
    onRetryLoadChallenge: () -> Unit,
    onExitHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal header (single exit control stays at the bottom to avoid redundancy)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                BasicText(
                    text = uiState.appLabel.ifBlank { uiState.packageName },
                    style = WhyTheme.typography.title.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = when (uiState.mode) {
                        InterventionMode.INTENTION -> "INTENTION CHECK"
                        InterventionMode.CHALLENGE -> "TIME EXPIRED · LVL ${uiState.challenge?.level ?: "-"}"
                        InterventionMode.BLOCKED -> "WINDOW LIMIT REACHED"
                    },
                    style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
                )
            }
        }
        WhyDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            when (uiState.mode) {
                InterventionMode.INTENTION -> IntentionPromptContent(
                    uiState = uiState,
                    onReasonChange = onReasonChange,
                    onPresetDurationSelected = onPresetDurationSelected,
                    onCustomDurationChange = onCustomDurationChange,
                    onStartSession = onStartSession,
                    onDontKnow = onExitHome,
                )
                InterventionMode.CHALLENGE -> ChallengePromptContent(
                    uiState = uiState,
                    onReasonChange = onReasonChange,
                    onPresetDurationSelected = onPresetDurationSelected,
                    onCustomDurationChange = onCustomDurationChange,
                    onChallengeSubmissionChange = onChallengeSubmissionChange,
                    onHideMemorySequence = onHideMemorySequence,
                    onReplayMemorySequence = onReplayMemorySequence,
                    onSubmitChallenge = onSubmitChallenge,
                    onRetryLoadChallenge = onRetryLoadChallenge,
                    onExitHome = onExitHome,
                )
                InterventionMode.BLOCKED -> WindowBlockedContent(
                    uiState = uiState,
                    onExitHome = onExitHome,
                )
            }
        }
    }
}

@Composable
private fun IntentionPromptContent(
    uiState: InterventionUiState,
    onReasonChange: (String) -> Unit,
    onPresetDurationSelected: (Int) -> Unit,
    onCustomDurationChange: (String) -> Unit,
    onStartSession: () -> Unit,
    onDontKnow: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(
            text = "Why are you opening this app?",
            style = WhyTheme.typography.display.copy(color = colors.textPrimary),
        )
        BasicText(
            text = "State a clear reason and choose how long you intend to stay.",
            style = WhyTheme.typography.body.copy(color = colors.textSecondary),
        )
    }

    if (uiState.activeWindowRange != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(spacing.hairline, colors.borderStrong, WhyTheme.shapes.subtle)
                .background(colors.surface)
                .padding(horizontal = spacing.sm, vertical = spacing.xs),
        ) {
            BasicText(
                text = "WINDOW ${uiState.activeWindowRange} · MAX ${uiState.maxAllowedDurationMinutes}M",
                style = WhyTheme.typography.monoLabel.copy(color = colors.textPrimary),
            )
        }
    }

    WhyTextField(
        value = uiState.reason,
        onValueChange = onReasonChange,
        label = "Reason",
        placeholder = "Be specific…",
        singleLine = false,
    )

    DurationSelector(
        selectedMinutes = uiState.durationMinutes,
        maxAllowedMinutes = uiState.maxAllowedDurationMinutes,
        customDurationText = uiState.customDurationText,
        onPresetSelected = onPresetDurationSelected,
        onCustomChange = onCustomDurationChange,
    )

    Spacer(modifier = Modifier.height(spacing.xs))

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        WhyButton(
            label = "Start ${uiState.durationMinutes} min session",
            onClick = onStartSession,
            enabled = uiState.reason.isNotBlank() && !uiState.isBusy,
            variant = WhyButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
        // Single quick-select option per confirmed product decision
        WhyButton(
            label = "I don't know",
            onClick = onDontKnow,
            variant = WhyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ChallengePromptContent(
    uiState: InterventionUiState,
    onReasonChange: (String) -> Unit,
    onPresetDurationSelected: (Int) -> Unit,
    onCustomDurationChange: (String) -> Unit,
    onChallengeSubmissionChange: (String) -> Unit,
    onHideMemorySequence: () -> Unit,
    onReplayMemorySequence: () -> Unit,
    onSubmitChallenge: () -> Unit,
    onRetryLoadChallenge: () -> Unit,
    onExitHome: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    if (uiState.challengeError != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(spacing.hairline, colors.destructive, WhyTheme.shapes.subtle)
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            WhySectionHeader(text = "Challenge unavailable")
            BasicText(
                text = uiState.challengeError,
                style = WhyTheme.typography.body.copy(color = colors.textPrimary),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                WhyButton(
                    label = "Retry",
                    onClick = onRetryLoadChallenge,
                    variant = WhyButtonVariant.Primary,
                    modifier = Modifier.weight(1f),
                )
                WhyButton(
                    label = "Exit app",
                    onClick = onExitHome,
                    variant = WhyButtonVariant.Secondary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        return
    }

    val challenge = uiState.challenge ?: run {
        BasicText(
            text = "Preparing challenge…",
            style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
        )
        return
    }

    val isMemoryMode = challenge.metadata["mode"] == "memory"
    if (isMemoryMode) {
        val flashMillis = challenge.metadata["flash_millis"]?.toLongOrNull() ?: 4_000L
        LaunchedEffect(challenge.id, uiState.memoryReplayToken) {
            delay(flashMillis)
            onHideMemorySequence()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(
            text = "Time's up. Still need it?",
            style = WhyTheme.typography.display.copy(color = colors.textPrimary),
        )
        BasicText(
            text = "Complete this Level ${challenge.level} challenge to continue, or exit back to Home.",
            style = WhyTheme.typography.body.copy(color = colors.textSecondary),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(spacing.hairline, colors.borderStrong, WhyTheme.shapes.subtle)
            .background(colors.surface)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WhySectionHeader(text = "Level ${challenge.level} challenge")
            if (isMemoryMode && !uiState.isMemorySequenceVisible) {
                WhyButton(
                    label = "Replay",
                    onClick = onReplayMemorySequence,
                    variant = WhyButtonVariant.Ghost,
                )
            }
        }

        val isTypingMode = challenge.metadata["mode"] == "typing"
        val displayPrompt = when {
            isMemoryMode && !uiState.isMemorySequenceVisible -> "• • •   • • •"
            isTypingMode -> challenge.prompt.replace(' ', '\u00B7')
            else -> challenge.prompt
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceElevated)
                .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
                .padding(spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = displayPrompt,
                style = WhyTheme.typography.title.copy(color = colors.textPrimary),
            )
        }

        if (challenge.hint != null) {
            BasicText(
                text = challenge.hint,
                style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
            )
        }

        WhyTextField(
            value = uiState.challengeSubmission,
            onValueChange = onChallengeSubmissionChange,
            label = "Answer",
            placeholder = if (challenge.metadata["mode"] == "math") "Enter number…" else "Enter your answer…",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = if (challenge.metadata["mode"] == "math") KeyboardType.Number else KeyboardType.Text,
            ),
        )

        if (uiState.challengeFeedback != null) {
            BasicText(
                text = uiState.challengeFeedback,
                style = WhyTheme.typography.bodyMuted.copy(color = colors.destructive),
            )
        }
    }

    WhyTextField(
        value = uiState.reason,
        onValueChange = onReasonChange,
        label = "Why continue?",
        placeholder = "Optional reflection…",
    )

    DurationSelector(
        selectedMinutes = uiState.durationMinutes,
        maxAllowedMinutes = uiState.maxAllowedDurationMinutes,
        customDurationText = uiState.customDurationText,
        onPresetSelected = onPresetDurationSelected,
        onCustomChange = onCustomDurationChange,
    )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        WhyButton(
            label = "Verify & continue (${uiState.durationMinutes}m)",
            onClick = onSubmitChallenge,
            enabled = uiState.challengeSubmission.isNotBlank() && !uiState.isBusy,
            variant = WhyButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
        WhyButton(
            label = "Exit app",
            onClick = onExitHome,
            variant = WhyButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WindowBlockedContent(
    uiState: InterventionUiState,
    onExitHome: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(
            text = "Blocked during this window.",
            style = WhyTheme.typography.display.copy(color = colors.textPrimary),
        )
        BasicText(
            text = "You've reached the open limit for this app until the current time window ends.",
            style = WhyTheme.typography.body.copy(color = colors.textSecondary),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(spacing.hairline, colors.destructive, WhyTheme.shapes.subtle)
            .background(colors.surface)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        WhySectionHeader(text = uiState.activeWindowLabel ?: "Active window")
        if (uiState.activeWindowRange != null) {
            BasicText(
                text = uiState.activeWindowRange,
                style = WhyTheme.typography.title.copy(color = colors.textPrimary),
            )
        }
        BasicText(
            text = "Opens used: ${uiState.activeWindowUsedOpens} / ${uiState.activeWindowMaxOpens}",
            style = WhyTheme.typography.monoValue.copy(color = colors.textSecondary),
        )
    }

    WhyButton(
        label = "Exit app",
        onClick = onExitHome,
        variant = WhyButtonVariant.Primary,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DurationSelector(
    selectedMinutes: Int,
    maxAllowedMinutes: Int,
    customDurationText: String,
    onPresetSelected: (Int) -> Unit,
    onCustomChange: (String) -> Unit,
) {
    val spacing = WhyTheme.spacing
    val presets = SessionState.PRESET_DURATION_MINUTES.filter { it <= maxAllowedMinutes }
        .ifEmpty { listOf(maxAllowedMinutes) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        WhySectionHeader(text = "Duration (${SessionState.MIN_DURATION_MINUTES}–$maxAllowedMinutes min)")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            presets.forEach { preset ->
                WhyButton(
                    label = "${preset}m",
                    onClick = { onPresetSelected(preset) },
                    variant = if (selectedMinutes == preset && customDurationText.isEmpty()) {
                        WhyButtonVariant.Primary
                    } else {
                        WhyButtonVariant.Secondary
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        WhyTextField(
            value = customDurationText,
            onValueChange = onCustomChange,
            placeholder = "Custom minutes (1–$maxAllowedMinutes)…",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}
