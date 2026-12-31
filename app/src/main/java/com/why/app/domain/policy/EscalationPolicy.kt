package com.why.app.domain.policy

import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.EscalationState

class EscalationPolicy(
    private val wallClock: WallClock,
) {
    fun isCycleExpired(
        current: EscalationState?,
        globalResetMinutes: Int,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): Boolean {
        if (current == null || current.cycleStartedWallMillis <= 0L) {
            return false
        }
        val thresholdMillis = globalResetMinutes.toLong() * MILLIS_PER_MINUTE
        val elapsedMillis = (nowWallMillis - current.cycleStartedWallMillis).coerceAtLeast(0L)
        return elapsedMillis >= thresholdMillis
    }

    fun remainingCycleMillis(
        current: EscalationState?,
        globalResetMinutes: Int,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): Long? {
        if (current == null || current.cycleStartedWallMillis <= 0L) {
            return null
        }
        val thresholdMillis = globalResetMinutes.toLong() * MILLIS_PER_MINUTE
        val elapsedMillis = (nowWallMillis - current.cycleStartedWallMillis).coerceAtLeast(0L)
        return (thresholdMillis - elapsedMillis).coerceAtLeast(0L)
    }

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
                cycleStartedWallMillis = 0L,
            )
        }

        return if (isCycleExpired(current, inactivityResetMinutes, nowWallMillis)) {
            EscalationState(
                packageName = packageName,
                level = EscalationState.MIN_LEVEL,
                lastUsedWallMillis = current.lastUsedWallMillis,
                lastCompletedChallengeId = null,
                cycleStartedWallMillis = 0L,
            )
        } else {
            current
        }
    }

    fun onSessionStarted(
        current: EscalationState?,
        packageName: String,
        globalResetMinutes: Int,
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): EscalationState {
        val effective = effectiveState(
            current = current,
            packageName = packageName,
            inactivityResetMinutes = globalResetMinutes,
            nowWallMillis = nowWallMillis,
        )
        val cycleStart = if (effective.cycleStartedWallMillis > 0L) {
            effective.cycleStartedWallMillis
        } else {
            nowWallMillis
        }
        return effective.copy(
            lastUsedWallMillis = nowWallMillis,
            cycleStartedWallMillis = cycleStart,
        )
    }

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

        val cycleStart = if (effective.cycleStartedWallMillis > 0L) {
            effective.cycleStartedWallMillis
        } else {
            nowWallMillis
        }
        val nextLevel = (effective.level + 1).coerceAtMost(EscalationState.MAX_LEVEL)
        return effective.copy(
            level = nextLevel,
            lastUsedWallMillis = nowWallMillis,
            lastCompletedChallengeId = challengeId,
            cycleStartedWallMillis = cycleStart,
        )
    }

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
