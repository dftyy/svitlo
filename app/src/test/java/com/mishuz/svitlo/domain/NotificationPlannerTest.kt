package com.mishuz.svitlo.domain

import com.mishuz.svitlo.data.NotificationSettings
import com.mishuz.svitlo.data.OutageQueue
import com.mishuz.svitlo.data.SearchResult
import com.mishuz.svitlo.data.TimeRange
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPlannerTest {

    private val zone = TimeZone.getTimeZone("UTC")
    private val on = NotificationSettings(enabled = true)

    /** 23.12.2026 is a Wednesday. */
    private fun time(day: Int, hour: Int, minute: Int = 0): Long =
        GregorianCalendar(zone).apply {
            clear()
            set(2026, Calendar.DECEMBER, day, hour, minute)
        }.timeInMillis

    private fun range(from: Int, to: Int) = TimeRange(from * 60, to * 60)

    private fun result(
        vararg days: Pair<Int, List<TimeRange>>,
        regionEmergency: Boolean = false,
    ) = SearchResult(
        queues = listOf(OutageQueue("4.2", days.toMap(), null)),
        regionEmergency = regionEmergency,
        queueStatus = null,
        addressStatus = null,
        outageStart = null,
        outageEnd = null,
        untilRestored = false,
    )

    private val wednesday = result(Calendar.WEDNESDAY to listOf(range(16, 18)))

    @Test
    fun warnsTheChosenTimeBeforeAnOutage() {
        assertEquals(
            listOf(Notice(NoticeKind.OUTAGE, time(23, 15, 30), time(23, 16), time(23, 18), false)),
            notices(wednesday, on, time(23, 12), zone),
        )
    }

    @Test
    fun warnsAtOnceWhenTheTimeHasPassed() {
        val now = time(23, 15, 50)

        assertEquals(now, notices(wednesday, on, now, zone).single().at)
        assertTrue(notices(wednesday, on, time(23, 16), zone).isEmpty())
    }

    @Test
    fun plansNothingWhenOffOrNotInEffect() {
        val now = time(23, 12)
        val emergency = result(
            Calendar.WEDNESDAY to listOf(range(16, 18)),
            regionEmergency = true,
        )

        assertTrue(notices(wednesday, NotificationSettings(), now, zone).isEmpty())
        assertTrue(notices(emergency, on, now, zone).isEmpty())
    }

    @Test
    fun warnsOnceForAnOutagePastMidnight() {
        val schedule = result(
            Calendar.WEDNESDAY to listOf(range(22, 24)),
            Calendar.THURSDAY to listOf(range(0, 2)),
        )

        val before = notices(schedule, on, time(23, 12), zone).single()
        assertEquals(time(23, 22), before.start)
        assertEquals(time(24, 2), before.end)
        assertTrue(notices(schedule, on, time(23, 23, 45), zone).isEmpty())
        assertTrue(notices(schedule, on, time(24, 0, 15), zone).isEmpty())
    }

    @Test
    fun usesOnlyTodayAndTomorrow() {
        val schedule = result(Calendar.FRIDAY to listOf(range(10, 12)))

        assertTrue(notices(schedule, on, time(23, 12), zone).isEmpty())
    }

    @Test
    fun marksNoticesInQuietHoursAsSilent() {
        val settings = on.copy(quietHours = true)
        val schedule = result(Calendar.THURSDAY to listOf(TimeRange(7 * 60 + 15, 9 * 60)))

        assertTrue(notices(schedule, settings, time(23, 12), zone).single().silent)
        // Its time was in quiet hours, so it is not sent after them either.
        assertTrue(notices(schedule, settings, time(24, 7, 5), zone).single().silent)
    }

    @Test
    fun reportsPowerReturnIncludingALateAlarm() {
        val settings = on.copy(powerReturn = true)

        val planned = notices(wednesday, settings, time(23, 12), zone).last()
        assertEquals(NoticeKind.POWER_RETURN, planned.kind)
        assertEquals(time(23, 18), planned.at)
        assertEquals(planned, notices(wednesday, settings, time(23, 18, 10), zone).single())
        assertTrue(notices(wednesday, settings, time(23, 19), zone).isEmpty())
    }

    @Test
    fun doesNotGuessAReturnAfterTomorrow() {
        val schedule = result(Calendar.THURSDAY to listOf(range(20, 24)))

        val notice = notices(schedule, on.copy(powerReturn = true), time(23, 12), zone).single()

        assertNull(notice.end)
    }
}
