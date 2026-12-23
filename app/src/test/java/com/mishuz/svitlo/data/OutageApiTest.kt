package com.mishuz.svitlo.data

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OutageApiTest {

    @Test
    fun searchEncodesAddress() = runBlocking {
        var requested = ""
        val api = OutageApi { url ->
            requested = url
            """{"queues":[]}"""
        }

        api.searchResponse(Address(regionId = 5, city = "м. A", street = "B&C", house = "3/1"))

        assertEquals(
            "https://energy.uz.gov.ua/api/outages/search" +
                "?type=all&region_id=5&city=%D0%BC.+A&street=B%26C&house=3%2F1",
            requested,
        )
    }

    @Test
    fun badResponseIsReportedAsIoException() {
        val api = OutageApi { "<html></html>" }

        assertThrows(IOException::class.java) { runBlocking { api.regions() } }
    }
}
