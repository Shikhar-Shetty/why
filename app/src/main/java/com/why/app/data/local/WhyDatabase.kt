package com.why.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [WhyEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class WhyDatabase : RoomDatabase() {
    abstract fun whyEntryDao(): WhyEntryDao

    companion object {
        const val DATABASE_NAME = "why.db"
    }
}
