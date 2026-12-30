package com.why.app.ui.home

import com.why.app.domain.model.WhyEntry

data class HomeUiState(
    val entries: List<WhyEntry> = emptyList(),
    val isDarkTheme: Boolean = true,
    val draftTitle: String = "",
    val isAddDialogOpen: Boolean = false,
)
