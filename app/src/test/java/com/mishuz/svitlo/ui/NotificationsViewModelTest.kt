package com.mishuz.svitlo.ui

import com.mishuz.svitlo.data.NotificationSettings
import com.mishuz.svitlo.data.NotificationSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationsViewModelTest {

    // Unconfined, so every call has finished by the time it returns.
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private val repository = object : NotificationSettingsRepository {
        override val settings = MutableStateFlow(NotificationSettings())

        override suspend fun update(change: (NotificationSettings) -> NotificationSettings) =
            settings.update(change)
    }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun savesAndShowsChoices() {
        val viewModel = NotificationsViewModel(repository, scope)

        viewModel.setEnabled(true)
        viewModel.setLeadMinutes(60)
        viewModel.changeLeadMinutes(5)
        viewModel.setPowerReturn(true)
        viewModel.setQuietHours(true)

        val expected = NotificationSettings(
            enabled = true,
            leadMinutes = 65,
            powerReturn = true,
            quietHours = true,
        )
        assertEquals(expected, repository.settings.value)
        assertEquals(expected, viewModel.settings.value)
    }
}
