package com.why.app.ui.home

import com.why.app.domain.model.WhyEntry
import com.why.app.domain.repository.WhyEntryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun toggleTheme_switchesFromDarkToLightAndBack() = runTest {
        val viewModel = HomeViewModel(FakeWhyEntryRepository())
        assertTrue(viewModel.uiState.value.isDarkTheme)

        viewModel.toggleTheme()
        val lightState = viewModel.uiState.first { !it.isDarkTheme }
        assertFalse(lightState.isDarkTheme)
    }

    @Test
    fun submitDraft_persistsEntryAndClearsDraft() = runTest {
        val repository = FakeWhyEntryRepository()
        val viewModel = HomeViewModel(repository)

        viewModel.onDraftTitleChange("  Focus on essentials  ")
        viewModel.submitDraft()
        advanceUntilIdle()

        val entries = repository.observeEntries().first()
        assertEquals(1, entries.size)
        assertEquals("Focus on essentials", entries.first().title)
        assertEquals("", viewModel.uiState.value.draftTitle)
    }

    private class FakeWhyEntryRepository : WhyEntryRepository {
        private val items = MutableStateFlow<List<WhyEntry>>(emptyList())
        private var nextId = 1L

        override fun observeEntries(): Flow<List<WhyEntry>> = items

        override suspend fun addEntry(title: String): Long {
            val id = nextId++
            items.update { current ->
                current + WhyEntry(
                    id = id,
                    title = title.trim(),
                    createdAtMillis = 1_000L * id,
                )
            }
            return id
        }

        override suspend fun setArchived(id: Long, archived: Boolean) {
            items.update { current ->
                current.map { if (it.id == id) it.copy(isArchived = archived) else it }
            }
        }

        override suspend fun deleteEntry(id: Long) {
            items.update { current -> current.filterNot { it.id == id } }
        }
    }
}
