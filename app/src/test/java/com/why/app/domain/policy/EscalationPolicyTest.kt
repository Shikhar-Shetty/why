package com.why.app.domain.policy

import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.EscalationState
import org.junit.Assert.assertEquals
import org.junit.Test

class EscalationPolicyTest {

    private var fakeWallNow = 1_000_000L
    private val wallClock = object : WallClock {
        override fun currentTimeMillis(): Long = fakeWallNow
    }
    private val policy = EscalationPolicy(wallClock)

    @Test
    fun effectiveState_defaultsToLevelOneWhenMissing() {
        val state = policy.effectiveState(null, "com.example.app", inactivityResetMinutes = 30)
        assertEquals(EscalationState.MIN_LEVEL, state.level)
        assertEquals("com.example.app", state.packageName)
    }

    @Test
    fun onChallengeCompleted_incrementsAndCapsAtMaxLevel() {
        var state: EscalationState? = null
        repeat(8) { index ->
            fakeWallNow += 60_000L
            state = policy.onChallengeCompleted(
                current = state,
                packageName = "com.example.app",
                challengeId = "challenge-$index",
                inactivityResetMinutes = 30,
            )
        }
        assertEquals(EscalationState.MAX_LEVEL, state!!.level)
    }

    @Test
    fun onChallengeCompleted_isIdempotentForSameChallengeId() {
        val first = policy.onChallengeCompleted(
            current = null,
            packageName = "com.example.app",
            challengeId = "challenge-1",
            inactivityResetMinutes = 30,
        )
        val duplicate = policy.onChallengeCompleted(
            current = first,
            packageName = "com.example.app",
            challengeId = "challenge-1",
            inactivityResetMinutes = 30,
        )
        assertEquals(2, first.level)
        assertEquals(first.level, duplicate.level)
    }

    @Test
    fun effectiveState_resetsToLevelOneAfterGlobalInactivityThreshold() {
        val escalated = EscalationState(
            packageName = "com.example.app",
            level = 4,
            lastUsedWallMillis = 1_000_000L,
            lastCompletedChallengeId = "c-3",
        )

        // 29 minutes later: still escalated
        fakeWallNow = 1_000_000L + 29 * 60_000L
        assertEquals(4, policy.effectiveState(escalated, "com.example.app", 30).level)

        // 30 minutes later: reset to 1
        fakeWallNow = 1_000_000L + 30 * 60_000L
        assertEquals(1, policy.effectiveState(escalated, "com.example.app", 30).level)
    }

    @Test
    fun escalation_isTrackedSeparatelyPerApp() {
        val appA = policy.onChallengeCompleted(null, "com.app.a", "c-a1", 30)
        val appB = policy.effectiveState(null, "com.app.b", 30)
        assertEquals(2, appA.level)
        assertEquals(1, appB.level)
    }
}
