package com.why.app.data.android

import com.why.app.domain.challenge.ChallengeEngine
import com.why.app.domain.challenge.ChallengeGenerationResult
import com.why.app.domain.clock.MonotonicClock
import com.why.app.domain.clock.WallClock
import com.why.app.domain.coordinator.InterventionCoordinator
import com.why.app.domain.model.ChallengeResult
import com.why.app.domain.model.EscalationState
import com.why.app.domain.model.ForegroundEvent
import com.why.app.domain.model.InterventionAction
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.ReasonLogType
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.SessionStatus
import com.why.app.domain.model.TimeWindow
import com.why.app.domain.policy.EscalationPolicy
import com.why.app.domain.policy.TimeWindowPolicy
import com.why.app.domain.repository.AppOpenRepository
import com.why.app.domain.repository.EscalationRepository
import com.why.app.domain.repository.MonitoredAppRepository
import com.why.app.domain.repository.PendingChallengeRepository
import com.why.app.domain.repository.ReasonLogRepository
import com.why.app.domain.repository.RecentChallengeRepository
import com.why.app.domain.repository.SessionRepository
import com.why.app.domain.repository.SettingsRepository
import com.why.app.domain.repository.TimeWindowRepository
import com.why.app.domain.session.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveWindowInfo(
    val window: TimeWindow,
    val usedOpens: Int,
)

@Singleton
class WhyRuntimeController @Inject constructor(
    private val monitoredAppRepository: MonitoredAppRepository,
    private val settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val escalationRepository: EscalationRepository,
    private val pendingChallengeRepository: PendingChallengeRepository,
    private val recentChallengeRepository: RecentChallengeRepository,
    private val reasonLogRepository: ReasonLogRepository,
    private val appOpenRepository: AppOpenRepository,
    private val timeWindowRepository: TimeWindowRepository,
    private val installedAppsProvider: InstalledAppsProvider,
    private val sessionManager: SessionManager,
    private val escalationPolicy: EscalationPolicy,
    private val timeWindowPolicy: TimeWindowPolicy,
    private val interventionCoordinator: InterventionCoordinator,
    private val challengeEngine: ChallengeEngine,
    private val interventionPresenter: InterventionPresenter,
    private val homeNavigator: HomeNavigator,
    private val monotonicClock: MonotonicClock,
    private val wallClock: WallClock,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var activeForegroundPackage: String? = null
    private var expiryTimerJob: Job? = null
    private var globalResetTimerJob: Job? = null

    fun onForegroundAppChanged(packageName: String) {
        val event = ForegroundEvent(
            packageName = packageName,
            timestampMonotonicMillis = monotonicClock.elapsedRealtimeMillis(),
            timestampWallMillis = wallClock.currentTimeMillis(),
        )
        scope.launch {
            mutex.withLock {
                handleForegroundEventLocked(event)
            }
        }
    }

    fun recoverPersistedState() {
        scope.launch {
            mutex.withLock {
                val active = sessionRepository.getLatestActiveOrPaused() ?: return@withLock
                val settings = settingsRepository.getSettings()
                val escalation = escalationRepository.getForPackage(active.packageName)
                if (escalationPolicy.isCycleExpired(escalation, settings.inactivityResetMinutes)) {
                    resetAppCycleLocked(active.packageName)
                    return@withLock
                }
                val recovered = sessionManager.recover(active)
                sessionRepository.save(recovered)
                if (recovered.status == SessionStatus.EXPIRED) {
                    ensurePendingChallengeLocked(recovered.packageName, recovered.id)
                }
            }
        }
    }

    suspend fun getActiveWindowInfo(packageName: String): ActiveWindowInfo? = mutex.withLock {
        val nowWall = wallClock.currentTimeMillis()
        val enabledWindows = timeWindowRepository.getEnabled()
        val activeWindow = timeWindowPolicy.activeWindowFor(enabledWindows, nowWall)
            ?: return@withLock null
        val startMillis = timeWindowPolicy.windowStartWallMillis(activeWindow, nowWall)
        val usedOpens = appOpenRepository.countOpensSince(packageName, startMillis)
        ActiveWindowInfo(window = activeWindow, usedOpens = usedOpens)
    }

    suspend fun startSession(
        packageName: String,
        reason: String,
        durationMinutes: Int,
    ): SessionState = mutex.withLock {
        val nowWall = wallClock.currentTimeMillis()
        val enabledWindows = timeWindowRepository.getEnabled()
        val activeWindow = timeWindowPolicy.activeWindowFor(enabledWindows, nowWall)
        val effectiveDuration = if (activeWindow != null) {
            durationMinutes.coerceIn(
                SessionState.MIN_DURATION_MINUTES,
                activeWindow.maxDurationMinutes,
            )
        } else {
            durationMinutes.coerceIn(
                SessionState.MIN_DURATION_MINUTES,
                SessionState.MAX_DURATION_MINUTES,
            )
        }

        val settings = settingsRepository.getSettings()
        val existingEscalation = escalationRepository.getForPackage(packageName)
        val updatedEscalation = escalationPolicy.onSessionStarted(
            current = existingEscalation,
            packageName = packageName,
            globalResetMinutes = settings.inactivityResetMinutes,
            nowWallMillis = nowWall,
        )
        escalationRepository.save(updatedEscalation)

        val session = sessionManager.startSession(
            packageName = packageName,
            reason = reason,
            durationMinutes = effectiveDuration,
            nowWallMillis = nowWall,
        )
        sessionRepository.save(session)
        reasonLogRepository.record(
            ReasonLogEntry(
                packageName = packageName,
                appDisplayName = installedAppsProvider.getAppLabel(packageName),
                reason = reason.trim(),
                durationMinutes = effectiveDuration,
                type = ReasonLogType.INITIAL,
                createdAtWallMillis = nowWall,
            ),
        )
        activeForegroundPackage = packageName
        scheduleTimersLocked(session, updatedEscalation, settings.inactivityResetMinutes, nowWall)
        session
    }

    fun declineAndExitHome() {
        cancelTimers()
        homeNavigator.goHome()
    }

    suspend fun ensureChallengeForPackage(packageName: String): ChallengeGenerationResult =
        mutex.withLock {
            val existing = pendingChallengeRepository.getUnresolvedForPackage(packageName)
            if (existing != null) {
                return@withLock ChallengeGenerationResult.Success(existing.toChallengeInstance())
            }
            val session = sessionRepository.getSessionForPackage(packageName)
            ensurePendingChallengeLocked(packageName, session?.id ?: "manual")
        }

    suspend fun submitChallengeAnswer(
        packageName: String,
        submission: String,
        reflectionReason: String,
        nextDurationMinutes: Int,
    ): ChallengeResult = mutex.withLock {
        val nowWall = wallClock.currentTimeMillis()
        val settings = settingsRepository.getSettings()
        val currentEscalation = escalationRepository.getForPackage(packageName)

        if (escalationPolicy.isCycleExpired(currentEscalation, settings.inactivityResetMinutes, nowWall)) {
            resetAppCycleLocked(packageName, nowWall)
            interventionPresenter.showIntentionPrompt(packageName)
            return@withLock ChallengeResult.Failed("Global reset reached. Restarting from Level 1.")
        }

        val pending = pendingChallengeRepository.getUnresolvedForPackage(packageName)
            ?: return@withLock ChallengeResult.Failed("Challenge unavailable. Please exit and retry.")

        val result = challengeEngine.verify(pending.toChallengeInstance(), submission)
        if (result is ChallengeResult.Passed) {
            pendingChallengeRepository.markResolved(pending.id)

            val updatedEscalation = escalationPolicy.onChallengeCompleted(
                current = currentEscalation,
                packageName = packageName,
                challengeId = pending.id,
                inactivityResetMinutes = settings.inactivityResetMinutes,
                nowWallMillis = nowWall,
            )
            escalationRepository.save(updatedEscalation)

            val enabledWindows = timeWindowRepository.getEnabled()
            val activeWindow = timeWindowPolicy.activeWindowFor(enabledWindows, nowWall)
            val effectiveDuration = if (activeWindow != null) {
                nextDurationMinutes.coerceIn(
                    SessionState.MIN_DURATION_MINUTES,
                    activeWindow.maxDurationMinutes,
                )
            } else {
                nextDurationMinutes.coerceIn(
                    SessionState.MIN_DURATION_MINUTES,
                    SessionState.MAX_DURATION_MINUTES,
                )
            }

            val resolvedReason = reflectionReason.ifBlank { "Continued session" }
            val newSession = sessionManager.startSession(
                packageName = packageName,
                reason = resolvedReason,
                durationMinutes = effectiveDuration,
                nowWallMillis = nowWall,
            )
            sessionRepository.save(newSession)
            reasonLogRepository.record(
                ReasonLogEntry(
                    packageName = packageName,
                    appDisplayName = installedAppsProvider.getAppLabel(packageName),
                    reason = resolvedReason,
                    durationMinutes = effectiveDuration,
                    type = ReasonLogType.CONTINUATION,
                    createdAtWallMillis = nowWall,
                ),
            )
            activeForegroundPackage = packageName
            scheduleTimersLocked(newSession, updatedEscalation, settings.inactivityResetMinutes, nowWall)
        }
        result
    }

    private suspend fun handleForegroundEventLocked(event: ForegroundEvent) {
        val prevPackage = activeForegroundPackage
        if (event.packageName == prevPackage) {
            return
        }

        if (event.packageName == WHY_PACKAGE_NAME) {
            cancelTimers()
            return
        }

        if (prevPackage != null) {
            val prevSession = sessionRepository.getSessionForPackage(prevPackage)
            if (prevSession != null && prevSession.status == SessionStatus.ACTIVE) {
                val paused = sessionManager.pause(
                    session = prevSession,
                    nowMonotonicMillis = event.timestampMonotonicMillis,
                    nowWallMillis = event.timestampWallMillis,
                )
                sessionRepository.save(paused)
                if (paused.status == SessionStatus.EXPIRED) {
                    ensurePendingChallengeLocked(prevPackage, paused.id)
                }
            }
            cancelTimers()
        }

        activeForegroundPackage = event.packageName

        val monitoredPackages = monitoredAppRepository.observeEnabledPackageNames().first()
        if (event.packageName !in monitoredPackages) {
            return
        }

        val enabledWindows = timeWindowRepository.getEnabled()
        val activeWindow = timeWindowPolicy.activeWindowFor(enabledWindows, event.timestampWallMillis)
        val usedOpensBefore = if (activeWindow != null) {
            val startMillis = timeWindowPolicy.windowStartWallMillis(activeWindow, event.timestampWallMillis)
            appOpenRepository.countOpensSince(event.packageName, startMillis)
        } else {
            0
        }

        val dateKey = timeWindowPolicy.dateKeyFor(event.timestampWallMillis)
        appOpenRepository.recordOpen(
            packageName = event.packageName,
            appDisplayName = installedAppsProvider.getAppLabel(event.packageName),
            dateKey = dateKey,
            openedAtWallMillis = event.timestampWallMillis,
        )

        if (activeWindow != null && usedOpensBefore >= activeWindow.maxOpens) {
            cancelTimers()
            interventionPresenter.showWindowBlocked(event.packageName)
            return
        }

        val settings = settingsRepository.getSettings()
        val escalation = escalationRepository.getForPackage(event.packageName)
        if (escalationPolicy.isCycleExpired(escalation, settings.inactivityResetMinutes, event.timestampWallMillis)) {
            resetAppCycleLocked(event.packageName, event.timestampWallMillis)
            interventionPresenter.showIntentionPrompt(event.packageName)
            return
        }

        val pendingChallenge = pendingChallengeRepository.getUnresolvedForPackage(event.packageName)
        val existingSession = sessionRepository.getSessionForPackage(event.packageName)

        when (
            val action = interventionCoordinator.decide(
                event = event,
                monitoredPackages = monitoredPackages,
                sessionForPackage = existingSession,
                unresolvedChallenge = pendingChallenge,
            )
        ) {
            InterventionAction.None -> Unit
            is InterventionAction.ShowWindowBlocked -> {
                cancelTimers()
                interventionPresenter.showWindowBlocked(action.packageName)
            }
            is InterventionAction.ShowPendingChallenge -> {
                interventionPresenter.showChallenge(action.packageName)
            }
            is InterventionAction.ResumeSession -> {
                sessionRepository.save(action.session)
                val updatedEscalation = escalationPolicy.onSessionStarted(
                    current = escalation,
                    packageName = event.packageName,
                    globalResetMinutes = settings.inactivityResetMinutes,
                    nowWallMillis = event.timestampWallMillis,
                )
                escalationRepository.save(updatedEscalation)
                scheduleTimersLocked(
                    session = action.session,
                    escalation = updatedEscalation,
                    globalResetMinutes = settings.inactivityResetMinutes,
                    nowWallMillis = event.timestampWallMillis,
                )
            }
            is InterventionAction.ShowIntentionPrompt -> {
                if (existingSession != null && existingSession.status == SessionStatus.EXPIRED) {
                    ensurePendingChallengeLocked(action.packageName, existingSession.id)
                    interventionPresenter.showChallenge(action.packageName)
                } else {
                    interventionPresenter.showIntentionPrompt(action.packageName)
                }
            }
        }
    }

    private suspend fun resetAppCycleLocked(
        packageName: String,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ) {
        cancelTimers()
        sessionRepository.deleteForPackage(packageName)
        pendingChallengeRepository.deleteForPackage(packageName)
        escalationRepository.save(
            EscalationState(
                packageName = packageName,
                level = EscalationState.MIN_LEVEL,
                lastUsedWallMillis = nowWallMillis,
                lastCompletedChallengeId = null,
                cycleStartedWallMillis = 0L,
            ),
        )
    }

    private suspend fun ensurePendingChallengeLocked(
        packageName: String,
        sessionId: String,
    ): ChallengeGenerationResult {
        val existing = pendingChallengeRepository.getUnresolvedForPackage(packageName)
        if (existing != null) {
            return ChallengeGenerationResult.Success(existing.toChallengeInstance())
        }

        val nowWall = wallClock.currentTimeMillis()
        val settings = settingsRepository.getSettings()
        val currentEscalation = escalationRepository.getForPackage(packageName)
        val effective = escalationPolicy.effectiveState(
            current = currentEscalation,
            packageName = packageName,
            inactivityResetMinutes = settings.inactivityResetMinutes,
            nowWallMillis = nowWall,
        )
        escalationRepository.save(effective)

        val recentIds = recentChallengeRepository.getRecentIds(packageName, RECENT_HISTORY_LIMIT).toSet()
        return when (val generated = challengeEngine.generateForLevel(effective.level, recentIds)) {
            is ChallengeGenerationResult.Failure -> generated
            is ChallengeGenerationResult.Success -> {
                val instance = generated.instance
                pendingChallengeRepository.save(
                    PendingChallenge(
                        id = instance.id,
                        packageName = packageName,
                        sessionId = sessionId,
                        providerId = instance.providerId,
                        level = instance.level,
                        prompt = instance.prompt,
                        hint = instance.hint,
                        expectedAnswer = instance.expectedAnswer,
                        metadata = instance.metadata,
                        createdAtWallMillis = nowWall,
                        isResolved = false,
                    ),
                )
                recentChallengeRepository.recordShown(packageName, instance.id, nowWall)
                generated
            }
        }
    }

    private fun scheduleTimersLocked(
        session: SessionState,
        escalation: EscalationState,
        globalResetMinutes: Int,
        nowWallMillis: Long,
    ) {
        cancelTimers()
        if (session.status != SessionStatus.ACTIVE) return

        val delayMillis = session.remainingMillis.coerceAtLeast(0L)
        expiryTimerJob = scope.launch {
            delay(delayMillis)
            mutex.withLock {
                if (activeForegroundPackage != session.packageName) return@withLock
                val currentSettings = settingsRepository.getSettings()
                val currentEscalation = escalationRepository.getForPackage(session.packageName)
                if (escalationPolicy.isCycleExpired(currentEscalation, currentSettings.inactivityResetMinutes)) {
                    resetAppCycleLocked(session.packageName)
                    interventionPresenter.showIntentionPrompt(session.packageName)
                    return@withLock
                }
                val latest = sessionRepository.getSessionForPackage(session.packageName) ?: return@withLock
                val ticked = sessionManager.tick(latest)
                sessionRepository.save(ticked)
                if (ticked.status == SessionStatus.EXPIRED) {
                    ensurePendingChallengeLocked(session.packageName, ticked.id)
                    interventionPresenter.showChallenge(session.packageName)
                }
            }
        }

        val remainingGlobalMillis = escalationPolicy.remainingCycleMillis(
            current = escalation,
            globalResetMinutes = globalResetMinutes,
            nowWallMillis = nowWallMillis,
        )
        if (remainingGlobalMillis != null) {
            globalResetTimerJob = scope.launch {
                delay(remainingGlobalMillis.coerceAtLeast(0L))
                mutex.withLock {
                    if (activeForegroundPackage != session.packageName) return@withLock
                    val currentSettings = settingsRepository.getSettings()
                    val currentEscalation = escalationRepository.getForPackage(session.packageName)
                    if (escalationPolicy.isCycleExpired(currentEscalation, currentSettings.inactivityResetMinutes)) {
                        resetAppCycleLocked(session.packageName)
                        interventionPresenter.showIntentionPrompt(session.packageName)
                    }
                }
            }
        }
    }

    private fun cancelTimers() {
        expiryTimerJob?.cancel()
        expiryTimerJob = null
        globalResetTimerJob?.cancel()
        globalResetTimerJob = null
    }

    companion object {
        private const val WHY_PACKAGE_NAME = "com.why.app"
        private const val RECENT_HISTORY_LIMIT = 10
    }
}
