package com.why.app.domain.clock

/**
 * Monotonic clock for measuring foreground-active session duration.
 * Never affected by wall-clock adjustments (timezone, NTP, manual edits).
 */
interface MonotonicClock {
    fun elapsedRealtimeMillis(): Long
}

/**
 * Wall clock for measuring real elapsed inactivity across reboots and app restarts.
 */
interface WallClock {
    fun currentTimeMillis(): Long
}
