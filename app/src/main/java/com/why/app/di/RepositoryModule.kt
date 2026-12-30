package com.why.app.di

import com.why.app.data.repository.WhyEntryRepositoryImpl
import com.why.app.domain.repository.WhyEntryRepository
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
    abstract fun bindWhyEntryRepository(
        impl: WhyEntryRepositoryImpl,
    ): WhyEntryRepository
}
