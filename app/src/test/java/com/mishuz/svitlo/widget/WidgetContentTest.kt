package com.mishuz.svitlo.widget

import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.domain.PowerStatus
import java.util.Calendar
import java.util.GregorianCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetContentTest {

    private val address = Address(5, "м. A", "Перша", "1")

    // Each string is shown as its resource id followed by its arguments.
    private val strings: Strings = { id, args -> (listOf(id) + args).joinToString("|") }

    // 23 December 2026 is a Wednesday. The device time zone is used, as in the app.
    private fun at(day: Int, hour: Int): Long =
        GregorianCalendar().apply {
            clear()
            set(2026, Calendar.DECEMBER, day, hour, 0)
        }.timeInMillis

    private fun book(response: String): AddressBook =
        AddressBook().add(address).saveResponse(address, response, at(23, 8))

    private val schedule = """{"queues":[{"number":"4.2",
        "schedule":{"wednesday":["16:00-18:00"],"thursday":["09:00-12:00"]}}]}"""

    private fun content(book: AddressBook, now: Long, small: Boolean = false) =
        widgetContent(book, now, small, strings)

    @Test
    fun powerOnShowsNextOutage() {
        val content = content(book(schedule), at(23, 14))

        assertEquals("${R.string.power_on}", content.headline)
        assertEquals("${R.string.next_outage}", content.label)
        assertEquals("16:00 – 18:00", content.value)
        assertEquals("${R.string.queue_number}|4.2", content.queue)
        assertEquals("Перша, 1", content.address)
        assertFalse(content.offline)
    }

    @Test
    fun powerOffShowsReturnTime() {
        val content = content(book(schedule), at(23, 17), small = true)

        assertEquals("${R.string.power_off}", content.headline)
        assertEquals("${R.string.widget_turns_on_at}", content.label)
        assertEquals("18:00", content.value)
    }

    @Test
    fun nextOutageTomorrow() {
        val content = content(book(schedule), at(23, 20))

        assertEquals("${R.string.widget_tomorrow_without_power}", content.label)
        assertEquals("09:00 – 12:00", content.value)
    }

    @Test
    fun failedRequestIsMarkedOffline() {
        val content = content(book(schedule).markFailed(address), at(23, 14), small = true)

        assertTrue(content.offline)
        assertEquals("${R.string.widget_small_offline}|4.2|23.12", content.queue)
        assertEquals("${R.string.offline_data_from}|23.12 08:00", content.footer)
    }

    @Test
    fun emergencyReplacesStatus() {
        val content = content(
            book(
                """{"queues":[],"address_status":"address_emergency",
                    "outage_end":"2026-12-23 19:00"}""",
            ),
            at(23, 14),
        )

        assertEquals(PowerStatus.AddressEmergency("2026-12-23 19:00"), content.status)
        assertEquals("${R.string.emergency_estimated_end}|23.12 19:00", content.message)
    }

    @Test
    fun timelineMarksOutageHoursAndCurrentHour() {
        val timeline = content(book(schedule), at(23, 14)).timeline!!

        assertEquals(24, timeline.hours.size)
        assertEquals(listOf(14), timeline.hours.indices.filter { timeline.hours[it].now })
        assertEquals(listOf(16, 17), timeline.hours.indices.filter { timeline.hours[it].off })
        assertTrue(timeline.hasOutages)
    }

    @Test
    fun timelineIsOnlyInLargeWidgetWithValidSchedule() {
        assertNull(content(book(schedule), at(23, 14), small = true).timeline)
        assertNull(
            content(
                book("""{"queues":[{"number":"4.2","schedule":{}}],"region_emergency":true}"""),
                at(23, 14),
            ).timeline,
        )
    }

    @Test
    fun withoutAddressOrData() {
        assertEquals(
            "${R.string.widget_no_address}",
            content(AddressBook(), at(23, 14)).headline,
        )
        assertEquals(
            "${R.string.widget_no_data}",
            content(AddressBook().add(address), at(23, 14)).headline,
        )
    }
}
