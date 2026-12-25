package com.mishuz.svitlo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mishuz.svitlo.data.NotificationSettings
import com.mishuz.svitlo.data.NotificationSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The notification settings. */
class NotificationsViewModel(
    private val repository: NotificationSettingsRepository,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val scope = scope ?: viewModelScope
    private val mutableSettings = MutableStateFlow<NotificationSettings?>(null)

    /** Null until the saved settings have been read. */
    val settings: StateFlow<NotificationSettings?> = mutableSettings.asStateFlow()

    init {
        this.scope.launch { repository.settings.collect { mutableSettings.value = it } }
    }

    fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }

    fun setLeadMinutes(minutes: Int) = update { it.withLeadMinutes(minutes) }

    fun changeLeadMinutes(by: Int) = update { it.withLeadMinutes(it.leadMinutes + by) }

    fun setPowerReturn(powerReturn: Boolean) = update { it.copy(powerReturn = powerReturn) }

    fun setQuietHours(quietHours: Boolean) = update { it.copy(quietHours = quietHours) }

    fun setQuietStart(minute: Int) = update { it.withQuietStart(minute) }

    fun setQuietEnd(minute: Int) = update { it.withQuietEnd(minute) }

    private fun update(change: (NotificationSettings) -> NotificationSettings) {
        scope.launch { repository.update(change) }
    }
}
