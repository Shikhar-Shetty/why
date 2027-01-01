package com.why.app.ui.main

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.why.app.R
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.MonitoringStatus
import com.why.app.domain.model.ReasonLogType
import com.why.app.domain.model.TimeWindow
import com.why.app.ui.components.WhyAppIcon
import com.why.app.ui.components.WhyAppsNavIcon
import com.why.app.ui.components.WhyButton
import com.why.app.ui.components.WhyButtonVariant
import com.why.app.ui.components.WhyDialog
import com.why.app.ui.components.WhyDivider
import com.why.app.ui.components.WhyHomeNavIcon
import com.why.app.ui.components.WhyReviewNavIcon
import com.why.app.ui.components.WhySectionHeader
import com.why.app.ui.components.WhySettingsNavIcon
import com.why.app.ui.components.WhyTextField
import com.why.app.ui.components.WhyThemeToggleButton
import com.why.app.ui.components.WhyTopBar
import com.why.app.ui.components.WhyWindowsNavIcon
import com.why.app.ui.theme.WhyTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onDeleteReasonLog: (Long) -> Unit,
    onClearReasonLogs: () -> Unit,
    onOpenAddWindowDialog: () -> Unit,
    onDismissAddWindowDialog: () -> Unit,
    onWindowLabelChange: (String) -> Unit,
    onWindowStartChange: (String) -> Unit,
    onWindowEndChange: (String) -> Unit,
    onWindowMaxOpensChange: (String) -> Unit,
    onWindowMaxDurationChange: (String) -> Unit,
    onSaveTimeWindow: () -> Unit,
    onToggleTimeWindow: (Long, Boolean) -> Unit,
    onDeleteTimeWindow: (Long) -> Unit,
    formatWindowRange: (TimeWindow) -> String,
    loadAppIcon: (String) -> Drawable?,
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
                MainTab.WINDOWS -> "${uiState.timeWindows.count { it.isEnabled }} active"
                MainTab.REVIEW -> "${uiState.totalOpensToday} opens today"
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
                    loadAppIcon = loadAppIcon,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onManageApps = { onSelectTab(MainTab.APPS) },
                )
                MainTab.APPS -> AppsPickerContent(
                    uiState = uiState,
                    loadAppIcon = loadAppIcon,
                    onSearchQueryChange = onSearchQueryChange,
                    onToggleApp = onToggleAppMonitored,
                    onRefresh = onRefreshApps,
                )
                MainTab.WINDOWS -> WindowsContent(
                    uiState = uiState,
                    formatWindowRange = formatWindowRange,
                    onOpenAddDialog = onOpenAddWindowDialog,
                    onToggleWindow = onToggleTimeWindow,
                    onDeleteWindow = onDeleteTimeWindow,
                )
                MainTab.REVIEW -> ReviewLogsContent(
                    uiState = uiState,
                    loadAppIcon = loadAppIcon,
                    onDeleteLog = onDeleteReasonLog,
                    onClearLogs = onClearReasonLogs,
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

    if (uiState.timeWindowDraft.isDialogOpen) {
        AddTimeWindowDialog(
            draft = uiState.timeWindowDraft,
            onLabelChange = onWindowLabelChange,
            onStartChange = onWindowStartChange,
            onEndChange = onWindowEndChange,
            onMaxOpensChange = onWindowMaxOpensChange,
            onMaxDurationChange = onWindowMaxDurationChange,
            onDismiss = onDismissAddWindowDialog,
            onSave = onSaveTimeWindow,
        )
    }
}

@Composable
private fun HomeDashboardContent(
    uiState: MainUiState,
    loadAppIcon: (String) -> Drawable?,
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
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WhyAppIcon(
                            packageName = app.packageName,
                            displayName = app.displayName,
                            loadIcon = loadAppIcon,
                            size = 36.dp,
                        )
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
    loadAppIcon: (String) -> Drawable?,
    onSearchQueryChange: (String) -> Unit,
    onToggleApp: (InstalledAppRow) -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(modifier = Modifier.fillMaxSize()) {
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
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WhyAppIcon(
                                packageName = app.packageName,
                                displayName = app.displayName,
                                loadIcon = loadAppIcon,
                                size = 38.dp,
                            )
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
private fun ReviewLogsContent(
    uiState: MainUiState,
    loadAppIcon: (String) -> Drawable?,
    onDeleteLog: (Long) -> Unit,
    onClearLogs: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing
    val formatter = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    val totalLogs = uiState.reasonLogs.size
    val totalMinutes = uiState.reasonLogs.sumOf { it.durationMinutes }
    val maxCount = uiState.topAppStats.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val maxDailyOpens = uiState.dailyAppOpens.maxOfOrNull { it.openCount }?.coerceAtLeast(1) ?: 1

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "summary_metrics") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                MetricBox(
                    label = "OPENS TODAY",
                    value = uiState.totalOpensToday.toString(),
                    modifier = Modifier.weight(1f),
                )
                MetricBox(
                    label = "CHECK-INS",
                    value = totalLogs.toString(),
                    modifier = Modifier.weight(1f),
                )
                MetricBox(
                    label = "INTENDED MIN",
                    value = "${totalMinutes}m",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item(key = "daily_opens") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal)
                    .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
                    .background(colors.surface)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                WhySectionHeader(text = "App opens today")
                if (uiState.dailyAppOpens.isEmpty()) {
                    BasicText(
                        text = "No monitored app opens recorded today yet.",
                        style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                    )
                } else {
                    uiState.dailyAppOpens.forEach { stat ->
                        val fraction = (stat.openCount.toFloat() / maxDailyOpens.toFloat()).coerceIn(0.06f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WhyAppIcon(
                                packageName = stat.packageName,
                                displayName = stat.appDisplayName,
                                loadIcon = loadAppIcon,
                                size = 28.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    BasicText(
                                        text = stat.appDisplayName,
                                        style = WhyTheme.typography.bodyMuted.copy(color = colors.textPrimary),
                                    )
                                    BasicText(
                                        text = "${stat.openCount}",
                                        style = WhyTheme.typography.monoValue.copy(color = colors.textPrimary),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .background(colors.divider),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .background(colors.accent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.topAppStats.isNotEmpty()) {
            item(key = "bar_chart") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
                        .background(colors.surface)
                        .padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    WhySectionHeader(text = "Top apps by check-ins")
                    uiState.topAppStats.forEach { stat ->
                        val fraction = (stat.count.toFloat() / maxCount.toFloat()).coerceIn(0.06f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(
                                    text = stat.appDisplayName,
                                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "${stat.count} · ${stat.totalMinutes}m",
                                    style = WhyTheme.typography.monoValue.copy(color = colors.textSecondary),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .background(colors.divider),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .fillMaxHeight()
                                        .background(colors.accent),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "logs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WhySectionHeader(text = "Reason history")
                if (uiState.reasonLogs.isNotEmpty()) {
                    WhyButton(
                        label = "Clear All",
                        onClick = onClearLogs,
                        variant = WhyButtonVariant.Ghost,
                    )
                }
            }
        }

        if (uiState.reasonLogs.isEmpty()) {
            item(key = "empty_logs") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
                        .padding(spacing.lg),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                        BasicText(
                            text = "No reasons logged yet.",
                            style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "Every reason you submit when opening or continuing a monitored app is saved locally here.",
                            style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                        )
                    }
                }
            }
        } else {
            items(uiState.reasonLogs, key = { it.id }) { entry ->
                val dateLabel = remember(entry.createdAtWallMillis) {
                    formatter.format(Date(entry.createdAtWallMillis))
                }
                val kindLabel = if (entry.type == ReasonLogType.CONTINUATION) "CONTINUED" else "INITIAL"

                SwipeRightToDeleteRow(
                    onDelete = { onDeleteLog(entry.id) },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.background),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.Top,
                        ) {
                            WhyAppIcon(
                                packageName = entry.packageName,
                                displayName = entry.appDisplayName,
                                loadIcon = loadAppIcon,
                                size = 32.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = entry.appDisplayName,
                                        style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                                    )
                                    BasicText(
                                        text = "${entry.durationMinutes}m",
                                        style = WhyTheme.typography.monoValue.copy(color = colors.textPrimary),
                                    )
                                }
                                BasicText(
                                    text = entry.reason,
                                    style = WhyTheme.typography.body.copy(color = colors.textSecondary),
                                )
                                BasicText(
                                    text = "$kindLabel · $dateLabel",
                                    style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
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
private fun WindowsContent(
    uiState: MainUiState,
    formatWindowRange: (TimeWindow) -> String,
    onOpenAddDialog: () -> Unit,
    onToggleWindow: (Long, Boolean) -> Unit,
    onDeleteWindow: (Long) -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "windows_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WhySectionHeader(text = "Time windows (${uiState.timeWindows.size})")
                    WhyButton(
                        label = "+ Add",
                        onClick = onOpenAddDialog,
                        variant = WhyButtonVariant.Primary,
                    )
                }
                BasicText(
                    text = "Limit how many times each monitored app can be opened and for how long during scheduled hours (24-hour format, supports overnight like 22:00 – 06:00).",
                    style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                )
            }
        }

        if (uiState.timeWindows.isEmpty()) {
            item(key = "empty_windows") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
                        .padding(spacing.lg),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                        BasicText(
                            text = "No time windows yet.",
                            style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "Tap + Add to create a focus or sleep block.",
                            style = WhyTheme.typography.bodyMuted.copy(color = colors.textSecondary),
                        )
                    }
                }
            }
        } else {
            items(uiState.timeWindows, key = { it.id }) { window ->
                SwipeRightToDeleteRow(
                    onDelete = { onDeleteWindow(window.id) },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.background),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BasicText(
                                    text = window.label,
                                    style = WhyTheme.typography.heading.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = formatWindowRange(window),
                                    style = WhyTheme.typography.monoValue.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "MAX ${window.maxOpens} OPEN${if (window.maxOpens == 1) "" else "S"}/APP · MAX ${window.maxDurationMinutes}M",
                                    style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(WhyTheme.shapes.subtle)
                                    .background(if (window.isEnabled) colors.accent else colors.surface)
                                    .border(
                                        spacing.hairline,
                                        if (window.isEnabled) colors.accent else colors.border,
                                        WhyTheme.shapes.subtle,
                                    )
                                    .clickable { onToggleWindow(window.id, window.isEnabled) }
                                    .padding(horizontal = spacing.sm, vertical = 6.dp),
                            ) {
                                BasicText(
                                    text = if (window.isEnabled) "ON" else "OFF",
                                    style = WhyTheme.typography.monoLabel.copy(
                                        color = if (window.isEnabled) colors.onAccent else colors.textSecondary,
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
private fun AddTimeWindowDialog(
    draft: TimeWindowDraft,
    onLabelChange: (String) -> Unit,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
    onMaxOpensChange: (String) -> Unit,
    onMaxDurationChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    WhyDialog(
        title = "New Time Window",
        subtitle = "Limits apply per monitored app while this window is active.",
        onDismissRequest = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                WhyTextField(
                    value = draft.label,
                    onValueChange = onLabelChange,
                    label = "Label",
                    placeholder = "Deep work, Sleep…",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    WhyTextField(
                        value = draft.startText,
                        onValueChange = onStartChange,
                        label = "Start (HH:mm)",
                        placeholder = "12:00",
                        modifier = Modifier.weight(1f),
                    )
                    WhyTextField(
                        value = draft.endText,
                        onValueChange = onEndChange,
                        label = "End (HH:mm)",
                        placeholder = "15:00",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    WhyTextField(
                        value = draft.maxOpensText,
                        onValueChange = onMaxOpensChange,
                        label = "Max opens",
                        placeholder = "1",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    WhyTextField(
                        value = draft.maxDurationText,
                        onValueChange = onMaxDurationChange,
                        label = "Max min",
                        placeholder = "1",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (draft.error != null) {
                    BasicText(
                        text = draft.error,
                        style = WhyTheme.typography.bodyMuted.copy(color = colors.destructive),
                    )
                }
            }
        },
        actions = {
            WhyButton(
                label = "Cancel",
                onClick = onDismiss,
                variant = WhyButtonVariant.Ghost,
            )
            Spacer(modifier = Modifier.width(spacing.xs))
            WhyButton(
                label = "Save",
                onClick = onSave,
                variant = WhyButtonVariant.Primary,
            )
        },
    )
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = WhyTheme.colors
    val spacing = WhyTheme.spacing

    Column(
        modifier = modifier
            .border(spacing.hairline, colors.border, WhyTheme.shapes.subtle)
            .background(colors.surface)
            .padding(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
    ) {
        BasicText(
            text = value,
            style = WhyTheme.typography.title.copy(color = colors.textPrimary),
        )
        BasicText(
            text = label,
            style = WhyTheme.typography.monoLabel.copy(color = colors.textTertiary),
        )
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
                WhySectionHeader(text = "Global reset")
                BasicText(
                    text = "$resetMinutes minutes",
                    style = WhyTheme.typography.display.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = "After this time from the start of a cycle, active/extra session time and escalation reset to Level 1 and Why asks again. Bounds: ${AppSettings.MIN_INACTIVITY_RESET_MINUTES}–${AppSettings.MAX_INACTIVITY_RESET_MINUTES} min.",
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
                    text = "Why works 100% offline with zero internet permission. It uses Android's Accessibility Service strictly to detect package-change events for apps you select and never reads screen text, keystrokes, passwords, messages, or screenshots.",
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
private fun SwipeRightToDeleteRow(
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = WhyTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val thresholdPx = with(density) { 96.dp.toPx() }
    val maxDragPx = with(density) { 180.dp.toPx() }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (offsetX.value > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.destructive)
                    .padding(horizontal = WhyTheme.spacing.screenHorizontal),
                contentAlignment = Alignment.CenterStart,
            ) {
                WhyTrashIcon(tint = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(0f, maxDragPx)
                            offsetX.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        scope.launch {
                            if (offsetX.value >= thresholdPx) {
                                offsetX.animateTo(
                                    targetValue = maxDragPx * 2f,
                                    animationSpec = tween(durationMillis = 150),
                                )
                                onDelete()
                            } else {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 160),
                                )
                            }
                        }
                    },
                ),
        ) {
            content()
        }
    }
}

@Composable
private fun WhyTrashIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .size(20.dp)
            .semantics { contentDescription = "Delete log" },
    ) {
        val strokeWidth = 1.8.dp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height

        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.28f),
            end = Offset(w * 0.84f, h * 0.28f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.36f, h * 0.16f),
            end = Offset(w * 0.64f, h * 0.16f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.28f),
            size = Size(w * 0.52f, h * 0.56f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.44f),
            end = Offset(w * 0.42f, h * 0.70f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.58f, h * 0.44f),
            end = Offset(w * 0.58f, h * 0.70f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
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
            .padding(horizontal = spacing.lg, vertical = spacing.xs),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val interactionSource = remember { MutableInteractionSource() }
            val iconTint by animateColorAsState(
                targetValue = if (selected) colors.textPrimary else colors.textTertiary,
                animationSpec = tween(durationMillis = 150),
                label = "NavIcon",
            )

            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(42.dp)
                    .semantics { contentDescription = tab.contentDescription }
                    .clickable(
                        role = Role.Tab,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelectTab(tab) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when (tab) {
                    MainTab.HOME -> WhyHomeNavIcon(tint = iconTint)
                    MainTab.APPS -> WhyAppsNavIcon(tint = iconTint)
                    MainTab.WINDOWS -> WhyWindowsNavIcon(tint = iconTint)
                    MainTab.REVIEW -> WhyReviewNavIcon(tint = iconTint)
                    MainTab.SETTINGS -> WhySettingsNavIcon(tint = iconTint)
                }
            }
        }
    }
}
