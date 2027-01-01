package com.why.app.domain.model

data class MonitoredApp(
    val packageName: String,
    val displayName: String,
    val isEnabled: Boolean = true,
    val addedAtMillis: Long,
)

enum class ReasonLogType {
    INITIAL,
    CONTINUATION,
}

data class ReasonLogEntry(
    val id: Long = 0L,
    val packageName: String,
    val appDisplayName: String,
    val reason: String,
    val durationMinutes: Int,
    val type: ReasonLogType,
    val createdAtWallMillis: Long,
)

data class AppOpenEvent(
    val id: Long = 0L,
    val packageName: String,
    val appDisplayName: String,
    val dateKey: String,
    val openedAtWallMillis: Long,
)

data class DailyAppOpenStat(
    val packageName: String,
    val appDisplayName: String,
    val openCount: Int,
)

data class TimeWindow(
    val id: Long = 0L,
    val label: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val maxOpens: Int = DEFAULT_MAX_OPENS,
    val maxDurationMinutes: Int = DEFAULT_MAX_DURATION_MINUTES,
    val isEnabled: Boolean = true,
) {
    init {
        require(startMinuteOfDay in 0 until MINUTES_PER_DAY)
        require(endMinuteOfDay in 0 until MINUTES_PER_DAY)
        require(maxOpens >= 0)
        require(maxDurationMinutes in SessionState.MIN_DURATION_MINUTES..SessionState.MAX_DURATION_MINUTES)
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
        const val DEFAULT_MAX_OPENS = 1
        const val DEFAULT_MAX_DURATION_MINUTES = 1
    }
}

data class AppSettings(
    val inactivityResetMinutes: Int = DEFAULT_INACTIVITY_RESET_MINUTES,
    val isDarkTheme: Boolean = true,
) {
    init {
        require(inactivityResetMinutes in MIN_INACTIVITY_RESET_MINUTES..MAX_INACTIVITY_RESET_MINUTES) {
            "inactivityResetMinutes must be within $MIN_INACTIVITY_RESET_MINUTES..$MAX_INACTIVITY_RESET_MINUTES"
        }
    }

    companion object {
        const val DEFAULT_INACTIVITY_RESET_MINUTES = 30
        const val MIN_INACTIVITY_RESET_MINUTES = 5
        const val MAX_INACTIVITY_RESET_MINUTES = 240
    }
}

enum class SessionStatus {
    ACTIVE,
    PAUSED,
    EXPIRED,
}

/**
 * Recoverable session state for a single monitored app.
 * Uses a monotonic clock for [lastResumedMonotonicMillis] while [status] is [SessionStatus.ACTIVE].
 */
data class SessionState(
    val id: String,
    val packageName: String,
    val reason: String,
    val durationMillis: Long,
    val remainingMillis: Long,
    val status: SessionStatus,
    val lastResumedMonotonicMillis: Long?,
    val lastUpdatedWallMillis: Long,
) {
    companion object {
        const val MIN_DURATION_MINUTES = 1
        const val MAX_DURATION_MINUTES = 60
        val PRESET_DURATION_MINUTES = listOf(2, 5, 10, 15, 30)
    }
}

data class EscalationState(
    val packageName: String,
    val level: Int = MIN_LEVEL,
    val lastUsedWallMillis: Long = 0L,
    val lastCompletedChallengeId: String? = null,
    val cycleStartedWallMillis: Long = 0L,
) {
    init {
        require(level in MIN_LEVEL..MAX_LEVEL) {
            "Escalation level must be in $MIN_LEVEL..$MAX_LEVEL"
        }
    }

    companion object {
        const val MIN_LEVEL = 1
        const val MAX_LEVEL = 5
    }
}

data class ChallengeInstance(
    val id: String,
    val providerId: String,
    val level: Int,
    val prompt: String,
    val hint: String? = null,
    val expectedAnswer: String,
    val metadata: Map<String, String> = emptyMap(),
)

sealed interface ChallengeResult {
    data object Passed : ChallengeResult
    data class Failed(val feedback: String) : ChallengeResult
}

data class PendingChallenge(
    val id: String,
    val packageName: String,
    val sessionId: String,
    val providerId: String,
    val level: Int,
    val prompt: String,
    val hint: String?,
    val expectedAnswer: String,
    val metadata: Map<String, String>,
    val createdAtWallMillis: Long,
    val isResolved: Boolean = false,
) {
    fun toChallengeInstance(): ChallengeInstance = ChallengeInstance(
        id = id,
        providerId = providerId,
        level = level,
        prompt = prompt,
        hint = hint,
        expectedAnswer = expectedAnswer,
        metadata = metadata,
    )
}

data class ForegroundEvent(
    val packageName: String,
    val timestampMonotonicMillis: Long,
    val timestampWallMillis: Long,
)

enum class MonitoringStatus {
    ACTIVE,
    PERMISSION_REQUIRED,
    DISCONNECTED,
}

sealed interface InterventionAction {
    data object None : InterventionAction

    data class ShowIntentionPrompt(
        val packageName: String,
    ) : InterventionAction

    data class ResumeSession(
        val session: SessionState,
    ) : InterventionAction

    data class ShowPendingChallenge(
        val packageName: String,
        val challenge: PendingChallenge,
    ) : InterventionAction

    data class ShowWindowBlocked(
        val packageName: String,
        val window: TimeWindow,
        val usedOpens: Int,
    ) : InterventionAction
}
