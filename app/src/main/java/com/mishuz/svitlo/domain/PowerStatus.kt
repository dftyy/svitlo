package com.mishuz.svitlo.domain

import com.mishuz.svitlo.data.OutageQueue
import com.mishuz.svitlo.data.SearchResult
import com.mishuz.svitlo.data.TimeRange
import java.util.Calendar
import java.util.TimeZone

/** A period without power, in epoch milliseconds. */
data class Outage(val start: Long, val end: Long)

sealed interface PowerStatus {
    /** Power is on. [nextOutage] is null when there are no more outages today or tomorrow. */
    data class On(val nextOutage: Outage?) : PowerStatus

    /** Power is off. [until] is null when it does not come back before the end of tomorrow. */
    data class Off(val until: Long?) : PowerStatus

    data object RegionEmergency : PowerStatus

    data object QueueEmergency : PowerStatus

    data class AddressEmergency(val estimatedEnd: String?) : PowerStatus

    data class AddressPlanned(val start: String?, val end: String?) : PowerStatus

    data object NoSchedule : PowerStatus
}

// Today and tomorrow, as on the provider's site. The entries of other weekdays may be out of date.
private const val KNOWN_DAYS = 2

/**
 * The status at [now]. The schedule is read as local time of the device, so [now] and
 * [timeZone] default to the Android system clock and time zone.
 */
fun powerStatus(
    result: SearchResult,
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
): PowerStatus {
    if (result.regionEmergency) return PowerStatus.RegionEmergency
    when (result.addressStatus) {
        "address_emergency" -> return PowerStatus.AddressEmergency(
            estimatedEnd = result.outageEnd.takeUnless { result.untilRestored },
        )
        "address_planned" ->
            return PowerStatus.AddressPlanned(result.outageStart, result.outageEnd)
    }
    if (result.queueStatus == "queue_emergency") return PowerStatus.QueueEmergency

    val queue = result.queues.firstOrNull() ?: return PowerStatus.NoSchedule
    val outages = upcomingOutages(queue, now, timeZone)
    val next = outages.firstOrNull() ?: return PowerStatus.On(nextOutage = null)
    if (next.start > now) return PowerStatus.On(next)

    val horizon = timeAt(now, timeZone, dayOffset = KNOWN_DAYS, minuteOfDay = 0)
    return PowerStatus.Off(until = next.end.takeIf { it < horizon })
}

/** The scheduled periods without power for the day that is [dayOffset] days after [now]. */
fun rangesOn(
    queue: OutageQueue,
    dayOffset: Int,
    now: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
): List<TimeRange> {
    val day = Calendar.getInstance(timeZone).apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, dayOffset)
    }.get(Calendar.DAY_OF_WEEK)
    return queue.schedule[day].orEmpty().sortedBy { it.startMinute }
}

/** Outages that have not ended by [now], with touching and overlapping periods joined. */
private fun upcomingOutages(queue: OutageQueue, now: Long, timeZone: TimeZone): List<Outage> {
    val outages = (0 until KNOWN_DAYS).flatMap { offset ->
        rangesOn(queue, offset, now, timeZone).map {
            Outage(
                start = timeAt(now, timeZone, offset, it.startMinute),
                end = timeAt(now, timeZone, offset, it.endMinute),
            )
        }
    }.sortedBy { it.start }

    val joined = mutableListOf<Outage>()
    for (outage in outages) {
        val last = joined.lastOrNull()
        if (last != null && outage.start <= last.end) {
            joined[joined.lastIndex] = last.copy(end = maxOf(last.end, outage.end))
        } else {
            joined += outage
        }
    }
    return joined.filter { it.end > now }
}

internal fun timeAt(now: Long, timeZone: TimeZone, dayOffset: Int, minuteOfDay: Int): Long =
    Calendar.getInstance(timeZone).apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, dayOffset)
        // An hour of 24 rolls over to the start of the next day.
        set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        set(Calendar.MINUTE, minuteOfDay % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
