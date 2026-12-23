package com.mishuz.svitlo.widget

import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.data.OutageParser
import com.mishuz.svitlo.data.TimeRange
import com.mishuz.svitlo.domain.PowerStatus
import com.mishuz.svitlo.domain.powerStatus
import com.mishuz.svitlo.domain.rangesOn
import com.mishuz.svitlo.ui.formatDate
import com.mishuz.svitlo.ui.formatDateTime
import com.mishuz.svitlo.ui.formatServerTime
import com.mishuz.svitlo.ui.formatTime
import com.mishuz.svitlo.ui.isSameDay
import java.util.Calendar

/** Reads a string resource with its arguments. */
typealias Strings = (id: Int, args: List<Any>) -> String

/** One hour of today on the large widget. */
data class Hour(val off: Boolean, val now: Boolean)

/** Today's outages by the hour. */
data class Timeline(val hours: List<Hour>) {
    val hasOutages: Boolean get() = hours.any { it.off }
}

/** The texts of a widget. [status] also chooses its colors. */
data class WidgetContent(
    val status: PowerStatus,
    val headline: String,
    val label: String? = null,
    val value: String? = null,
    val message: String? = null,
    val queue: String? = null,
    val address: String? = null,
    val footer: String? = null,
    val offline: Boolean = false,
    /** For the large widget. Null when the schedule is not shown. */
    val timeline: Timeline? = null,
)

/** What a widget shows for the active address at [now]. */
fun widgetContent(book: AddressBook, now: Long, small: Boolean, strings: Strings): WidgetContent {
    fun text(id: Int, vararg args: Any) = strings(id, args.toList())

    val entry = book.activeEntry
        ?: return WidgetContent(PowerStatus.NoSchedule, text(R.string.widget_no_address))
    val address = "${entry.address.street}, ${entry.address.house}"
    val result = OutageParser.parseSaved(entry.response)
    val fetchedAt = entry.fetchedAt
    if (result == null || fetchedAt == null) {
        return WidgetContent(
            status = PowerStatus.NoSchedule,
            headline = text(R.string.widget_no_data),
            address = address,
        )
    }

    val number = result.queues.firstOrNull()?.number
    val queue = number?.let { text(R.string.queue_number, it) }
    val footer = text(
        if (entry.failed) R.string.offline_data_from else R.string.widget_updated,
        formatDateTime(fetchedAt),
    )
    val header = if (small && entry.failed) {
        text(R.string.widget_small_offline, number.orEmpty(), formatDate(fetchedAt))
    } else {
        queue
    }

    val status = powerStatus(result, now)
    val content = when (status) {
        is PowerStatus.On -> onContent(status, now, small, ::text)
        is PowerStatus.Off -> offContent(status, now, small, ::text)

        PowerStatus.RegionEmergency, PowerStatus.QueueEmergency -> if (small) {
            WidgetContent(
                status,
                text(R.string.widget_inactive_short),
                message = text(R.string.widget_inactive_short_text),
            )
        } else {
            WidgetContent(
                status,
                text(R.string.schedule_inactive_title),
                message = text(R.string.widget_inactive_text),
            )
        }

        is PowerStatus.AddressEmergency -> {
            val end = status.estimatedEnd?.let(::formatServerTime)
            when {
                end == null -> WidgetContent(
                    status,
                    text(R.string.emergency_title),
                    message = text(R.string.return_unknown),
                )

                small -> WidgetContent(
                    status,
                    text(R.string.emergency_title),
                    label = text(R.string.widget_estimated_until),
                    value = end,
                )

                else -> WidgetContent(
                    status,
                    text(R.string.emergency_title),
                    message = text(R.string.emergency_estimated_end, end),
                )
            }
        }

        is PowerStatus.AddressPlanned -> {
            val start = status.start?.let(::formatServerTime) ?: "—"
            val end = status.end?.let(::formatServerTime) ?: "—"
            if (small) {
                WidgetContent(
                    status,
                    text(R.string.planned_title),
                    label = text(R.string.widget_until),
                    value = end,
                )
            } else {
                WidgetContent(
                    status,
                    text(R.string.planned_title),
                    message = text(R.string.planned_period, start, end),
                )
            }
        }

        PowerStatus.NoSchedule -> WidgetContent(status, text(R.string.no_schedule_title))
    }

    val scheduleApplies = status is PowerStatus.On ||
        status is PowerStatus.Off ||
        status is PowerStatus.AddressPlanned
    val timeline = result.queues.firstOrNull()
        ?.takeIf { !small && scheduleApplies }
        ?.let { timeline(rangesOn(it, 0, now), now) }

    return content.copy(
        queue = header,
        address = address,
        footer = footer,
        offline = entry.failed,
        timeline = timeline,
    )
}

/** An hour is off when power is off for any part of it. */
private fun timeline(ranges: List<TimeRange>, now: Long): Timeline {
    val current = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    return Timeline(
        List(24) { hour ->
            val start = hour * 60
            Hour(
                off = ranges.any { it.startMinute < start + 60 && it.endMinute > start },
                now = hour == current,
            )
        },
    )
}

private fun onContent(
    status: PowerStatus.On,
    now: Long,
    small: Boolean,
    text: (Int, Array<out Any>) -> String,
): WidgetContent {
    val headline = text(R.string.power_on, emptyArray())
    val next = status.nextOutage
        ?: return WidgetContent(
            status,
            headline,
            message = text(R.string.no_outages_planned, emptyArray()),
        )
    val date = arrayOf<Any>(formatDate(next.start))
    val label = when {
        isSameDay(now, next.start) ->
            text(if (small) R.string.widget_turns_off else R.string.next_outage, emptyArray())

        isSameDay(tomorrowOf(now), next.start) -> text(
            if (small) R.string.widget_turns_off_tomorrow else R.string.widget_tomorrow_without_power,
            emptyArray(),
        )

        else -> text(
            if (small) R.string.widget_turns_off_on else R.string.widget_without_power_on,
            date,
        )
    }
    return WidgetContent(
        status,
        headline,
        label = label,
        value = "${formatTime(next.start)} – ${formatTime(next.end)}",
    )
}

private fun offContent(
    status: PowerStatus.Off,
    now: Long,
    small: Boolean,
    text: (Int, Array<out Any>) -> String,
): WidgetContent {
    val headline = text(R.string.power_off, emptyArray())
    val until = status.until
        ?: return WidgetContent(
            status,
            headline,
            message = text(R.string.return_unknown, emptyArray()),
        )
    return WidgetContent(
        status,
        headline,
        label = text(
            if (small) R.string.widget_turns_on_at else R.string.power_returns_at,
            emptyArray(),
        ),
        value = if (isSameDay(now, until)) formatTime(until) else formatDateTime(until),
    )
}

private fun tomorrowOf(now: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis
