package com.mishuz.svitlo.domain

import com.mishuz.svitlo.data.OutageQueue
import com.mishuz.svitlo.data.SearchResult
import com.mishuz.svitlo.data.TimeRange
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class PowerStatusTest {

    private val zone = TimeZone.getTimeZone("Europe/Kyiv")

    // 23 December 2026 is a Wednesday.
    private fun at(day: Int, hour: Int, minute: Int = 0, timeZone: TimeZone = zone): Long =
        GregorianCalendar(timeZone).apply {
            clear()
            set(2026, Calendar.DECEMBER, day, hour, minute)
        }.timeInMillis

    private fun range(from: Int, to: Int) = TimeRange(from * 60, to * 60)

    private fun result(
        vararg days: Pair<Int, List<TimeRange>>,
        regionEmergency: Boolean = false,
        queueStatus: String? = "queue_planned",
        addressStatus: String? = null,
        outageEnd: String? = null,
        untilRestored: Boolean = false,
    ) = SearchResult(
        queues = listOf(OutageQueue("4.2", days.toMap(), updatedAt = null)),
        regionEmergency = regionEmergency,
        queueStatus = queueStatus,
        addressStatus = addressStatus,
        outageStart = null,
        outageEnd = outageEnd,
        untilRestored = untilRestored,
    )

    private fun status(result: SearchResult, now: Long) = powerStatus(result, now, zone)

    @Test
    fun onWithOutageLaterToday() {
        val result = result(Calendar.WEDNESDAY to listOf(range(16, 18)))

        assertEquals(PowerStatus.On(Outage(at(23, 16), at(23, 18))), status(result, at(23, 14)))
    }

    @Test
    fun offFromStartUntilEnd() {
        val result = result(Calendar.WEDNESDAY to listOf(range(16, 18)))

        assertEquals(PowerStatus.Off(at(23, 18)), status(result, at(23, 16)))
        assertEquals(PowerStatus.Off(at(23, 18)), status(result, at(23, 17, 59)))
        // At the end the power is back, and the next one is a week later.
        assertEquals(PowerStatus.On(Outage(at(30, 16), at(30, 18))), status(result, at(23, 18)))
    }

    @Test
    fun nextOutageTomorrow() {
        val result = result(Calendar.THURSDAY to listOf(range(9, 12)))

        assertEquals(PowerStatus.On(Outage(at(24, 9), at(24, 12))), status(result, at(23, 14)))
    }

    @Test
    fun joinsPeriodsAcrossMidnight() {
        val result = result(
            Calendar.WEDNESDAY to listOf(range(22, 24)),
            Calendar.THURSDAY to listOf(range(0, 2)),
        )

        assertEquals(PowerStatus.Off(at(24, 2)), status(result, at(23, 23)))
    }

    @Test
    fun offForTheWholeWeek() {
        val allDay = (Calendar.SUNDAY..Calendar.SATURDAY).map { it to listOf(range(0, 24)) }

        assertEquals(PowerStatus.Off(null), status(result(*allDay.toTypedArray()), at(23, 12)))
    }

    @Test
    fun noOutagesInSchedule() {
        assertEquals(PowerStatus.On(null), status(result(), at(23, 12)))
    }

    @Test
    fun usesGivenDeviceTimeZone() {
        val london = TimeZone.getTimeZone("Europe/London")
        val result = result(Calendar.WEDNESDAY to listOf(range(16, 18)))

        assertEquals(
            PowerStatus.Off(at(23, 18, timeZone = london)),
            powerStatus(result, at(23, 17, timeZone = london), london),
        )
    }

    @Test
    fun messagesReplaceSchedule() {
        val now = at(23, 12)

        assertEquals(PowerStatus.RegionEmergency, status(result(regionEmergency = true), now))
        assertEquals(
            PowerStatus.QueueEmergency,
            status(result(queueStatus = "queue_emergency"), now),
        )
        assertEquals(
            PowerStatus.AddressEmergency("2026-12-23 19:00"),
            status(result(addressStatus = "address_emergency", outageEnd = "2026-12-23 19:00"), now),
        )
        assertEquals(
            PowerStatus.AddressEmergency(null),
            status(
                result(
                    addressStatus = "address_emergency",
                    outageEnd = "2026-12-23 19:00",
                    untilRestored = true,
                ),
                now,
            ),
        )
        assertEquals(
            PowerStatus.AddressPlanned(null, null),
            status(result(addressStatus = "address_planned"), now),
        )
    }

    @Test
    fun noQueues() {
        val empty = result().copy(queues = emptyList())

        assertEquals(PowerStatus.NoSchedule, status(empty, at(23, 12)))
    }
}
