package com.why.app.ui.main

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.why.app.R
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.MonitoringStatus
import com.why.app.ui.components.WhyButton
import com.why.app.ui.components.WhyButtonVariant
import com.why.app.ui.components.WhyDivider
import com.why.app.ui.components.WhySectionHeader
import com.why.app.ui.components.WhyTextField
import com.why.app.ui.components.WhyThemeToggleButton
import com.why.app.ui.components.WhyTopBar
import com.why.app.ui.theme.WhyTheme

@Composable
fun MainScreen(
    uiState: MainUiState,
    onSelectTab: (MainTab) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleAppMonitored: (InstalledAppRow) -> Unit,
    onRefreshApps: () -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateInactivityReset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WhyTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        WhyTopBar(
            title = "Why",
            metaLabel = when (uiState.selectedTab) {
                MainTab.HOME -> "monitoring · ${uiState.monitoringStatus.name.lowercase().replace('_', ' ')}"
                MainTab.APPS -> "${uiState.monitoredApps.size} selected"
                MainTab.SETTINGS -> "reset · ${uiState.settings.inactivityResetMinutes}m"
            },
            leading = {
                Image(
                    painter = painterResource(id = R.drawable.why_logo_mark),
                    contentDescription = "Why logo",
                    modifier = Modifier.size(width = 34.dp, height = 22.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(colors.textPrimary),
                )
            },
            trailing = {
                WhyThemeToggleButton(
                    isDarkTheme = uiState.settings.isDarkTheme,
                    onClick = onToggleTheme,
                )
            },
        )

        Box(modifier = Modifier.weight(1f)) {
            when (uiState.selectedTab) {
                MainTab.HOME -> HomeDashboardContent(
                    uiState = uiState,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onManageApps = { onSelectTab(MainTab.APPS) },
                )
                MainTab.APPS -> AppsPickerContent(
                    uiState = uiState,
                    onSearchQueryChange = onSearchQueryChange,
                    onToggleApp = onToggleAppMonitored,
                    onRefresh = onRefreshApps,
                )
                MainTab.SETTINGS -> SettingsContent(
                    uiState = uiState,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onToggleTheme = onToggleTheme,
                    onUpdateInactivityReset = onUpdateInactivityReset,
                )
            }
        }

        WhyDivider()
        WhyBottomNavBar(
            selectedTab = uiState.selectedTab,
            onSelectTab = onSelectTab,
        )
    }
}

@Composable
private fun HomeDashboardContent(
    uiState: MainUiState,
    onOpenAccessibilitySettings: () -> Unit,
    onManageApps: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "status_banner") {
            val statusTitle = when (uiState.monitoringStatus) {
                MonitoringStatus.ACTIVE -> "Monitoring active"
                MonitoringStatus.PERMISSION_REQUIRED -> "Accessibility permission required"
                MonitoringStatus.DISCONNECTED -> "Monitoring service disconnected"
            }
            val statusDetail = when (uiState.monitoringStatus) {
                MonitoringStatus.ACTIVE ->
                    "Why detects selected app launches without reading screen text, keystrokes, or messages."
                MonitoringStatus.PERMISSION_REQUIRED ->
                    "Enable Why in Android Accessibility Settings so it can detect when monitored apps open."
                MonitoringStatus.DISCONNECTED ->
                    "Android has not connected the Accessibility Service yet. Toggle it off/on in settings if needed."
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(spacing.hairline, colors.borderStrong, WhyTheme.shapes.subtle)
                    .background(colors.surface)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                WhySectionHeader(text = "Service status")
                BasicText(
                    text = statusTitle,
                    style = WhyTheme.typography.title.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = statusDetail,
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
                if (uiState.monitoringStatus != MonitoringStatus.ACTIVE) {
                    WhyButton(
                        label = "Open Accessibility Settings",
                        onClick = onOpenAccessibilitySettings,
                        variant = WhyButtonVariant.Primary,
                    )
                }
            }
        }

        if (uiState.unresolvedChallenges.isNotEmpty()) {
            item(key = "pending_challenges") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(spacing.hairline, colors.destructive, WhyTheme.shapes.subtle)
                        .padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    WhySectionHeader(text = "Pending challenges")
                    BasicText(
                        text = "${uiState.unresolvedChallenges.size} unresolved",
                        style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "Exiting an app does not clear its challenge. Returning will show it again.",
                        style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                    )
                }
            }
        }

        item(key = "active_session") {
            val session = uiState.activeSession
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                WhySectionHeader(text = "Current session")
                if (session == null) {
                    BasicText(
                        text = "No active session.",
                        style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                    )
                } else {
                    val minutesLeft = (session.remainingMillis / 60_000L).coerceAtLeast(0L)
                    val secondsLeft = ((session.remainingMillis % 60_000L) / 1_000L).coerceAtLeast(0L)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
                            .padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                    ) {
                        BasicText(
                            text = session.packageName,
                            style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "${session.status.name} · ${minutesLeft}m ${secondsLeft}s remaining",
                            style = WhyTheme.typography.monoValue.copy(color = colors.textSecondary),
                        )
                    }
                }
                WhyDivider()
            }
        }

        item(key = "monitored_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WhySectionHeader(text = "Monitored apps (${uiState.monitoredApps.size})")
                WhyButton(
                    label = "Manage",
                    onClick = onManageApps,
                    variant = WhyButtonVariant.Ghost,
                )
            }
        }

        if (uiState.monitoredApps.isEmpty()) {
            item(key = "no_monitored_apps") {
                BasicText(
                    text = "No apps selected yet. Go to Apps to choose which apps Why should monitor.",
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
            }
        } else {
            items(uiState.monitoredApps, key = { it.packageName }) { app ->
                val level = uiState.escalationLevels[app.packageName] ?: 1
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                        ) {
                            BasicText(
                                text = app.displayName,
                                style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                            )
                            BasicText(
                                text = app.packageName,
                                style = WhyTheme.typography.monoValue.copy(color = colors.textTertiary),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .border(spacing.hairline, colors.borderStrong, WhyTheme.shapes.subtle)
                                .padding(horizontal = spacing.xs, vertical = spacing.xxs),
                        ) {
                            BasicText(
                                text = "LVL $level",
                                style = WhyTheme.typography.monoLabel.copy(color = colors.textPrimary),
                            )
                        }
                    }
                    WhyDivider()
                }
            }
        }
    }
}

@Composable
private fun AppsPickerContent(
    uiState: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onToggleApp: (InstalledAppRow) -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WhyTextField(
                value = uiState.appSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Search installed apps…",
                modifier = Modifier.weight(1f),
            )
            WhyButton(
                label = "Reload",
                onClick = onRefresh,
                variant = WhyButtonVariant.Secondary,
            )
        }
        WhyDivider()

        if (uiState.isLoadingApps && uiState.installedApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "Loading apps…",
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
            ) {
                items(uiState.installedApps, key = { it.packageName }) { app ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleApp(app) }
                                .padding(vertical = spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                            ) {
                                BasicText(
                                    text = app.displayName,
                                    style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "${app.packageName} · LVL ${app.escalationLevel}",
                                    style = WhyTheme.typography.monoValue.copy(color = colors.textTertiary),
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.sm))
                            Box(
                                modifier = Modifier
                                    .clip(WhyTheme.shapes.subtle)
                                    .background(if (app.isMonitored) colors.accent else colors.surface)
                                    .border(
                                        spacing.hairline,
                                        if (app.isMonitored) colors.accent else colors.border,
                                        WhyTheme.shapes.subtle,
                                    )
                                    .padding(horizontal = spacing.sm, vertical = 6.dp),
                            ) {
                                BasicText(
                                    text = if (app.isMonitored) "ON" else "OFF",
                                    style = WhyTheme.typography.monoLabel.copy(
                                        color = if (app.isMonitored) colors.onAccent else colors.textSecondary,
                                    ),
                                )
                            }
                        }
                        WhyDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    uiState: MainUiState,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateInactivityReset: (Int) -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing
    val resetMinutes = uiState.settings.inactivityResetMinutes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "inactivity_reset") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                WhySectionHeader(text = "Global inactivity reset")
                BasicText(
                    text = "$resetMinutes minutes",
                    style = WhyTheme.typography.display.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = "If a monitored app goes unused for this long, its challenge difficulty resets to Level 1. Bounds: ${AppSettings.MIN_INACTIVITY_RESET_MINUTES}–${AppSettings.MAX_INACTIVITY_RESET_MINUTES} min.",
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    WhyButton(
                        label = "−5m",
                        onClick = { onUpdateInactivityReset(resetMinutes - 5) },
                        enabled = resetMinutes > AppSettings.MIN_INACTIVITY_RESET_MINUTES,
                        variant = WhyButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    WhyButton(
                        label = "+5m",
                        onClick = { onUpdateInactivityReset(resetMinutes + 5) },
                        enabled = resetMinutes < AppSettings.MAX_INACTIVITY_RESET_MINUTES,
                        variant = WhyButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    listOf(15, 30, 60, 120).forEach { preset ->
                        WhyButton(
                            label = "${preset}m",
                            onClick = { onUpdateInactivityReset(preset) },
                            variant = if (resetMinutes == preset) WhyButtonVariant.Primary else WhyButtonVariant.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                WhyDivider()
            }
        }

        item(key = "appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                WhySectionHeader(text = "Appearance")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = if (uiState.settings.isDarkTheme) "Matte Dark theme" else "Off-White Light theme",
                        style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                    )
                    WhyButton(
                        label = "Switch",
                        onClick = onToggleTheme,
                        variant = WhyButtonVariant.Secondary,
                    )
                }
                WhyDivider()
            }
        }

        item(key = "permissions_privacy") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                WhySectionHeader(text = "Permissions & privacy")
                BasicText(
                    text = "Why uses Android's Accessibility Service strictly to detect package-change events for apps you select. It has no internet permission and never reads window text, keystrokes, passwords, messages, or screenshots.",
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
                BasicText(
                    text = "Note: Android does not guarantee Why can appear before the target app renders its first frame.",
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textTertiary),
                )
                WhyButton(
                    label = "Accessibility Settings",
                    onClick = onOpenAccessibilitySettings,
                    variant = WhyButtonVariant.Secondary,
                )
            }
        }
    }
}

@Composable
private fun WhyBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(WhyTheme.shapes.control)
                    .background(if (selected) colors.surfaceElevated else colors.background)
                    .border(
                        width = spacing.hairline,
                        color = if (selected) colors.borderStrong else colors.background,
                        shape = WhyTheme.shapes.control,
                    )
                    .clickable { onSelectTab(tab) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = tab.label.uppercase(),
                    style = WhyTheme.typography.monoLabel.copy(
                        color = if (selected) colors.textPrimary else colors.textTertiary,
                    ),
                )
            }
        }
    }
}
