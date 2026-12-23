package com.mishuz.svitlo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressRepository
import com.mishuz.svitlo.data.OutageApi
import com.mishuz.svitlo.data.Region
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddressPickUiState(
    val regions: List<Region> = emptyList(),
    val cities: List<String> = emptyList(),
    val streets: List<String> = emptyList(),
    val houses: List<String> = emptyList(),
    val region: Region? = null,
    val city: String? = null,
    val street: String? = null,
    val house: String? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
) {
    val address: Address?
        get() {
            return Address(
                regionId = region?.id ?: return null,
                city = city ?: return null,
                street = street ?: return null,
                house = house ?: return null,
            )
        }
}

/** Choosing an address step by step: each choice loads the options of the next one. */
class AddressPickViewModel(
    private val repository: AddressRepository,
    private val api: OutageApi,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val scope = scope ?: viewModelScope
    private val mutableState = MutableStateFlow(AddressPickUiState())
    val state: StateFlow<AddressPickUiState> = mutableState.asStateFlow()

    private var loadJob: Job? = null
    private var lastLoad: (() -> Unit)? = null

    fun start() {
        if (mutableState.value.regions.isEmpty() && !mutableState.value.loading) loadRegions()
    }

    fun retry() {
        lastLoad?.invoke()
    }

    fun selectRegion(region: Region) {
        mutableState.update { AddressPickUiState(regions = it.regions, region = region) }
        loadCities(region.id)
    }

    fun selectCity(city: String) {
        val regionId = mutableState.value.region?.id ?: return
        mutableState.update {
            it.copy(
                city = city,
                street = null,
                house = null,
                streets = emptyList(),
                houses = emptyList(),
            )
        }
        loadStreets(regionId, city)
    }

    fun selectStreet(street: String) {
        val regionId = mutableState.value.region?.id ?: return
        val city = mutableState.value.city ?: return
        mutableState.update { it.copy(street = street, house = null, houses = emptyList()) }
        loadHouses(regionId, city, street)
    }

    fun selectHouse(house: String) {
        mutableState.update { it.copy(house = house) }
    }

    /** Saves the chosen address, clears the choice and then calls [onSaved]. */
    fun save(onSaved: () -> Unit) {
        val address = mutableState.value.address ?: return
        scope.launch {
            repository.add(address)
            reset()
            onSaved()
        }
    }

    fun reset() {
        loadJob?.cancel()
        mutableState.update { AddressPickUiState(regions = it.regions) }
    }

    private fun loadRegions() {
        lastLoad = ::loadRegions
        load({ api.regions() }) { copy(regions = it) }
    }

    private fun loadCities(regionId: Int) {
        lastLoad = { loadCities(regionId) }
        load({ api.cities(regionId) }) { copy(cities = it) }
    }

    private fun loadStreets(regionId: Int, city: String) {
        lastLoad = { loadStreets(regionId, city) }
        load({ api.streets(regionId, city) }) { copy(streets = it) }
    }

    private fun loadHouses(regionId: Int, city: String, street: String) {
        lastLoad = { loadHouses(regionId, city, street) }
        load({ api.houses(regionId, city, street) }) { copy(houses = it) }
    }

    private fun <T> load(
        request: suspend () -> T,
        apply: AddressPickUiState.(T) -> AddressPickUiState,
    ) {
        loadJob?.cancel()
        mutableState.update { it.copy(loading = true, failed = false) }
        loadJob = scope.launch {
            try {
                val result = request()
                mutableState.update { it.apply(result).copy(loading = false) }
            } catch (_: IOException) {
                mutableState.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}
