package com.why.app.ui.main

import android.graphics.drawable.Drawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.why.app.data.android.InstalledAppsProvider
import com.why.app.data.android.LaunchableApp
import com.why.app.data.android.MonitoringStatusProvider
import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.DailyAppOpenStat
import com.why.app.domain.model.EscalationState
import com.why.app.domain.model.MonitoredApp
import com.why.app.domain.model.MonitoringStatus
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.TimeWindow
import com.why.app.domain.policy.EscalationPolicy
import com.why.app.domain.policy.TimeWindowPolicy
import com.why.app.domain.repository.AppOpenRepository
import com.why.app.domain.repository.EscalationRepository
import com.why.app.domain.repository.MonitoredAppRepository
import com.why.app.domain.repository.PendingChallengeRepository
import com.why.app.domain.repository.ReasonLogRepository
import com.why.app.domain.repository.SessionRepository
import com.why.app.domain.repository.SettingsRepository
import com.why.app.domain.repository.TimeWindowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MainTab(val contentDescription: String) {
    HOME("Home"),
    APPS("Apps"),
    WINDOWS("Windows"),
    REVIEW("Review"),
    SETTINGS("Settings"),
}

data class InstalledAppRow(
    val packageName: String,
    val displayName: String,
    val isMonitored: Boolean,
    val escalationLevel: Int,
)

data class AppReasonStat(
    val packageName: String,
    val appDisplayName: String,
    val count: Int,
    val totalMinutes: Int,
)

data class TimeWindowDraft(
    val isDialogOpen: Boolean = false,
    val label: String = "",
    val startText: String = "09:00",
    val endText: String = "17:00",
    val maxOpensText: String = TimeWindow.DEFAULT_MAX_OPENS.toString(),
    val maxDurationText: String = TimeWindow.DEFAULT_MAX_DURATION_MINUTES.toString(),
    val error: String? = null,
)

data class MainUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val settings: AppSettings = AppSettings(),
    val monitoringStatus: MonitoringStatus = MonitoringStatus.PERMISSION_REQUIRED,
    val monitoredApps: List<MonitoredApp> = emptyList(),
    val activeSession: SessionState? = null,
    val unresolvedChallenges: List<PendingChallenge> = emptyList(),
    val escalationLevels: Map<String, Int> = emptyMap(),
    val installedApps: List<InstalledAppRow> = emptyList(),
    val appSearchQuery: String = "",
    val isLoadingApps: Boolean = false,
    val reasonLogs: List<ReasonLogEntry> = emptyList(),
    val topAppStats: List<AppReasonStat> = emptyList(),
    val dailyAppOpens: List<DailyAppOpenStat> = emptyList(),
    val totalOpensToday: Int = 0,
    val timeWindows: List<TimeWindow> = emptyList(),
    val timeWindowDraft: TimeWindowDraft = TimeWindowDraft(),
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val monitoredAppRepository: MonitoredAppRepository,
    private val settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val escalationRepository: EscalationRepository,
    private val pendingChallengeRepository: PendingChallengeRepository,
    private val reasonLogRepository: ReasonLogRepository,
    private val appOpenRepository: AppOpenRepository,
    private val timeWindowRepository: TimeWindowRepository,
    private val escalationPolicy: EscalationPolicy,
    private val timeWindowPolicy: TimeWindowPolicy,
    private val wallClock: WallClock,
    private val installedAppsProvider: InstalledAppsProvider,
    private val monitoringStatusProvider: MonitoringStatusProvider,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(MainTab.HOME)
    private val appSearchQuery = MutableStateFlow("")
    private val launchableApps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    private val isLoadingApps = MutableStateFlow(false)
    private val timeWindowDraft = MutableStateFlow(TimeWindowDraft())
    private val todayDateKey: String
        get() = timeWindowPolicy.dateKeyFor(wallClock.currentTimeMillis())

    private val baseData = combine(
        settingsRepository.observeSettings(),
        monitoringStatusProvider.status,
        monitoredAppRepository.observeAll(),
        sessionRepository.observeActiveSession(),
        pendingChallengeRepository.observeUnresolved(),
    ) { settings, status, monitored, session, challenges ->
        BaseData(settings, status, monitored, session, challenges)
    }

    private val appsAndLogs = combine(
        launchableApps,
        appSearchQuery,
        isLoadingApps,
        reasonLogRepository.observeAll(),
    ) { installed, query, loading, logs ->
        AppsAndLogsData(installed, query, loading, logs)
    }

    private val windowsAndOpens = combine(
        appOpenRepository.observeDailyStats(todayDateKey),
        timeWindowRepository.observeAll(),
        timeWindowDraft,
    ) { dailyOpens, windows, draft ->
        WindowsAndOpensData(dailyOpens, windows, draft)
    }

    val uiState: StateFlow<MainUiState> = combine(
        selectedTab,
        baseData,
        escalationRepository.observeAll(),
        appsAndLogs,
        windowsAndOpens,
    ) { tab, base, escalations, extra, winData ->
        val escalationByPkg = escalations.associateBy { it.packageName }
        val effectiveLevels = (base.monitored.map { it.packageName } + extra.installed.map { it.packageName })
            .distinct()
            .associateWith { pkg ->
                escalationPolicy.effectiveState(
                    current = escalationByPkg[pkg],
                    packageName = pkg,
                    inactivityResetMinutes = base.settings.inactivityResetMinutes,
                ).level
            }

        val enabledSet = base.monitored.filter { it.isEnabled }.map { it.packageName }.toSet()
        val normalizedQuery = extra.query.trim().lowercase()
        val filteredInstalled = extra.installed
            .filter { app ->
                normalizedQuery.isEmpty() ||
                    app.displayName.lowercase().contains(normalizedQuery) ||
                    app.packageName.lowercase().contains(normalizedQuery)
            }
            .map { app ->
                InstalledAppRow(
                    packageName = app.packageName,
                    displayName = app.displayName,
                    isMonitored = app.packageName in enabledSet,
                    escalationLevel = effectiveLevels[app.packageName] ?: EscalationState.MIN_LEVEL,
                )
            }

        val stats = extra.logs
            .groupBy { it.packageName }
            .map { (pkg, entries) ->
                AppReasonStat(
                    packageName = pkg,
                    appDisplayName = entries.first().appDisplayName,
                    count = entries.size,
                    totalMinutes = entries.sumOf { it.durationMinutes },
                )
            }
            .sortedWith(compareByDescending<AppReasonStat> { it.count }.thenByDescending { it.totalMinutes })
            .take(5)

        MainUiState(
            selectedTab = tab,
            settings = base.settings,
            monitoringStatus = base.status,
            monitoredApps = base.monitored.filter { it.isEnabled },
            activeSession = base.session,
            unresolvedChallenges = base.challenges,
            escalationLevels = effectiveLevels,
            installedApps = filteredInstalled,
            appSearchQuery = extra.query,
            isLoadingApps = extra.loading,
            reasonLogs = extra.logs,
            topAppStats = stats,
            dailyAppOpens = winData.dailyOpens,
            totalOpensToday = winData.dailyOpens.sumOf { it.openCount },
            timeWindows = winData.windows,
            timeWindowDraft = winData.draft,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(),
    )

    init {
        refreshInstalledApps()
    }

    fun getAppIcon(packageName: String): Drawable? =
        installedAppsProvider.getAppIcon(packageName)

    fun selectTab(tab: MainTab) {
        selectedTab.value = tab
        if (tab == MainTab.APPS && launchableApps.value.isEmpty()) {
            refreshInstalledApps()
        }
    }

    fun refreshMonitoringStatus() {
        monitoringStatusProvider.refresh()
    }

    fun openAccessibilitySettings() {
        monitoringStatusProvider.openAccessibilitySettings()
    }

    fun onSearchQueryChange(query: String) {
        appSearchQuery.value = query
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isLoadingApps.value = true
            launchableApps.value = installedAppsProvider.loadLaunchableApps()
            isLoadingApps.value = false
        }
    }

    fun toggleAppMonitored(packageName: String, displayName: String, currentlyMonitored: Boolean) {
        viewModelScope.launch {
            if (currentlyMonitored) {
                monitoredAppRepository.setEnabled(packageName, false)
            } else {
                monitoredAppRepository.upsert(
                    MonitoredApp(
                        packageName = packageName,
                        displayName = displayName,
                        isEnabled = true,
                        addedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    fun toggleTheme() {
        val current = uiState.value.settings.isDarkTheme
        viewModelScope.launch {
            settingsRepository.updateDarkTheme(!current)
        }
    }

    fun updateInactivityResetMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(
            AppSettings.MIN_INACTIVITY_RESET_MINUTES,
            AppSettings.MAX_INACTIVITY_RESET_MINUTES,
        )
        viewModelScope.launch {
            settingsRepository.updateInactivityResetMinutes(clamped)
        }
    }

    fun deleteReasonLog(id: Long) {
        viewModelScope.launch {
            reasonLogRepository.deleteById(id)
        }
    }

    fun clearReasonLogs() {
        viewModelScope.launch {
            reasonLogRepository.clearAll()
        }
    }

    fun formatWindowRange(window: TimeWindow): String =
        timeWindowPolicy.formatRange(window)

    fun openAddWindowDialog() {
        timeWindowDraft.value = TimeWindowDraft(isDialogOpen = true)
    }

    fun dismissAddWindowDialog() {
        timeWindowDraft.value = TimeWindowDraft(isDialogOpen = false)
    }

    fun onWindowLabelChange(value: String) {
        timeWindowDraft.value = timeWindowDraft.value.copy(label = value, error = null)
    }

    fun onWindowStartChange(value: String) {
        timeWindowDraft.value = timeWindowDraft.value.copy(startText = value.take(5), error = null)
    }

    fun onWindowEndChange(value: String) {
        timeWindowDraft.value = timeWindowDraft.value.copy(endText = value.take(5), error = null)
    }

    fun onWindowMaxOpensChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(3)
        timeWindowDraft.value = timeWindowDraft.value.copy(maxOpensText = digits, error = null)
    }

    fun onWindowMaxDurationChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(2)
        timeWindowDraft.value = timeWindowDraft.value.copy(maxDurationText = digits, error = null)
    }

    fun saveTimeWindow() {
        val draft = timeWindowDraft.value
        val start = parseTimeToMinutes(draft.startText)
        val end = parseTimeToMinutes(draft.endText)
        if (start == null || end == null) {
            timeWindowDraft.value = draft.copy(error = "Use 24-hour HH:mm format (e.g. 12:00, 15:30).")
            return
        }
        val maxOpens = draft.maxOpensText.toIntOrNull()
        if (maxOpens == null || maxOpens < 0) {
            timeWindowDraft.value = draft.copy(error = "Max opens must be 0 or greater.")
            return
        }
        val maxDuration = draft.maxDurationText.toIntOrNull()
        if (maxDuration == null || maxDuration !in SessionState.MIN_DURATION_MINUTES..SessionState.MAX_DURATION_MINUTES) {
            timeWindowDraft.value = draft.copy(error = "Duration must be ${SessionState.MIN_DURATION_MINUTES}–${SessionState.MAX_DURATION_MINUTES} min.")
            return
        }
        val label = draft.label.trim().ifEmpty { "Blocked Window" }
        viewModelScope.launch {
            timeWindowRepository.upsert(
                TimeWindow(
                    label = label,
                    startMinuteOfDay = start,
                    endMinuteOfDay = end,
                    maxOpens = maxOpens,
                    maxDurationMinutes = maxDuration,
                    isEnabled = true,
                ),
            )
            timeWindowDraft.value = TimeWindowDraft(isDialogOpen = false)
        }
    }

    fun toggleTimeWindow(id: Long, currentlyEnabled: Boolean) {
        viewModelScope.launch {
            timeWindowRepository.setEnabled(id, !currentlyEnabled)
        }
    }

    fun deleteTimeWindow(id: Long) {
        viewModelScope.launch {
            timeWindowRepository.deleteById(id)
        }
    }

    private fun parseTimeToMinutes(raw: String): Int? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private data class BaseData(
        val settings: AppSettings,
        val status: MonitoringStatus,
        val monitored: List<MonitoredApp>,
        val session: SessionState?,
        val challenges: List<PendingChallenge>,
    )

    private data class AppsAndLogsData(
        val installed: List<LaunchableApp>,
        val query: String,
        val loading: Boolean,
        val logs: List<ReasonLogEntry>,
    )

    private data class WindowsAndOpensData(
        val dailyOpens: List<DailyAppOpenStat>,
        val windows: List<TimeWindow>,
        val draft: TimeWindowDraft,
    )
}
