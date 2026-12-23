package com.mishuz.svitlo.ui

import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.data.OutageApi
import com.mishuz.svitlo.data.Region
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewModelTest {

    // Unconfined, so every call has finished by the time it returns.
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private var online = true
    private val api = OutageApi(Dispatchers.Unconfined) { url ->
        if (!online) throw IOException("offline")
        when {
            "/regions" in url -> """[{"id":5,"name":"R"}]"""
            "/cities" in url -> """["C"]"""
            "/streets" in url -> """["S"]"""
            "/houses" in url -> """["1"]"""
            else -> """{"queues":[]}"""
        }
    }
    private val address = Address(5, "C", "S", "1")

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun picksAndSavesAddressStepByStep() {
        val repository = FakeAddressRepository()
        val viewModel = AddressPickViewModel(repository, api, scope)
        var saved = false

        viewModel.start()
        viewModel.selectRegion(Region(5, "R"))
        viewModel.selectCity("C")
        viewModel.selectStreet("S")
        assertNull(viewModel.state.value.address)
        viewModel.selectHouse("1")
        viewModel.save { saved = true }

        assertTrue(saved)
        assertEquals(address, repository.book.value.active)
        assertNull(viewModel.state.value.region)
    }

    @Test
    fun changingRegionClearsLaterChoices() {
        val viewModel = AddressPickViewModel(FakeAddressRepository(), api, scope)
        viewModel.start()
        viewModel.selectRegion(Region(5, "R"))
        viewModel.selectCity("C")

        viewModel.selectRegion(Region(5, "R"))

        assertNull(viewModel.state.value.city)
        assertEquals(emptyList<String>(), viewModel.state.value.streets)
    }

    @Test
    fun retriesFailedList() {
        val viewModel = AddressPickViewModel(FakeAddressRepository(), api, scope)
        online = false
        viewModel.start()
        assertTrue(viewModel.state.value.failed)

        online = true
        viewModel.retry()

        assertEquals(listOf(Region(5, "R")), viewModel.state.value.regions)
    }

    @Test
    fun fetchesScheduleOfActiveAddress() {
        val repository = FakeAddressRepository(AddressBook().add(address))

        MainViewModel(repository, api, scope, clock = { 42L })

        assertEquals(42L, repository.book.value.activeEntry?.fetchedAt)
    }

    @Test
    fun keepsSavedScheduleWithoutConnection() {
        val repository = FakeAddressRepository(
            AddressBook().add(address).saveResponse(address, "old", 1L),
        )
        online = false

        val viewModel = MainViewModel(repository, api, scope)

        assertTrue(viewModel.state.value.refreshFailed)
        assertEquals("old", repository.book.value.activeEntry?.response)
        assertEquals(true, repository.book.value.activeEntry?.failed)
    }
}
