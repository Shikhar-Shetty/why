package com.why.app.domain.policy

import com.why.app.domain.model.TimeWindow
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class TimeWindowPolicy {

    fun isActiveAt(window: TimeWindow, minuteOfDay: Int): Boolean {
        if (!window.isEnabled) return false
        val start = window.startMinuteOfDay
        val end = window.endMinuteOfDay
        if (start == end) return true
        return if (start < end) {
            minuteOfDay in start until end
        } else {
            minuteOfDay >= start || minuteOfDay < end
        }
    }

    fun activeWindowFor(
        windows: List<TimeWindow>,
        nowWallMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): TimeWindow? {
        val localTime = Instant.ofEpochMilli(nowWallMillis).atZone(zoneId).toLocalTime()
        val minuteOfDay = localTime.hour * 60 + localTime.minute
        return windows
            .filter { isActiveAt(it, minuteOfDay) }
            .minWithOrNull(
                compareBy<TimeWindow> { it.maxOpens }
                    .thenBy { it.maxDurationMinutes }
                    .thenBy { it.id },
            )
    }

    fun windowStartWallMillis(
        window: TimeWindow,
        nowWallMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val nowZoned = Instant.ofEpochMilli(nowWallMillis).atZone(zoneId)
        val minuteOfDay = nowZoned.hour * 60 + nowZoned.minute
        val startHour = window.startMinuteOfDay / 60
        val startMinute = window.startMinuteOfDay % 60
        val startTime = LocalTime.of(startHour, startMinute)

        val startDate: LocalDate = if (window.startMinuteOfDay <= window.endMinuteOfDay || minuteOfDay >= window.startMinuteOfDay) {
            nowZoned.toLocalDate()
        } else {
            nowZoned.toLocalDate().minusDays(1)
        }
        return ZonedDateTime.of(startDate, startTime, zoneId).toInstant().toEpochMilli()
    }

    fun dateKeyFor(
        wallMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(wallMillis)
        .atZone(zoneId)
        .toLocalDate()
        .format(DATE_KEY_FORMATTER)

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = ((minuteOfDay % TimeWindow.MINUTES_PER_DAY) + TimeWindow.MINUTES_PER_DAY) % TimeWindow.MINUTES_PER_DAY
        val hour = clamped / 60
        val minute = clamped % 60
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    fun formatRange(window: TimeWindow): String =
        "${formatMinuteOfDay(window.startMinuteOfDay)} – ${formatMinuteOfDay(window.endMinuteOfDay)}"

    companion object {
        private val DATE_KEY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    }
}
