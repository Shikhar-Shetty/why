package com.why.app.ui.main

import android.graphics.drawable.Drawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.why.app.data.android.InstalledAppsProvider
import com.why.app.data.android.LaunchableApp
import com.why.app.data.android.MonitoringStatusProvider
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.EscalationState
import com.why.app.domain.model.MonitoredApp
import com.why.app.domain.model.MonitoringStatus
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.SessionState
import com.why.app.domain.policy.EscalationPolicy
import com.why.app.domain.repository.EscalationRepository
import com.why.app.domain.repository.MonitoredAppRepository
import com.why.app.domain.repository.PendingChallengeRepository
import com.why.app.domain.repository.ReasonLogRepository
import com.why.app.domain.repository.SessionRepository
import com.why.app.domain.repository.SettingsRepository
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
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val monitoredAppRepository: MonitoredAppRepository,
    private val settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val escalationRepository: EscalationRepository,
    private val pendingChallengeRepository: PendingChallengeRepository,
    private val reasonLogRepository: ReasonLogRepository,
    private val escalationPolicy: EscalationPolicy,
    private val installedAppsProvider: InstalledAppsProvider,
    private val monitoringStatusProvider: MonitoringStatusProvider,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(MainTab.HOME)
    private val appSearchQuery = MutableStateFlow("")
    private val launchableApps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    private val isLoadingApps = MutableStateFlow(false)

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

    val uiState: StateFlow<MainUiState> = combine(
        selectedTab,
        baseData,
        escalationRepository.observeAll(),
        appsAndLogs,
    ) { tab, base, escalations, extra ->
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
}
