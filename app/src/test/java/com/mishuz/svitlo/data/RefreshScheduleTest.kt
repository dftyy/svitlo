package com.mishuz.svitlo.data

import com.mishuz.svitlo.ui.FakeAddressRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshScheduleTest {

    private val address = Address(5, "м. A", "Перша", "1")

    @Test
    fun savesResponseAndKeepsItWhenNextRequestFails() = runBlocking {
        val repository = FakeAddressRepository()
        repository.add(address)
        var online = true
        val api = OutageApi(Dispatchers.Unconfined) {
            if (online) """{"queues":[]}""" else throw IOException()
        }

        assertTrue(refreshSchedule(address, repository, api) { 100L })
        online = false
        assertFalse(refreshSchedule(address, repository, api) { 200L })

        val saved = repository.book.first().activeEntry!!
        assertEquals("""{"queues":[]}""", saved.response)
        assertEquals(100L, saved.fetchedAt)
        assertTrue(saved.failed)
    }
}
