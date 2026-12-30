package com.why.app.domain.model

/**
 * Pure domain model representing a single note/entry stored by Why.
 * Kept free of Room or Android framework annotations to preserve clean layer separation.
 */
data class WhyEntry(
    val id: Long = 0L,
    val title: String,
    val createdAtMillis: Long,
    val isArchived: Boolean = false,
)
