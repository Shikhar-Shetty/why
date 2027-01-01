package com.why.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MonitoredAppEntity::class,
        AppSettingsEntity::class,
        ActiveSessionEntity::class,
        EscalationStateEntity::class,
        PendingChallengeEntity::class,
        RecentChallengeEntity::class,
        ReasonLogEntity::class,
        AppOpenEntity::class,
        TimeWindowEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class WhyDatabase : RoomDatabase() {
    abstract fun monitoredAppDao(): MonitoredAppDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun activeSessionDao(): ActiveSessionDao
    abstract fun escalationStateDao(): EscalationStateDao
    abstract fun pendingChallengeDao(): PendingChallengeDao
    abstract fun recentChallengeDao(): RecentChallengeDao
    abstract fun reasonLogDao(): ReasonLogDao
    abstract fun appOpenDao(): AppOpenDao
    abstract fun timeWindowDao(): TimeWindowDao

    companion object {
        const val DATABASE_NAME = "why.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `monitored_apps` (
                        `package_name` TEXT NOT NULL,
                        `display_name` TEXT NOT NULL,
                        `is_enabled` INTEGER NOT NULL,
                        `added_at_millis` INTEGER NOT NULL,
                        PRIMARY KEY(`package_name`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_settings` (
                        `id` INTEGER NOT NULL,
                        `inactivity_reset_minutes` INTEGER NOT NULL,
                        `is_dark_theme` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `active_sessions` (
                        `package_name` TEXT NOT NULL,
                        `id` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `duration_millis` INTEGER NOT NULL,
                        `remaining_millis` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `last_resumed_monotonic_millis` INTEGER,
                        `last_updated_wall_millis` INTEGER NOT NULL,
                        PRIMARY KEY(`package_name`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `escalation_states` (
                        `package_name` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `last_used_wall_millis` INTEGER NOT NULL,
                        `last_completed_challenge_id` TEXT,
                        PRIMARY KEY(`package_name`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_challenges` (
                        `package_name` TEXT NOT NULL,
                        `id` TEXT NOT NULL,
                        `session_id` TEXT NOT NULL,
                        `provider_id` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `prompt` TEXT NOT NULL,
                        `hint` TEXT,
                        `expected_answer` TEXT NOT NULL,
                        `metadata_encoded` TEXT NOT NULL,
                        `created_at_wall_millis` INTEGER NOT NULL,
                        `is_resolved` INTEGER NOT NULL,
                        PRIMARY KEY(`package_name`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recent_challenges` (
                        `package_name` TEXT NOT NULL,
                        `challenge_id` TEXT NOT NULL,
                        `shown_at_wall_millis` INTEGER NOT NULL,
                        PRIMARY KEY(`package_name`, `challenge_id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reason_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `package_name` TEXT NOT NULL,
                        `app_display_name` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `duration_minutes` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `created_at_wall_millis` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `escalation_states` ADD COLUMN `cycle_started_wall_millis` INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `why_entries`")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_opens` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `package_name` TEXT NOT NULL,
                        `app_display_name` TEXT NOT NULL,
                        `date_key` TEXT NOT NULL,
                        `opened_at_wall_millis` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_app_opens_package_name_date_key` ON `app_opens` (`package_name`, `date_key`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_app_opens_opened_at_wall_millis` ON `app_opens` (`opened_at_wall_millis`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `time_windows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `start_minute_of_day` INTEGER NOT NULL,
                        `end_minute_of_day` INTEGER NOT NULL,
                        `max_opens` INTEGER NOT NULL,
                        `max_duration_minutes` INTEGER NOT NULL,
                        `is_enabled` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
