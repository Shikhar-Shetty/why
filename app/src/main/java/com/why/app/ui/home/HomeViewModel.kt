package com.why.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.why.app.domain.repository.WhyEntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: WhyEntryRepository,
) : ViewModel() {

    private val isDarkTheme = MutableStateFlow(true)
    private val draftTitle = MutableStateFlow("")
    private val isAddDialogOpen = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeEntries(),
        isDarkTheme,
        draftTitle,
        isAddDialogOpen,
    ) { entries, dark, draft, dialogOpen ->
        HomeUiState(
            entries = entries,
            isDarkTheme = dark,
            draftTitle = draft,
            isAddDialogOpen = dialogOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

    fun toggleTheme() {
        isDarkTheme.update { !it }
    }

    fun onDraftTitleChange(value: String) {
        draftTitle.value = value
    }

    fun openAddDialog() {
        isAddDialogOpen.value = true
    }

    fun dismissAddDialog() {
        isAddDialogOpen.value = false
    }

    fun submitDraft() {
        val cleaned = draftTitle.value.trim()
        if (cleaned.isEmpty()) return

        viewModelScope.launch {
            repository.addEntry(cleaned)
            draftTitle.value = ""
            isAddDialogOpen.value = false
        }
    }

    fun toggleArchived(id: Long, currentlyArchived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(id = id, archived = !currentlyArchived)
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteEntry(id)
        }
    }
}
