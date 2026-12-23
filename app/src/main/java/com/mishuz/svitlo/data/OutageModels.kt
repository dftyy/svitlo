package com.mishuz.svitlo.data

data class Region(val id: Int, val name: String)

data class Address(
    val regionId: Int,
    val city: String,
    val street: String,
    val house: String,
)

/** A period without power, in minutes from the start of the day. [endMinute] may be 24 * 60. */
data class TimeRange(val startMinute: Int, val endMinute: Int)

data class OutageQueue(
    val number: String,
    /** Keyed by [java.util.Calendar] day of week, such as [java.util.Calendar.MONDAY]. */
    val schedule: Map<Int, List<TimeRange>>,
    val updatedAt: String?,
)

data class SearchResult(
    val queues: List<OutageQueue>,
    val regionEmergency: Boolean,
    val queueStatus: String?,
    val addressStatus: String?,
    val outageStart: String?,
    val outageEnd: String?,
    val untilRestored: Boolean,
)
