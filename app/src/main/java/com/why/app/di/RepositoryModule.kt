package com.why.app.di

import com.why.app.data.repository.AppOpenRepositoryImpl
import com.why.app.data.repository.EscalationRepositoryImpl
import com.why.app.data.repository.MonitoredAppRepositoryImpl
import com.why.app.data.repository.PendingChallengeRepositoryImpl
import com.why.app.data.repository.ReasonLogRepositoryImpl
import com.why.app.data.repository.RecentChallengeRepositoryImpl
import com.why.app.data.repository.SessionRepositoryImpl
import com.why.app.data.repository.SettingsRepositoryImpl
import com.why.app.data.repository.TimeWindowRepositoryImpl
import com.why.app.domain.repository.AppOpenRepository
import com.why.app.domain.repository.EscalationRepository
import com.why.app.domain.repository.MonitoredAppRepository
import com.why.app.domain.repository.PendingChallengeRepository
import com.why.app.domain.repository.ReasonLogRepository
import com.why.app.domain.repository.RecentChallengeRepository
import com.why.app.domain.repository.SessionRepository
import com.why.app.domain.repository.SettingsRepository
import com.why.app.domain.repository.TimeWindowRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMonitoredAppRepository(impl: MonitoredAppRepositoryImpl): MonitoredAppRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    @Singleton
    abstract fun bindEscalationRepository(impl: EscalationRepositoryImpl): EscalationRepository

    @Binds
    @Singleton
    abstract fun bindPendingChallengeRepository(impl: PendingChallengeRepositoryImpl): PendingChallengeRepository

    @Binds
    @Singleton
    abstract fun bindRecentChallengeRepository(impl: RecentChallengeRepositoryImpl): RecentChallengeRepository

    @Binds
    @Singleton
    abstract fun bindReasonLogRepository(impl: ReasonLogRepositoryImpl): ReasonLogRepository

    @Binds
    @Singleton
    abstract fun bindAppOpenRepository(impl: AppOpenRepositoryImpl): AppOpenRepository

    @Binds
    @Singleton
    abstract fun bindTimeWindowRepository(impl: TimeWindowRepositoryImpl): TimeWindowRepository
}
