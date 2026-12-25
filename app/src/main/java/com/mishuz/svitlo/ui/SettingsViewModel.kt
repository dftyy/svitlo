package com.mishuz.svitlo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mishuz.svitlo.data.ThemeChoice
import com.mishuz.svitlo.data.ThemeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The app settings. */
class SettingsViewModel(
    private val repository: ThemeRepository,
    initial: ThemeChoice = ThemeChoice.SYSTEM,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val scope = scope ?: viewModelScope
    private val mutableTheme = MutableStateFlow(initial)
    val theme: StateFlow<ThemeChoice> = mutableTheme.asStateFlow()

    init {
        this.scope.launch { repository.theme.collect { mutableTheme.value = it } }
    }

    fun setTheme(theme: ThemeChoice) {
        scope.launch { repository.setTheme(theme) }
    }
}
