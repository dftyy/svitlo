package com.mishuz.svitlo.data

import java.util.Calendar
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class OutageParserTest {

    @Test
    fun readsRegionsAndNames() {
        assertEquals(
            listOf(Region(5, "Волинська")),
            OutageParser.parseRegions("""[{"id":5,"name":"\u0412\u043e\u043b\u0438\u043d\u0441\u044c\u043a\u0430"}]"""),
        )
        assertEquals(listOf("3", "5"), OutageParser.parseNames("""["3","5"]"""))
    }

    @Test
    fun readsSearchResponse() {
        val result = OutageParser.parseSearch(
            """
            {"status":"queue_planned","address_status":null,"queue_status":"queue_planned",
             "region_emergency":false,
             "queues":[{"number":"4.2","rem":null,"updated_at":"2026-12-20T21:45:56.000000Z",
               "schedule":{"monday":["15:00-18:30"],"friday":["22:00-00:00","bad"]}}]}
            """,
        )

        val queue = result.queues.single()
        assertEquals("4.2", queue.number)
        assertEquals(listOf(TimeRange(900, 1110)), queue.schedule[Calendar.MONDAY])
        assertEquals(listOf(TimeRange(1320, 1440)), queue.schedule[Calendar.FRIDAY])
        assertNull(result.addressStatus)
        assertEquals("queue_planned", result.queueStatus)
    }

    @Test
    fun acceptsEmptyScheduleArray() {
        val result = OutageParser.parseSearch("""{"queues":[{"number":"1.1","schedule":[]}]}""")

        assertEquals(emptyMap<Int, List<TimeRange>>(), result.queues.single().schedule)
    }

    @Test
    fun rejectsUnrelatedResponse() {
        assertThrows(JSONException::class.java) { OutageParser.parseSearch("""{"message":"error"}""") }
        assertThrows(JSONException::class.java) { OutageParser.parseSearch("<html></html>") }
    }
}
