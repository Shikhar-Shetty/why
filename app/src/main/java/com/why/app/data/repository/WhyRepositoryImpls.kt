package com.why.app.data.repository

import com.why.app.data.local.ActiveSessionDao
import com.why.app.data.local.AppOpenDao
import com.why.app.data.local.AppOpenEntity
import com.why.app.data.local.AppSettingsDao
import com.why.app.data.local.AppSettingsEntity
import com.why.app.data.local.EscalationStateDao
import com.why.app.data.local.MonitoredAppDao
import com.why.app.data.local.PendingChallengeDao
import com.why.app.data.local.ReasonLogDao
import com.why.app.data.local.RecentChallengeDao
import com.why.app.data.local.RecentChallengeEntity
import com.why.app.data.local.TimeWindowDao
import com.why.app.data.local.toEntity
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.DailyAppOpenStat
import com.why.app.domain.model.EscalationState
import com.why.app.domain.model.MonitoredApp
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.ReasonLogEntry
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.TimeWindow
import com.why.app.domain.repository.AppOpenRepository
import com.why.app.domain.repository.EscalationRepository
import com.why.app.domain.repository.MonitoredAppRepository
import com.why.app.domain.repository.PendingChallengeRepository
import com.why.app.domain.repository.ReasonLogRepository
import com.why.app.domain.repository.RecentChallengeRepository
import com.why.app.domain.repository.SessionRepository
import com.why.app.domain.repository.SettingsRepository
import com.why.app.domain.repository.TimeWindowRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MonitoredAppRepositoryImpl @Inject constructor(
    private val dao: MonitoredAppDao,
) : MonitoredAppRepository {
    override fun observeAll(): Flow<List<MonitoredApp>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeEnabledPackageNames(): Flow<Set<String>> =
        dao.observeEnabledPackageNames().map { it.toSet() }

    override suspend fun getByPackage(packageName: String): MonitoredApp? =
        dao.getByPackage(packageName)?.toDomain()

    override suspend fun upsert(app: MonitoredApp) {
        dao.upsert(app.toEntity())
    }

    override suspend fun setEnabled(packageName: String, enabled: Boolean) {
        dao.setEnabled(packageName, enabled)
    }

    override suspend fun remove(packageName: String) {
        dao.deleteByPackage(packageName)
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dao: AppSettingsDao,
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> =
        dao.observeSettings().map { it?.toDomain() ?: AppSettings() }

    override suspend fun getSettings(): AppSettings =
        dao.getSettings()?.toDomain() ?: AppSettings()

    override suspend fun updateInactivityResetMinutes(minutes: Int) {
        val current = getSettings()
        val clamped = minutes.coerceIn(
            AppSettings.MIN_INACTIVITY_RESET_MINUTES,
            AppSettings.MAX_INACTIVITY_RESET_MINUTES,
        )
        dao.upsert(
            AppSettingsEntity(
                inactivityResetMinutes = clamped,
                isDarkTheme = current.isDarkTheme,
            ),
        )
    }

    override suspend fun updateDarkTheme(isDark: Boolean) {
        val current = getSettings()
        dao.upsert(
            AppSettingsEntity(
                inactivityResetMinutes = current.inactivityResetMinutes,
                isDarkTheme = isDark,
            ),
        )
    }
}

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val dao: ActiveSessionDao,
) : SessionRepository {
    override fun observeActiveSession(): Flow<SessionState?> =
        dao.observeLatestActiveOrPaused().map { it?.toDomain() }

    override suspend fun getSessionForPackage(packageName: String): SessionState? =
        dao.getByPackage(packageName)?.toDomain()

    override suspend fun getLatestActiveOrPaused(): SessionState? =
        dao.getLatestActiveOrPaused()?.toDomain()

    override suspend fun save(session: SessionState) {
        dao.upsert(session.toEntity())
    }

    override suspend fun deleteForPackage(packageName: String) {
        dao.deleteByPackage(packageName)
    }

    override suspend fun clearAll() {
        dao.clearAll()
    }
}

@Singleton
class EscalationRepositoryImpl @Inject constructor(
    private val dao: EscalationStateDao,
) : EscalationRepository {
    override fun observeAll(): Flow<List<EscalationState>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getForPackage(packageName: String): EscalationState? =
        dao.getByPackage(packageName)?.toDomain()

    override suspend fun save(state: EscalationState) {
        dao.upsert(state.toEntity())
    }
}

@Singleton
class PendingChallengeRepositoryImpl @Inject constructor(
    private val dao: PendingChallengeDao,
) : PendingChallengeRepository {
    override fun observeUnresolved(): Flow<List<PendingChallenge>> =
        dao.observeUnresolved().map { list -> list.map { it.toDomain() } }

    override suspend fun getUnresolvedForPackage(packageName: String): PendingChallenge? =
        dao.getUnresolvedByPackage(packageName)?.toDomain()

    override suspend fun save(challenge: PendingChallenge) {
        dao.upsert(challenge.toEntity())
    }

    override suspend fun markResolved(challengeId: String) {
        dao.markResolved(challengeId)
    }

    override suspend fun deleteForPackage(packageName: String) {
        dao.deleteByPackage(packageName)
    }
}

@Singleton
class RecentChallengeRepositoryImpl @Inject constructor(
    private val dao: RecentChallengeDao,
) : RecentChallengeRepository {
    override suspend fun getRecentIds(packageName: String, limit: Int): List<String> =
        dao.getRecentIds(packageName, limit)

    override suspend fun recordShown(
        packageName: String,
        challengeId: String,
        timestampWallMillis: Long,
    ) {
        dao.upsert(
            RecentChallengeEntity(
                packageName = packageName,
                challengeId = challengeId,
                shownAtWallMillis = timestampWallMillis,
            ),
        )
    }
}

@Singleton
class ReasonLogRepositoryImpl @Inject constructor(
    private val dao: ReasonLogDao,
) : ReasonLogRepository {
    override fun observeAll(): Flow<List<ReasonLogEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun record(entry: ReasonLogEntry): Long =
        dao.insert(entry.toEntity())

    override suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clearAll() {
        dao.clearAll()
    }
}

@Singleton
class AppOpenRepositoryImpl @Inject constructor(
    private val dao: AppOpenDao,
) : AppOpenRepository {
    override fun observeDailyStats(dateKey: String): Flow<List<DailyAppOpenStat>> =
        dao.observeDailyStats(dateKey).map { rows ->
            rows.map { row ->
                DailyAppOpenStat(
                    packageName = row.package_name,
                    appDisplayName = row.app_display_name,
                    openCount = row.open_count,
                )
            }
        }

    override suspend fun recordOpen(
        packageName: String,
        appDisplayName: String,
        dateKey: String,
        openedAtWallMillis: Long,
    ): Long = dao.insert(
        AppOpenEntity(
            packageName = packageName,
            appDisplayName = appDisplayName,
            dateKey = dateKey,
            openedAtWallMillis = openedAtWallMillis,
        ),
    )

    override suspend fun countOpensSince(packageName: String, sinceWallMillis: Long): Int =
        dao.countOpensSince(packageName, sinceWallMillis)
}

@Singleton
class TimeWindowRepositoryImpl @Inject constructor(
    private val dao: TimeWindowDao,
) : TimeWindowRepository {
    override fun observeAll(): Flow<List<TimeWindow>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getEnabled(): List<TimeWindow> =
        dao.getEnabled().map { it.toDomain() }

    override suspend fun upsert(window: TimeWindow): Long =
        dao.upsert(window.toEntity())

    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        dao.setEnabled(id, enabled)
    }

    override suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }
}
