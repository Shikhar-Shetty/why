package com.why.app.di

import android.os.SystemClock
import com.why.app.domain.challenge.ChallengeEngine
import com.why.app.domain.clock.MonotonicClock
import com.why.app.domain.clock.WallClock
import com.why.app.domain.coordinator.InterventionCoordinator
import com.why.app.domain.policy.EscalationPolicy
import com.why.app.domain.policy.TimeWindowPolicy
import com.why.app.domain.session.SessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    @Provides
    @Singleton
    fun provideMonotonicClock(): MonotonicClock = object : MonotonicClock {
        override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
    }

    @Provides
    @Singleton
    fun provideWallClock(): WallClock = object : WallClock {
        override fun currentTimeMillis(): Long = System.currentTimeMillis()
    }

    @Provides
    @Singleton
    fun provideEscalationPolicy(wallClock: WallClock): EscalationPolicy =
        EscalationPolicy(wallClock)

    @Provides
    @Singleton
    fun provideTimeWindowPolicy(): TimeWindowPolicy =
        TimeWindowPolicy()

    @Provides
    @Singleton
    fun provideSessionManager(
        monotonicClock: MonotonicClock,
        wallClock: WallClock,
    ): SessionManager = SessionManager(monotonicClock, wallClock)

    @Provides
    @Singleton
    fun provideInterventionCoordinator(
        sessionManager: SessionManager,
    ): InterventionCoordinator = InterventionCoordinator(sessionManager)

    @Provides
    @Singleton
    fun provideChallengeEngine(): ChallengeEngine = ChallengeEngine.default()
}
