package com.mishuz.svitlo.domain

import com.mishuz.svitlo.data.NotificationSettings
import com.mishuz.svitlo.data.OutageQueue
import com.mishuz.svitlo.data.SearchResult
import java.util.Calendar
import java.util.TimeZone

enum class NoticeKind { OUTAGE, POWER_RETURN }

/**
 * A notification about one outage, due at [at]. [end] is null when the outage lasts to the end
 * of the known schedule. A [silent] one falls within quiet hours and is never shown.
 */
data class Notice(
    val kind: NoticeKind,
    val at: Long,
    val start: Long,
    val end: Long?,
    val silent: Boolean,
) {
    /** The time the notice is about. A warning is repeated only if this changes. */
    val eventTime: Long get() = if (kind == NoticeKind.OUTAGE) start else end ?: start
}

private const val MINUTE = 60_000L

// A late alarm may still report that the power is back.
private const val RETURN_GRACE = 30 * MINUTE

/**
 * The notifications for the outages of today and tomorrow. An outage warning whose time has
 * passed, while the outage has not started, is due at [now].
 */
fun notices(
    result: SearchResult,
    settings: NotificationSettings,
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
): List<Notice> {
    if (!settings.enabled) return emptyList()
    when (powerStatus(result, now, timeZone)) {
        PowerStatus.RegionEmergency,
        PowerStatus.QueueEmergency,
        is PowerStatus.AddressEmergency,
        -> return emptyList()

        else -> Unit
    }
    val queue = result.queues.firstOrNull() ?: return emptyList()
    // The end of tomorrow: what happens after it is not known yet.
    val horizon = startOfDay(now, timeZone, dayOffset = 2)

    fun quiet(time: Long) = settings.quietHours && isQuiet(time, settings, timeZone)

    return knownOutages(queue, now, timeZone).flatMap { outage ->
        val end = outage.end.takeIf { it < horizon }
        val notices = mutableListOf<Notice>()
        if (outage.start > now) {
            val planned = outage.start - settings.leadMinutes * MINUTE
            val at = maxOf(planned, now)
            notices += Notice(NoticeKind.OUTAGE, at, outage.start, end, quiet(planned) || quiet(at))
        }
        if (settings.powerReturn && end != null && end > now - RETURN_GRACE) {
            notices += Notice(NoticeKind.POWER_RETURN, end, outage.start, end, quiet(end))
        }
        notices
    }
}

/**
 * Outages from yesterday to tomorrow, with touching periods joined. Yesterday is included so
 * that an outage running past midnight keeps its start and is not reported twice.
 */
private fun knownOutages(queue: OutageQueue, now: Long, timeZone: TimeZone): List<Outage> {
    val joined = mutableListOf<Outage>()
    (-1..1).flatMap { offset ->
        rangesOn(queue, offset, now, timeZone).map {
            Outage(
                start = timeAt(now, timeZone, offset, it.startMinute),
                end = timeAt(now, timeZone, offset, it.endMinute),
            )
        }
    }.sortedBy { it.start }.forEach { outage ->
        val last = joined.lastOrNull()
        if (last != null && outage.start <= last.end) {
            joined[joined.lastIndex] = last.copy(end = maxOf(last.end, outage.end))
        } else {
            joined += outage
        }
    }
    return joined
}

private fun startOfDay(now: Long, timeZone: TimeZone, dayOffset: Int): Long =
    timeAt(now, timeZone, dayOffset, minuteOfDay = 0)

private fun isQuiet(time: Long, settings: NotificationSettings, timeZone: TimeZone): Boolean {
    val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = time }
    val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    return if (settings.quietStart < settings.quietEnd) {
        minute >= settings.quietStart && minute < settings.quietEnd
    } else {
        minute >= settings.quietStart || minute < settings.quietEnd
    }
}
