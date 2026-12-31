package com.why.app.domain.repository

import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.EscalationState
import com.why.app.domain.model.MonitoredApp
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.SessionState
import kotlinx.coroutines.flow.Flow

interface MonitoredAppRepository {
    fun observeAll(): Flow<List<MonitoredApp>>
    fun observeEnabledPackageNames(): Flow<Set<String>>
    suspend fun getByPackage(packageName: String): MonitoredApp?
    suspend fun upsert(app: MonitoredApp)
    suspend fun setEnabled(packageName: String, enabled: Boolean)
    suspend fun remove(packageName: String)
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun updateInactivityResetMinutes(minutes: Int)
    suspend fun updateDarkTheme(isDark: Boolean)
}

interface SessionRepository {
    fun observeActiveSession(): Flow<SessionState?>
    suspend fun getSessionForPackage(packageName: String): SessionState?
    suspend fun getLatestActiveOrPaused(): SessionState?
    suspend fun save(session: SessionState)
    suspend fun deleteForPackage(packageName: String)
    suspend fun clearAll()
}

interface EscalationRepository {
    fun observeAll(): Flow<List<EscalationState>>
    suspend fun getForPackage(packageName: String): EscalationState?
    suspend fun save(state: EscalationState)
}

interface PendingChallengeRepository {
    fun observeUnresolved(): Flow<List<PendingChallenge>>
    suspend fun getUnresolvedForPackage(packageName: String): PendingChallenge?
    suspend fun save(challenge: PendingChallenge)
    suspend fun markResolved(challengeId: String)
    suspend fun deleteForPackage(packageName: String)
}

interface RecentChallengeRepository {
    suspend fun getRecentIds(packageName: String, limit: Int): List<String>
    suspend fun recordShown(packageName: String, challengeId: String, timestampWallMillis: Long)
}

interface ReasonLogRepository {
    fun observeAll(): Flow<List<ReasonLogEntry>>
    suspend fun record(entry: ReasonLogEntry): Long
    suspend fun deleteById(id: Long)
    suspend fun clearAll()
}
