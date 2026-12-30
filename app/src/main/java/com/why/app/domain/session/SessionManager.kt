package com.why.app.domain.session

import com.why.app.domain.clock.MonotonicClock
import com.why.app.domain.clock.WallClock
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.SessionStatus
import java.util.UUID

/**
 * Pure domain state machine for foreground-active session timing.
 *
 * Invariants:
 * - Active session countdown uses [MonotonicClock] exclusively.
 * - Switching away pauses the session and persists remaining milliseconds.
 * - Duplicate or out-of-order events are handled safely without granting extra time.
 * - Expiry is idempotent.
 */
class SessionManager(
    private val monotonicClock: MonotonicClock,
    private val wallClock: WallClock,
) {
    fun startSession(
        packageName: String,
        reason: String,
        durationMinutes: Int,
        nowMonotonicMillis: Long = monotonicClock.elapsedRealtimeMillis(),
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): SessionState {
        require(durationMinutes in SessionState.MIN_DURATION_MINUTES..SessionState.MAX_DURATION_MINUTES) {
            "Duration must be in ${SessionState.MIN_DURATION_MINUTES}..${SessionState.MAX_DURATION_MINUTES} minutes"
        }
        val durationMillis = durationMinutes.toLong() * MILLIS_PER_MINUTE
        return SessionState(
            id = UUID.randomUUID().toString(),
            packageName = packageName,
            reason = reason.trim(),
            durationMillis = durationMillis,
            remainingMillis = durationMillis,
            status = SessionStatus.ACTIVE,
            lastResumedMonotonicMillis = nowMonotonicMillis,
            lastUpdatedWallMillis = nowWallMillis,
        )
    }

    /**
     * Evaluates remaining time for an [ACTIVE] session at [nowMonotonicMillis].
     * Returns an [EXPIRED] snapshot with remainingMillis == 0 if time has elapsed.
     */
    fun tick(
        session: SessionState,
        nowMonotonicMillis: Long = monotonicClock.elapsedRealtimeMillis(),
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): SessionState {
        if (session.status != SessionStatus.ACTIVE) {
            return session
        }
        val resumedAt = session.lastResumedMonotonicMillis ?: nowMonotonicMillis
        val elapsed = (nowMonotonicMillis - resumedAt).coerceAtLeast(0L)
        val remaining = (session.remainingMillis - elapsed).coerceAtLeast(0L)

        return if (remaining == 0L) {
            session.copy(
                remainingMillis = 0L,
                status = SessionStatus.EXPIRED,
                lastResumedMonotonicMillis = null,
                lastUpdatedWallMillis = nowWallMillis,
            )
        } else {
            session.copy(
                remainingMillis = remaining,
                lastResumedMonotonicMillis = maxOf(resumedAt, nowMonotonicMillis),
                lastUpdatedWallMillis = nowWallMillis,
            )
        }
    }

    /**
     * Pauses an active session when its app leaves the foreground.
     * Calling pause on an already paused or expired session is a safe no-op.
     */
    fun pause(
        session: SessionState,
        nowMonotonicMillis: Long = monotonicClock.elapsedRealtimeMillis(),
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): SessionState {
        if (session.status != SessionStatus.ACTIVE) {
            return session
        }
        val ticked = tick(session, nowMonotonicMillis, nowWallMillis)
        if (ticked.status == SessionStatus.EXPIRED) {
            return ticked
        }
        return ticked.copy(
            status = SessionStatus.PAUSED,
            lastResumedMonotonicMillis = null,
            lastUpdatedWallMillis = nowWallMillis,
        )
    }

    /**
     * Resumes a paused session when its app returns to the foreground.
     * Never resumes an expired session or grants additional time.
     * Calling resume on an already active session ticks safely without resetting remaining time.
     */
    fun resume(
        session: SessionState,
        nowMonotonicMillis: Long = monotonicClock.elapsedRealtimeMillis(),
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): SessionState {
        return when (session.status) {
            SessionStatus.EXPIRED -> session
            SessionStatus.ACTIVE -> tick(session, nowMonotonicMillis, nowWallMillis)
            SessionStatus.PAUSED -> {
                if (session.remainingMillis <= 0L) {
                    session.copy(
                        remainingMillis = 0L,
                        status = SessionStatus.EXPIRED,
                        lastResumedMonotonicMillis = null,
                        lastUpdatedWallMillis = nowWallMillis,
                    )
                } else {
                    session.copy(
                        status = SessionStatus.ACTIVE,
                        lastResumedMonotonicMillis = nowMonotonicMillis,
                        lastUpdatedWallMillis = nowWallMillis,
                    )
                }
            }
        }
    }

    /**
     * Recovers a persisted session after process death or service reconnection.
     * If a reboot occurred (monotonic clock < persisted resumedAt), pauses safely using
     * the persisted remainingMillis rather than granting extra time or throwing.
     */
    fun recover(
        persisted: SessionState,
        nowMonotonicMillis: Long = monotonicClock.elapsedRealtimeMillis(),
        nowWallMillis: Long = wallClock.currentTimeMillis(),
    ): SessionState {
        if (persisted.status != SessionStatus.ACTIVE) {
            return persisted
        }
        val resumedAt = persisted.lastResumedMonotonicMillis ?: return persisted.copy(
            status = SessionStatus.PAUSED,
            lastResumedMonotonicMillis = null,
            lastUpdatedWallMillis = nowWallMillis,
        )
        return if (nowMonotonicMillis < resumedAt) {
            // Device likely rebooted and monotonic clock reset to 0.
            persisted.copy(
                status = if (persisted.remainingMillis <= 0L) SessionStatus.EXPIRED else SessionStatus.PAUSED,
                lastResumedMonotonicMillis = null,
                lastUpdatedWallMillis = nowWallMillis,
            )
        } else {
            tick(persisted, nowMonotonicMillis, nowWallMillis)
        }
    }

    companion object {
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
