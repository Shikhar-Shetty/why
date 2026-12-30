package com.why.app.domain.repository

import com.why.app.domain.model.WhyEntry
import kotlinx.coroutines.flow.Flow

interface WhyEntryRepository {
    fun observeEntries(): Flow<List<WhyEntry>>
    suspend fun addEntry(title: String): Long
    suspend fun setArchived(id: Long, archived: Boolean)
    suspend fun deleteEntry(id: Long)
}
