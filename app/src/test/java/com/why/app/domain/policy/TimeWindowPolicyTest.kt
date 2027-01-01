package com.why.app.domain.policy

import com.why.app.domain.model.TimeWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class TimeWindowPolicyTest {

    private val policy = TimeWindowPolicy()
    private val utc = ZoneOffset.UTC

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).toInstant(utc).toEpochMilli()

    @Test
    fun isActiveAt_handlesSameDayWindow() {
        val window = TimeWindow(
            id = 1,
            label = "Work",
            startMinuteOfDay = 11 * 60,
            endMinuteOfDay = 14 * 60,
        )
        assertFalse(policy.isActiveAt(window, 10 * 60 + 59))
        assertTrue(policy.isActiveAt(window, 11 * 60))
        assertTrue(policy.isActiveAt(window, 13 * 60 + 59))
        assertFalse(policy.isActiveAt(window, 14 * 60))
    }

    @Test
    fun isActiveAt_handlesOvernightWindow() {
        val window = TimeWindow(
            id = 2,
            label = "Night",
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 6 * 60,
        )
        assertFalse(policy.isActiveAt(window, 21 * 60 + 59))
        assertTrue(policy.isActiveAt(window, 22 * 60))
        assertTrue(policy.isActiveAt(window, 0))
        assertTrue(policy.isActiveAt(window, 5 * 60 + 59))
        assertFalse(policy.isActiveAt(window, 6 * 60))
    }

    @Test
    fun isActiveAt_returnsFalseWhenDisabled() {
        val window = TimeWindow(
            id = 3,
            label = "Disabled",
            startMinuteOfDay = 0,
            endMinuteOfDay = 23 * 60,
            isEnabled = false,
        )
        assertFalse(policy.isActiveAt(window, 12 * 60))
    }

    @Test
    fun activeWindowFor_selectsStrictestOverlappingWindow() {
        val loose = TimeWindow(
            id = 1,
            label = "Afternoon",
            startMinuteOfDay = 12 * 60,
            endMinuteOfDay = 18 * 60,
            maxOpens = 3,
            maxDurationMinutes = 5,
        )
        val strict = TimeWindow(
            id = 2,
            label = "Focus",
            startMinuteOfDay = 13 * 60,
            endMinuteOfDay = 15 * 60,
            maxOpens = 1,
            maxDurationMinutes = 1,
        )
        val active = policy.activeWindowFor(
            windows = listOf(loose, strict),
            nowWallMillis = millis(2027, 1, 1, 14, 0),
            zoneId = utc,
        )
        assertNotNull(active)
        assertEquals(strict.id, active!!.id)

        val outside = policy.activeWindowFor(
            windows = listOf(loose, strict),
            nowWallMillis = millis(2027, 1, 1, 19, 0),
            zoneId = utc,
        )
        assertNull(outside)
    }

    @Test
    fun windowStartWallMillis_usesPreviousDateAfterMidnightForOvernightWindow() {
        val overnight = TimeWindow(
            id = 4,
            label = "Overnight",
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 6 * 60,
        )
        val startMillis = policy.windowStartWallMillis(
            window = overnight,
            nowWallMillis = millis(2027, 1, 2, 2, 30),
            zoneId = utc,
        )
        assertEquals(millis(2027, 1, 1, 22, 0), startMillis)
    }

    @Test
    fun formatRange_formats24HourTimes() {
        val window = TimeWindow(
            id = 5,
            label = "Lunch",
            startMinuteOfDay = 12 * 60,
            endMinuteOfDay = 15 * 60 + 5,
        )
        assertEquals("12:00 – 15:05", policy.formatRange(window))
    }
}
