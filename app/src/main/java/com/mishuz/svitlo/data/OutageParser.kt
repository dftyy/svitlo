package com.mishuz.svitlo.data

import java.util.Calendar
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Reads the responses of the outage site. Throws [JSONException] on an unexpected response. */
object OutageParser {

    private const val MINUTES_IN_DAY = 24 * 60

    private val weekdays = mapOf(
        "monday" to Calendar.MONDAY,
        "tuesday" to Calendar.TUESDAY,
        "wednesday" to Calendar.WEDNESDAY,
        "thursday" to Calendar.THURSDAY,
        "friday" to Calendar.FRIDAY,
        "saturday" to Calendar.SATURDAY,
        "sunday" to Calendar.SUNDAY,
    )

    private val rangePattern = Regex("""(\d{1,2}):(\d{2})-(\d{1,2}):(\d{2})""")

    fun parseRegions(json: String): List<Region> =
        JSONArray(json).objects().map { Region(it.getInt("id"), it.getString("name")) }

    /** For the localities, streets and houses responses. */
    fun parseNames(json: String): List<String> {
        val array = JSONArray(json)
        return List(array.length()) { array.getString(it) }
    }

    fun parseSearch(json: String): SearchResult {
        val root = JSONObject(json)
        if (!root.has("queues") && !root.has("status")) {
            throw JSONException("Not a search response")
        }
        return SearchResult(
            queues = root.optJSONArray("queues")?.objects()?.map(::parseQueue).orEmpty(),
            regionEmergency = root.optBoolean("region_emergency"),
            queueStatus = root.stringOrNull("queue_status"),
            addressStatus = root.stringOrNull("address_status"),
            outageStart = root.stringOrNull("outage_start"),
            outageEnd = root.stringOrNull("outage_end"),
            untilRestored = root.optBoolean("until_restored"),
        )
    }

    /** For a saved response: null when there is none or it can no longer be read. */
    fun parseSaved(response: String?): SearchResult? = try {
        response?.let(::parseSearch)
    } catch (_: JSONException) {
        null
    }

    private fun parseQueue(queue: JSONObject): OutageQueue {
        // An empty schedule may come as [] instead of {}.
        val schedule = queue.optJSONObject("schedule")
        val days = weekdays.mapNotNull { (name, day) ->
            val ranges = schedule?.optJSONArray(name) ?: return@mapNotNull null
            day to List(ranges.length()) { ranges.getString(it) }.mapNotNull(::parseRange)
        }.toMap()
        return OutageQueue(
            number = queue.getString("number"),
            schedule = days,
            updatedAt = queue.stringOrNull("updated_at"),
        )
    }

    private fun parseRange(text: String): TimeRange? {
        val match = rangePattern.matchEntire(text.trim()) ?: return null
        val (startHour, startMinute, endHour, endMinute) = match.destructured
        val start = startHour.toInt() * 60 + startMinute.toInt()
        var end = endHour.toInt() * 60 + endMinute.toInt()
        // 00:00 as an end time means the end of the day.
        if (end == 0) end = MINUTES_IN_DAY
        return if (start < end && end <= MINUTES_IN_DAY) TimeRange(start, end) else null
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    // Android's optString returns "null" for a JSON null.
    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else getString(key)
}
