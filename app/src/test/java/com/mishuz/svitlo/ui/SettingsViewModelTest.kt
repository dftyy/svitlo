package com.mishuz.svitlo.ui

import com.mishuz.svitlo.data.ThemeChoice
import com.mishuz.svitlo.data.ThemeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsViewModelTest {

    // Unconfined, so every call has finished by the time it returns.
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private val repository = object : ThemeRepository {
        override val theme = MutableStateFlow(ThemeChoice.SYSTEM)

        override suspend fun setTheme(theme: ThemeChoice) {
            this.theme.value = theme
        }
    }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun savesAndShowsTheTheme() {
        val viewModel = SettingsViewModel(repository, scope = scope)

        viewModel.setTheme(ThemeChoice.DARK)

        assertEquals(ThemeChoice.DARK, repository.theme.value)
        assertEquals(ThemeChoice.DARK, viewModel.theme.value)
    }
}
