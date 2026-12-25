package com.mishuz.svitlo.data

/** What the user chose on the notifications screen. Times are minutes from the start of the day. */
data class NotificationSettings(
    val enabled: Boolean = false,
    val leadMinutes: Int = 30,
    val powerReturn: Boolean = false,
    val quietHours: Boolean = false,
    val quietStart: Int = 23 * 60,
    val quietEnd: Int = 7 * 60,
) {
    /** [minutes] is rounded down to a step and kept within the limits. */
    fun withLeadMinutes(minutes: Int): NotificationSettings =
        copy(leadMinutes = (minutes - minutes.mod(LEAD_STEP)).coerceIn(MIN_LEAD, MAX_LEAD))

    /** Quiet hours cannot start when they end, so such a time is ignored. */
    fun withQuietStart(minute: Int): NotificationSettings =
        if (minute == quietEnd) this else copy(quietStart = minute)

    fun withQuietEnd(minute: Int): NotificationSettings =
        if (minute == quietStart) this else copy(quietEnd = minute)

    companion object {
        const val MIN_LEAD = 5
        const val MAX_LEAD = 180
        const val LEAD_STEP = 5
    }
}
