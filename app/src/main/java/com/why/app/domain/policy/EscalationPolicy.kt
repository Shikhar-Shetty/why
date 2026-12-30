package com.why.app.domain.policy

import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.EscalationState

/**
 * Tracks per-app challenge escalation (levels 1..5) and applies the global inactivity reset
 * using real elapsed wall-clock time.
 */
class EscalationPolicy(
    private val wallClock: WallClock,
) {
    /**
     * Computes the effective escalation state for [packageName], resetting to level 1 if
     * real elapsed inactivity meets or exceeds [inactivityResetMinutes].
     */
    fun effectiveState(
        current: EscalationState?,
        packageName: String,
        inactivityResetMinutes: Int,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): EscalationState {
        if (current == null) {
            return EscalationState(
                packageName = packageName,
                level = EscalationState.MIN_LEVEL,
                lastUsedWallMillis = 0L,
            )
        }

        val resetThresholdMillis = inactivityResetMinutes.toLong() * MILLIS_PER_MINUTE
        val elapsedMillis = (nowWallMillis - current.lastUsedWallMillis).coerceAtLeast(0L)
        return if (current.lastUsedWallMillis > 0L && elapsedMillis >= resetThresholdMillis) {
            EscalationState(
                packageName = packageName,
                level = EscalationState.MIN_LEVEL,
                lastUsedWallMillis = current.lastUsedWallMillis,
                lastCompletedChallengeId = null,
            )
        } else {
            current
        }
    }

    /**
     * Returns the updated state after completing [challengeId] and choosing to continue.
     * Idempotent: completing the same [challengeId] twice will never double-escalate.
     */
    fun onChallengeCompleted(
        current: EscalationState?,
        packageName: String,
        challengeId: String,
        inactivityResetMinutes: Int,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): EscalationState {
        val effective = effectiveState(
            current = current,
            packageName = packageName,
            inactivityResetMinutes = inactivityResetMinutes,
            nowWallMillis = nowWallMillis,
        )

        if (effective.lastCompletedChallengeId == challengeId) {
            return effective
        }

        val nextLevel = (effective.level + 1).coerceAtMost(EscalationState.MAX_LEVEL)
        return effective.copy(
            level = nextLevel,
            lastUsedWallMillis = nowWallMillis,
            lastCompletedChallengeId = challengeId,
        )
    }

    /**
     * Records foreground usage timestamp without changing the escalation level.
     */
    fun recordActivity(
        current: EscalationState?,
        packageName: String,
        inactivityResetMinutes: Int,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): EscalationState {
        val effective = effectiveState(
            current = current,
            packageName = packageName,
            inactivityResetMinutes = inactivityResetMinutes,
            nowWallMillis = nowWallMillis,
        )
        return effective.copy(lastUsedWallMillis = nowWallMillis)
    }

    companion object {
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
