package com.why.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.why.app.domain.model.WhyEntry

@Entity(tableName = "why_entries")
data class WhyEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
)

fun WhyEntryEntity.toDomain(): WhyEntry = WhyEntry(
    id = id,
    title = title,
    createdAtMillis = createdAtMillis,
    isArchived = isArchived,
)

fun WhyEntry.toEntity(): WhyEntryEntity = WhyEntryEntity(
    id = id,
    title = title,
    createdAtMillis = createdAtMillis,
    isArchived = isArchived,
)
