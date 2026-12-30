package com.why.app.domain.session

import com.why.app.domain.clock.MonotonicClock
import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionManagerTest {

    private var monoNow = 10_000L
    private var wallNow = 1_000_000L
    private val manager = SessionManager(
        monotonicClock = object : MonotonicClock {
            override fun elapsedRealtimeMillis(): Long = monoNow
        },
        wallClock = object : WallClock {
            override fun currentTimeMillis(): Long = wallNow
        },
    )

    @Test
    fun pauseAndResume_countOnlyForegroundActiveTime() {
        val started = manager.startSession("com.app", "Check DM", durationMinutes = 2)
        assertEquals(120_000L, started.remainingMillis)

        // 30s in foreground
        monoNow += 30_000L
        val paused = manager.pause(started)
        assertEquals(SessionStatus.PAUSED, paused.status)
        assertEquals(90_000L, paused.remainingMillis)
        assertNull(paused.lastResumedMonotonicMillis)

        // 5 minutes away in background — must NOT count down
        monoNow += 300_000L
        val resumed = manager.resume(paused)
        assertEquals(SessionStatus.ACTIVE, resumed.status)
        assertEquals(90_000L, resumed.remainingMillis)

        // 90s more in foreground -> expired
        monoNow += 90_000L
        val expired = manager.tick(resumed)
        assertEquals(SessionStatus.EXPIRED, expired.status)
        assertEquals(0L, expired.remainingMillis)
    }

    @Test
    fun duplicatePauseAndResume_areSafeAndDoNotGrantExtraTime() {
        val started = manager.startSession("com.app", "Quick lookup", durationMinutes = 1)
        monoNow += 15_000L

        val firstResume = manager.resume(started)
        assertEquals(45_000L, firstResume.remainingMillis)

        val firstPause = manager.pause(firstResume)
        val secondPause = manager.pause(firstPause)
        assertEquals(firstPause, secondPause)
    }

    @Test
    fun recover_afterMonotonicReset_pausesSafelyWithoutExtraTime() {
        val active = manager.startSession("com.app", "Read post", durationMinutes = 5)
        // Simulate reboot: monotonic clock resets below persisted resumed timestamp
        monoNow = 500L
        val recovered = manager.recover(active)
        assertEquals(SessionStatus.PAUSED, recovered.status)
        assertEquals(active.remainingMillis, recovered.remainingMillis)
        assertNull(recovered.lastResumedMonotonicMillis)
    }

    @Test
    fun tickAndResume_neverReviveExpiredSession() {
        val started = manager.startSession("com.app", "Check alert", durationMinutes = 1)
        monoNow += 120_000L
        val expired = manager.tick(started)
        assertEquals(SessionStatus.EXPIRED, expired.status)

        val afterResume = manager.resume(expired)
        assertEquals(SessionStatus.EXPIRED, afterResume.status)
        assertEquals(0L, afterResume.remainingMillis)
    }
}
