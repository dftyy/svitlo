package com.mishuz.svitlo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.data.AddressRepository
import com.mishuz.svitlo.data.OutageApi
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    /** Null until the saved addresses have been read. */
    val book: AddressBook? = null,
    val refreshing: Boolean = false,
    val refreshFailed: Boolean = false,
)

/** The saved addresses and the schedule of the active one. */
class MainViewModel(
    private val repository: AddressRepository,
    private val api: OutageApi,
    scope: CoroutineScope? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val scope = scope ?: viewModelScope
    private val mutableState = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = mutableState.asStateFlow()

    private var refreshJob: Job? = null

    init {
        this.scope.launch {
            repository.book.collect { book -> mutableState.update { it.copy(book = book) } }
        }
        this.scope.launch {
            repository.book.map { it.active }.distinctUntilChanged().collect { refresh(it) }
        }
    }

    fun refresh() = refresh(mutableState.value.book?.active)

    private fun refresh(address: Address?) {
        refreshJob?.cancel()
        mutableState.update { it.copy(refreshing = address != null, refreshFailed = false) }
        if (address == null) return
        refreshJob = scope.launch {
            try {
                val response = api.searchResponse(address)
                repository.saveResponse(address, response, clock())
                mutableState.update { it.copy(refreshing = false) }
            } catch (_: IOException) {
                repository.markFailed(address)
                mutableState.update { it.copy(refreshing = false, refreshFailed = true) }
            }
        }
    }

    fun setActive(address: Address) {
        scope.launch { repository.setActive(address) }
    }

    fun delete(address: Address) {
        scope.launch { repository.delete(address) }
    }
}
