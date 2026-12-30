package com.why.app.domain.coordinator

import com.why.app.domain.clock.MonotonicClock
import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.ForegroundEvent
import com.why.app.domain.model.InterventionAction
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.session.SessionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InterventionCoordinatorTest {

    private var monoNow = 10_000L
    private var wallNow = 1_000_000L
    private val sessionManager = SessionManager(
        monotonicClock = object : MonotonicClock {
            override fun elapsedRealtimeMillis(): Long = monoNow
        },
        wallClock = object : WallClock {
            override fun currentTimeMillis(): Long = wallNow
        },
    )
    private val coordinator = InterventionCoordinator(sessionManager)

    private fun event(pkg: String) = ForegroundEvent(pkg, monoNow, wallNow)

    @Test
    fun unmonitoredApp_returnsNone() {
        val action = coordinator.decide(
            event = event("com.unmonitored"),
            monitoredPackages = setOf("com.monitored"),
            sessionForPackage = null,
            unresolvedChallenge = null,
        )
        assertEquals(InterventionAction.None, action)
    }

    @Test
    fun unresolvedChallenge_takesPriorityOverActiveSession() {
        val session = sessionManager.startSession("com.monitored", "Work", durationMinutes = 5)
        val challenge = PendingChallenge(
            id = "c-1",
            packageName = "com.monitored",
            sessionId = session.id,
            providerId = "punctuated_typing",
            level = 1,
            prompt = "Test;",
            hint = null,
            expectedAnswer = "Test;",
            metadata = emptyMap(),
            createdAtWallMillis = wallNow,
            isResolved = false,
        )

        val action = coordinator.decide(
            event = event("com.monitored"),
            monitoredPackages = setOf("com.monitored"),
            sessionForPackage = session,
            unresolvedChallenge = challenge,
        )
        assertTrue(action is InterventionAction.ShowPendingChallenge)
        assertEquals("c-1", (action as InterventionAction.ShowPendingChallenge).challenge.id)
    }

    @Test
    fun pausedValidSession_resumesSession() {
        val session = sessionManager.startSession("com.monitored", "Work", durationMinutes = 5)
        val paused = sessionManager.pause(session)

        val action = coordinator.decide(
            event = event("com.monitored"),
            monitoredPackages = setOf("com.monitored"),
            sessionForPackage = paused,
            unresolvedChallenge = null,
        )
        assertTrue(action is InterventionAction.ResumeSession)
    }

    @Test
    fun noSession_showsIntentionPrompt() {
        val action = coordinator.decide(
            event = event("com.monitored"),
            monitoredPackages = setOf("com.monitored"),
            sessionForPackage = null,
            unresolvedChallenge = null,
        )
        assertEquals(InterventionAction.ShowIntentionPrompt("com.monitored"), action)
    }
}
