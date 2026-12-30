package com.why.app.di

import android.content.Context
import androidx.room.Room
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
    ).build()

    @Provides
    fun provideWhyEntryDao(database: WhyDatabase): WhyEntryDao =
        database.whyEntryDao()
}
