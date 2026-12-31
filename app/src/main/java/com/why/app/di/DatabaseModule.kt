package com.why.app.di

import android.content.Context
import androidx.room.Room
import com.why.app.data.local.ActiveSessionDao
import com.why.app.data.local.AppSettingsDao
import com.why.app.data.local.EscalationStateDao
import com.why.app.data.local.MonitoredAppDao
import com.why.app.data.local.PendingChallengeDao
import com.why.app.data.local.ReasonLogDao
import com.why.app.data.local.RecentChallengeDao
import com.why.app.data.local.WhyDatabase
import com.why.app.data.local.WhyEntryDao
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
        )
        .build()

    @Provides
    fun provideWhyEntryDao(database: WhyDatabase): WhyEntryDao =
        database.whyEntryDao()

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
}
