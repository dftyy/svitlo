package com.mishuz.svitlo.widget

import java.util.GregorianCalendar
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateJobsTest {

    private fun at(minute: Int, second: Int = 0): Long =
        GregorianCalendar(2026, 11, 23, 14, minute, second).timeInMillis

    @Test
    fun redrawsAtNextHourOrHalfHour() {
        assertEquals(30 * 60_000L, millisToNextHalfHour(at(0)))
        assertEquals(1_000L, millisToNextHalfHour(at(29, 59)))
        assertEquals(20 * 60_000L, millisToNextHalfHour(at(40)))
    }
}
