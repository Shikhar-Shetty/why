package com.why.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WhyEntryDao {
    @Query("SELECT * FROM why_entries ORDER BY is_archived ASC, created_at_millis DESC")
    fun observeAll(): Flow<List<WhyEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WhyEntryEntity): Long

    @Query("UPDATE why_entries SET is_archived = :archived WHERE id = :id")
    suspend fun updateArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM why_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
