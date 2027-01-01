package com.why.app.di

import android.content.Context
import androidx.room.Room
import com.why.app.data.local.ActiveSessionDao
import com.why.app.data.local.AppOpenDao
import com.why.app.data.local.AppSettingsDao
import com.why.app.data.local.EscalationStateDao
import com.why.app.data.local.MonitoredAppDao
import com.why.app.data.local.PendingChallengeDao
import com.why.app.data.local.ReasonLogDao
import com.why.app.data.local.RecentChallengeDao
import com.why.app.data.local.TimeWindowDao
import com.why.app.data.local.WhyDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideWhyDatabase(
        @ApplicationContext context: Context,
    ): WhyDatabase = Room.databaseBuilder(
        context,
        WhyDatabase::class.java,
        WhyDatabase.DATABASE_NAME,
    )
        .addMigrations(
            WhyDatabase.MIGRATION_1_2,
            WhyDatabase.MIGRATION_2_3,
            WhyDatabase.MIGRATION_3_4,
            WhyDatabase.MIGRATION_4_5,
            WhyDatabase.MIGRATION_5_6,
        )
        .build()

    @Provides
    fun provideMonitoredAppDao(database: WhyDatabase): MonitoredAppDao =
        database.monitoredAppDao()

    @Provides
    fun provideAppSettingsDao(database: WhyDatabase): AppSettingsDao =
        database.appSettingsDao()

    @Provides
    fun provideActiveSessionDao(database: WhyDatabase): ActiveSessionDao =
        database.activeSessionDao()

    @Provides
    fun provideEscalationStateDao(database: WhyDatabase): EscalationStateDao =
        database.escalationStateDao()

    @Provides
    fun providePendingChallengeDao(database: WhyDatabase): PendingChallengeDao =
        database.pendingChallengeDao()

    @Provides
    fun provideRecentChallengeDao(database: WhyDatabase): RecentChallengeDao =
        database.recentChallengeDao()

    @Provides
    fun provideReasonLogDao(database: WhyDatabase): ReasonLogDao =
        database.reasonLogDao()

    @Provides
    fun provideAppOpenDao(database: WhyDatabase): AppOpenDao =
        database.appOpenDao()

    @Provides
    fun provideTimeWindowDao(database: WhyDatabase): TimeWindowDao =
        database.timeWindowDao()
}
