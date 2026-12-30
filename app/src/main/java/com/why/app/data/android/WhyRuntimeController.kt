package com.why.app.data.android

import com.why.app.domain.challenge.ChallengeEngine
import com.why.app.domain.challenge.ChallengeGenerationResult
import com.why.app.domain.clock.MonotonicClock
import com.why.app.domain.clock.WallClock
import com.why.app.domain.coordinator.InterventionCoordinator
import com.why.app.domain.model.ChallengeResult
import com.why.app.domain.model.ForegroundEvent
import com.why.app.domain.model.InterventionAction
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.ReasonLogType
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.SessionStatus
import com.why.app.domain.policy.EscalationPolicy
import com.why.app.domain.repository.EscalationRepository
import com.why.app.domain.repository.MonitoredAppRepository
import com.why.app.domain.repository.PendingChallengeRepository
import com.why.app.domain.repository.ReasonLogRepository
import com.why.app.domain.repository.RecentChallengeRepository
import com.why.app.domain.repository.SessionRepository
import com.why.app.domain.repository.SettingsRepository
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

/**
 * Coordinates foreground events from [com.why.app.service.WhyAccessibilityService] with
 * domain rules, Room persistence, and intervention presentation.
 *
 * Uses event-driven transitions plus a single bounded timer job ONLY while a monitored app
 * holds an ACTIVE foreground session (no permanent polling).
 */
@Singleton
class WhyRuntimeController @Inject constructor(
    private val monitoredAppRepository: MonitoredAppRepository,
    private val settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val escalationRepository: EscalationRepository,
    private val pendingChallengeRepository: PendingChallengeRepository,
    private val recentChallengeRepository: RecentChallengeRepository,
    private val reasonLogRepository: ReasonLogRepository,
    private val installedAppsProvider: InstalledAppsProvider,
    private val sessionManager: SessionManager,
    private val escalationPolicy: EscalationPolicy,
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
                val recovered = sessionManager.recover(active)
                sessionRepository.save(recovered)
                if (recovered.status == SessionStatus.EXPIRED) {
                    ensurePendingChallengeLocked(recovered.packageName, recovered.id)
                }
            }
        }
    }

    suspend fun startSession(
        packageName: String,
        reason: String,
        durationMinutes: Int,
    ): SessionState = mutex.withLock {
        val session = sessionManager.startSession(
            packageName = packageName,
            reason = reason,
            durationMinutes = durationMinutes,
        )
        sessionRepository.save(session)
        reasonLogRepository.record(
            ReasonLogEntry(
                packageName = packageName,
                appDisplayName = installedAppsProvider.getAppLabel(packageName),
                reason = reason.trim(),
                durationMinutes = durationMinutes,
                type = ReasonLogType.INITIAL,
                createdAtWallMillis = wallClock.currentTimeMillis(),
            ),
        )
        activeForegroundPackage = packageName
        val settings = settingsRepository.getSettings()
        val escalation = escalationRepository.getForPackage(packageName)
        escalationRepository.save(
            escalationPolicy.recordActivity(
                current = escalation,
                packageName = packageName,
                inactivityResetMinutes = settings.inactivityResetMinutes,
            ),
        )
        scheduleExpiryTimerLocked(session)
        session
    }

    fun declineAndExitHome() {
        cancelExpiryTimer()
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
        val pending = pendingChallengeRepository.getUnresolvedForPackage(packageName)
            ?: return@withLock ChallengeResult.Failed("Challenge unavailable. Please exit and retry.")

        val result = challengeEngine.verify(pending.toChallengeInstance(), submission)
        if (result is ChallengeResult.Passed) {
            pendingChallengeRepository.markResolved(pending.id)

            val settings = settingsRepository.getSettings()
            val currentEscalation = escalationRepository.getForPackage(packageName)
            val updatedEscalation = escalationPolicy.onChallengeCompleted(
                current = currentEscalation,
                packageName = packageName,
                challengeId = pending.id,
                inactivityResetMinutes = settings.inactivityResetMinutes,
            )
            escalationRepository.save(updatedEscalation)

            val resolvedReason = reflectionReason.ifBlank { "Continued session" }
            val newSession = sessionManager.startSession(
                packageName = packageName,
                reason = resolvedReason,
                durationMinutes = nextDurationMinutes,
            )
            sessionRepository.save(newSession)
            reasonLogRepository.record(
                ReasonLogEntry(
                    packageName = packageName,
                    appDisplayName = installedAppsProvider.getAppLabel(packageName),
                    reason = resolvedReason,
                    durationMinutes = nextDurationMinutes,
                    type = ReasonLogType.CONTINUATION,
                    createdAtWallMillis = wallClock.currentTimeMillis(),
                ),
            )
            activeForegroundPackage = packageName
            scheduleExpiryTimerLocked(newSession)
        }
        result
    }

    private suspend fun handleForegroundEventLocked(event: ForegroundEvent) {
        val prevPackage = activeForegroundPackage
        if (event.packageName == prevPackage) {
            // Safe no-op for duplicate foreground events.
            return
        }

        // Ignore our own intervention UI window transitions so we don't pause/loop wrongly.
        if (event.packageName == WHY_PACKAGE_NAME) {
            cancelExpiryTimer()
            return
        }

        // Pause the previously active session if leaving its app.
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
            cancelExpiryTimer()
        }

        activeForegroundPackage = event.packageName

        val monitoredPackages = monitoredAppRepository.observeEnabledPackageNames().first()
        if (event.packageName !in monitoredPackages) {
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
            is InterventionAction.ShowPendingChallenge -> {
                interventionPresenter.showChallenge(action.packageName)
            }
            is InterventionAction.ResumeSession -> {
                sessionRepository.save(action.session)
                val settings = settingsRepository.getSettings()
                val currentEscalation = escalationRepository.getForPackage(event.packageName)
                escalationRepository.save(
                    escalationPolicy.recordActivity(
                        current = currentEscalation,
                        packageName = event.packageName,
                        inactivityResetMinutes = settings.inactivityResetMinutes,
                        nowWallMillis = event.timestampWallMillis,
                    ),
                )
                scheduleExpiryTimerLocked(action.session)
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

    private suspend fun ensurePendingChallengeLocked(
        packageName: String,
        sessionId: String,
    ): ChallengeGenerationResult {
        val existing = pendingChallengeRepository.getUnresolvedForPackage(packageName)
        if (existing != null) {
            return ChallengeGenerationResult.Success(existing.toChallengeInstance())
        }

        val settings = settingsRepository.getSettings()
        val currentEscalation = escalationRepository.getForPackage(packageName)
        val effective = escalationPolicy.effectiveState(
            current = currentEscalation,
            packageName = packageName,
            inactivityResetMinutes = settings.inactivityResetMinutes,
        )
        escalationRepository.save(effective)

        val recentIds = recentChallengeRepository.getRecentIds(packageName, RECENT_HISTORY_LIMIT).toSet()
        return when (val generated = challengeEngine.generateForLevel(effective.level, recentIds)) {
            is ChallengeGenerationResult.Failure -> generated
            is ChallengeGenerationResult.Success -> {
                val instance = generated.instance
                val nowWall = wallClock.currentTimeMillis()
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

    private fun scheduleExpiryTimerLocked(session: SessionState) {
        cancelExpiryTimer()
        if (session.status != SessionStatus.ACTIVE) return
        val delayMillis = session.remainingMillis.coerceAtLeast(0L)
        expiryTimerJob = scope.launch {
            delay(delayMillis)
            mutex.withLock {
                if (activeForegroundPackage != session.packageName) return@withLock
                val latest = sessionRepository.getSessionForPackage(session.packageName) ?: return@withLock
                val ticked = sessionManager.tick(latest)
                sessionRepository.save(ticked)
                if (ticked.status == SessionStatus.EXPIRED) {
                    ensurePendingChallengeLocked(session.packageName, ticked.id)
                    interventionPresenter.showChallenge(session.packageName)
                }
            }
        }
    }

    private fun cancelExpiryTimer() {
        expiryTimerJob?.cancel()
        expiryTimerJob = null
    }

    companion object {
        private const val WHY_PACKAGE_NAME = "com.why.app"
        private const val RECENT_HISTORY_LIMIT = 10
    }
}
