package com.why.app.data.repository

import com.why.app.data.local.WhyEntryDao
import com.why.app.data.local.WhyEntryEntity
import com.why.app.data.local.toDomain
import com.why.app.domain.model.WhyEntry
import com.why.app.domain.repository.WhyEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhyEntryRepositoryImpl @Inject constructor(
    private val dao: WhyEntryDao,
) : WhyEntryRepository {

    override fun observeEntries(): Flow<List<WhyEntry>> =
        dao.observeAll().map { entities -> entities.map(WhyEntryEntity::toDomain) }

    override suspend fun addEntry(title: String): Long {
        val cleaned = title.trim()
        require(cleaned.isNotEmpty()) { "Entry title cannot be blank." }
        return dao.insert(
            WhyEntryEntity(
                title = cleaned,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun setArchived(id: Long, archived: Boolean) {
        dao.updateArchived(id = id, archived = archived)
    }

    override suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }
}
