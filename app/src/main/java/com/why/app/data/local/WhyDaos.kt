package com.why.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoredAppDao {
    @Query("SELECT * FROM monitored_apps ORDER BY display_name ASC")
    fun observeAll(): Flow<List<MonitoredAppEntity>>

    @Query("SELECT package_name FROM monitored_apps WHERE is_enabled = 1")
    fun observeEnabledPackageNames(): Flow<List<String>>

    @Query("SELECT * FROM monitored_apps WHERE package_name = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): MonitoredAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonitoredAppEntity)

    @Query("UPDATE monitored_apps SET is_enabled = :enabled WHERE package_name = :packageName")
    suspend fun setEnabled(packageName: String, enabled: Boolean)

    @Query("DELETE FROM monitored_apps WHERE package_name = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppSettingsEntity)
}

@Dao
interface ActiveSessionDao {
    @Query("SELECT * FROM active_sessions WHERE status IN ('ACTIVE', 'PAUSED') ORDER BY last_updated_wall_millis DESC LIMIT 1")
    fun observeLatestActiveOrPaused(): Flow<ActiveSessionEntity?>

    @Query("SELECT * FROM active_sessions WHERE status IN ('ACTIVE', 'PAUSED') ORDER BY last_updated_wall_millis DESC LIMIT 1")
    suspend fun getLatestActiveOrPaused(): ActiveSessionEntity?

    @Query("SELECT * FROM active_sessions WHERE package_name = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): ActiveSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ActiveSessionEntity)

    @Query("DELETE FROM active_sessions WHERE package_name = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM active_sessions")
    suspend fun clearAll()
}

@Dao
interface EscalationStateDao {
    @Query("SELECT * FROM escalation_states")
    fun observeAll(): Flow<List<EscalationStateEntity>>

    @Query("SELECT * FROM escalation_states WHERE package_name = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): EscalationStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EscalationStateEntity)
}

@Dao
interface PendingChallengeDao {
    @Query("SELECT * FROM pending_challenges WHERE is_resolved = 0 ORDER BY created_at_wall_millis DESC")
    fun observeUnresolved(): Flow<List<PendingChallengeEntity>>

    @Query("SELECT * FROM pending_challenges WHERE package_name = :packageName AND is_resolved = 0 LIMIT 1")
    suspend fun getUnresolvedByPackage(packageName: String): PendingChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PendingChallengeEntity)

    @Query("UPDATE pending_challenges SET is_resolved = 1 WHERE id = :challengeId")
    suspend fun markResolved(challengeId: String)

    @Query("DELETE FROM pending_challenges WHERE package_name = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface RecentChallengeDao {
    @Query("SELECT challenge_id FROM recent_challenges WHERE package_name = :packageName ORDER BY shown_at_wall_millis DESC LIMIT :limit")
    suspend fun getRecentIds(packageName: String, limit: Int): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentChallengeEntity)
}

@Dao
interface ReasonLogDao {
    @Query("SELECT * FROM reason_logs ORDER BY created_at_wall_millis DESC")
    fun observeAll(): Flow<List<ReasonLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReasonLogEntity): Long

    @Query("DELETE FROM reason_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reason_logs")
    suspend fun clearAll()
}

data class DailyAppOpenCountRow(
    val package_name: String,
    val app_display_name: String,
    val open_count: Int,
)

@Dao
interface AppOpenDao {
    @Query(
        """
        SELECT package_name, MAX(app_display_name) AS app_display_name, COUNT(*) AS open_count
        FROM app_opens
        WHERE date_key = :dateKey
        GROUP BY package_name
        ORDER BY open_count DESC, app_display_name ASC
        """,
    )
    fun observeDailyStats(dateKey: String): Flow<List<DailyAppOpenCountRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AppOpenEntity): Long

    @Query(
        """
        SELECT COUNT(*) FROM app_opens
        WHERE package_name = :packageName AND opened_at_wall_millis >= :sinceWallMillis
        """,
    )
    suspend fun countOpensSince(packageName: String, sinceWallMillis: Long): Int
}

@Dao
interface TimeWindowDao {
    @Query("SELECT * FROM time_windows ORDER BY start_minute_of_day ASC, id ASC")
    fun observeAll(): Flow<List<TimeWindowEntity>>

    @Query("SELECT * FROM time_windows WHERE is_enabled = 1")
    suspend fun getEnabled(): List<TimeWindowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TimeWindowEntity): Long

    @Query("UPDATE time_windows SET is_enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM time_windows WHERE id = :id")
    suspend fun deleteById(id: Long)
}
