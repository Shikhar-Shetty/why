package com.why.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.EscalationState
import com.why.app.domain.model.MonitoredApp
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.ReasonLogType
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.SessionStatus
import com.why.app.domain.model.TimeWindow
import java.net.URLDecoder
import java.net.URLEncoder

@Entity(tableName = "monitored_apps")
data class MonitoredAppEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean,
    @ColumnInfo(name = "added_at_millis")
    val addedAtMillis: Long,
) {
    fun toDomain(): MonitoredApp = MonitoredApp(
        packageName = packageName,
        displayName = displayName,
        isEnabled = isEnabled,
        addedAtMillis = addedAtMillis,
    )
}

fun MonitoredApp.toEntity(): MonitoredAppEntity = MonitoredAppEntity(
    packageName = packageName,
    displayName = displayName,
    isEnabled = isEnabled,
    addedAtMillis = addedAtMillis,
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    @ColumnInfo(name = "inactivity_reset_minutes")
    val inactivityResetMinutes: Int = AppSettings.DEFAULT_INACTIVITY_RESET_MINUTES,
    @ColumnInfo(name = "is_dark_theme")
    val isDarkTheme: Boolean = true,
) {
    fun toDomain(): AppSettings = AppSettings(
        inactivityResetMinutes = inactivityResetMinutes.coerceIn(
            AppSettings.MIN_INACTIVITY_RESET_MINUTES,
            AppSettings.MAX_INACTIVITY_RESET_MINUTES,
        ),
        isDarkTheme = isDarkTheme,
    )

    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(tableName = "active_sessions")
data class ActiveSessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,
    val id: String,
    val reason: String,
    @ColumnInfo(name = "duration_millis")
    val durationMillis: Long,
    @ColumnInfo(name = "remaining_millis")
    val remainingMillis: Long,
    val status: String,
    @ColumnInfo(name = "last_resumed_monotonic_millis")
    val lastResumedMonotonicMillis: Long?,
    @ColumnInfo(name = "last_updated_wall_millis")
    val lastUpdatedWallMillis: Long,
) {
    fun toDomain(): SessionState = SessionState(
        id = id,
        packageName = packageName,
        reason = reason,
        durationMillis = durationMillis,
        remainingMillis = remainingMillis,
        status = runCatching { SessionStatus.valueOf(status) }.getOrDefault(SessionStatus.EXPIRED),
        lastResumedMonotonicMillis = lastResumedMonotonicMillis,
        lastUpdatedWallMillis = lastUpdatedWallMillis,
    )
}

fun SessionState.toEntity(): ActiveSessionEntity = ActiveSessionEntity(
    packageName = packageName,
    id = id,
    reason = reason,
    durationMillis = durationMillis,
    remainingMillis = remainingMillis,
    status = status.name,
    lastResumedMonotonicMillis = lastResumedMonotonicMillis,
    lastUpdatedWallMillis = lastUpdatedWallMillis,
)

@Entity(tableName = "escalation_states")
data class EscalationStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,
    val level: Int,
    @ColumnInfo(name = "last_used_wall_millis")
    val lastUsedWallMillis: Long,
    @ColumnInfo(name = "last_completed_challenge_id")
    val lastCompletedChallengeId: String?,
    @ColumnInfo(name = "cycle_started_wall_millis")
    val cycleStartedWallMillis: Long = 0L,
) {
    fun toDomain(): EscalationState = EscalationState(
        packageName = packageName,
        level = level.coerceIn(EscalationState.MIN_LEVEL, EscalationState.MAX_LEVEL),
        lastUsedWallMillis = lastUsedWallMillis,
        lastCompletedChallengeId = lastCompletedChallengeId,
        cycleStartedWallMillis = cycleStartedWallMillis,
    )
}

fun EscalationState.toEntity(): EscalationStateEntity = EscalationStateEntity(
    packageName = packageName,
    level = level,
    lastUsedWallMillis = lastUsedWallMillis,
    lastCompletedChallengeId = lastCompletedChallengeId,
    cycleStartedWallMillis = cycleStartedWallMillis,
)

@Entity(tableName = "pending_challenges")
data class PendingChallengeEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,
    val id: String,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "provider_id")
    val providerId: String,
    val level: Int,
    val prompt: String,
    val hint: String?,
    @ColumnInfo(name = "expected_answer")
    val expectedAnswer: String,
    @ColumnInfo(name = "metadata_encoded")
    val metadataEncoded: String,
    @ColumnInfo(name = "created_at_wall_millis")
    val createdAtWallMillis: Long,
    @ColumnInfo(name = "is_resolved")
    val isResolved: Boolean,
) {
    fun toDomain(): PendingChallenge = PendingChallenge(
        id = id,
        packageName = packageName,
        sessionId = sessionId,
        providerId = providerId,
        level = level,
        prompt = prompt,
        hint = hint,
        expectedAnswer = expectedAnswer,
        metadata = decodeMetadata(metadataEncoded),
        createdAtWallMillis = createdAtWallMillis,
        isResolved = isResolved,
    )
}

fun PendingChallenge.toEntity(): PendingChallengeEntity = PendingChallengeEntity(
    packageName = packageName,
    id = id,
    sessionId = sessionId,
    providerId = providerId,
    level = level,
    prompt = prompt,
    hint = hint,
    expectedAnswer = expectedAnswer,
    metadataEncoded = encodeMetadata(metadata),
    createdAtWallMillis = createdAtWallMillis,
    isResolved = isResolved,
)

@Entity(
    tableName = "recent_challenges",
    primaryKeys = ["package_name", "challenge_id"],
)
data class RecentChallengeEntity(
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "challenge_id")
    val challengeId: String,
    @ColumnInfo(name = "shown_at_wall_millis")
    val shownAtWallMillis: Long,
)

@Entity(tableName = "reason_logs")
data class ReasonLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "app_display_name")
    val appDisplayName: String,
    val reason: String,
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int,
    val type: String,
    @ColumnInfo(name = "created_at_wall_millis")
    val createdAtWallMillis: Long,
) {
    fun toDomain(): ReasonLogEntry = ReasonLogEntry(
        id = id,
        packageName = packageName,
        appDisplayName = appDisplayName,
        reason = reason,
        durationMinutes = durationMinutes,
        type = runCatching { ReasonLogType.valueOf(type) }.getOrDefault(ReasonLogType.INITIAL),
        createdAtWallMillis = createdAtWallMillis,
    )
}

fun ReasonLogEntry.toEntity(): ReasonLogEntity = ReasonLogEntity(
    id = id,
    packageName = packageName,
    appDisplayName = appDisplayName,
    reason = reason,
    durationMinutes = durationMinutes,
    type = type.name,
    createdAtWallMillis = createdAtWallMillis,
)

@Entity(
    tableName = "app_opens",
    indices = [
        Index(value = ["package_name", "date_key"]),
        Index(value = ["opened_at_wall_millis"]),
    ],
)
data class AppOpenEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "app_display_name")
    val appDisplayName: String,
    @ColumnInfo(name = "date_key")
    val dateKey: String,
    @ColumnInfo(name = "opened_at_wall_millis")
    val openedAtWallMillis: Long,
)

@Entity(tableName = "time_windows")
data class TimeWindowEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String,
    @ColumnInfo(name = "start_minute_of_day")
    val startMinuteOfDay: Int,
    @ColumnInfo(name = "end_minute_of_day")
    val endMinuteOfDay: Int,
    @ColumnInfo(name = "max_opens")
    val maxOpens: Int,
    @ColumnInfo(name = "max_duration_minutes")
    val maxDurationMinutes: Int,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean,
) {
    fun toDomain(): TimeWindow = TimeWindow(
        id = id,
        label = label,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        maxOpens = maxOpens,
        maxDurationMinutes = maxDurationMinutes,
        isEnabled = isEnabled,
    )
}

fun TimeWindow.toEntity(): TimeWindowEntity = TimeWindowEntity(
    id = id,
    label = label,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    maxOpens = maxOpens,
    maxDurationMinutes = maxDurationMinutes,
    isEnabled = isEnabled,
)

private fun encodeMetadata(map: Map<String, String>): String {
    if (map.isEmpty()) return ""
    return map.entries.joinToString("&") { (k, v) ->
        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
    }
}

private fun decodeMetadata(encoded: String): Map<String, String> {
    if (encoded.isBlank()) return emptyMap()
    return encoded.split("&").mapNotNull { pair ->
        val idx = pair.indexOf('=')
        if (idx <= 0) return@mapNotNull null
        val key = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
        val value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
        key to value
    }.toMap()
}
