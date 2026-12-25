package com.mishuz.svitlo.ui.theme

import androidx.compose.ui.graphics.Color
import com.mishuz.svitlo.domain.PowerStatus

val Blue = Color(0xFF1C4ED8)
val Ink = Color(0xFF171A21)
val Gray = Color(0xFF565D6B)
val Mist = Color(0xFFF6F7F9)
val MistDark = Color(0xFFE4E8F0)

// The dark theme of the app.
val Night = Color(0xFF111318)
val NightCard = Color(0xFF1C1F26)
val NightRaised = Color(0xFF2A2F3A)
val NightInk = Color(0xFFE6E8EE)
val NightGray = Color(0xFFA9B0BD)
val NightBlue = Color(0xFF9DB7FF)
val NightOnBlue = Color(0xFF0B1F5C)

// The day timeline, in the app and the large widget.
val TimelineOn = Color(0xFFBFE6CC)
val TimelineOff = Color(0xFF3B4252)

/** For the dark "power off" background, where [TimelineOff] would not be seen. */
val TimelineOffOnDark = Color(0xFF151922)
val TimelineNow = Color(0xFFC2410C)

data class TimelineColors(val on: Color, val off: Color, val now: Color)

/** The timeline of the main screen. The widgets always use the light colors. */
fun timelineColors(dark: Boolean): TimelineColors = if (dark) {
    TimelineColors(Color(0xFF2F6B45), Color(0xFF0A0C10), Color(0xFFFB923C))
} else {
    TimelineColors(TimelineOn, TimelineOff, TimelineNow)
}

data class StatusColors(val background: Color, val content: Color)

/** [dark] is for the app in the dark theme; the widgets always use the light colors. */
fun statusColors(status: PowerStatus, dark: Boolean = false): StatusColors = when (status) {
    is PowerStatus.On -> if (dark) {
        StatusColors(Color(0xFF12351F), Color(0xFFBFE6CC))
    } else {
        StatusColors(Color(0xFFDCF3E4), Color(0xFF0D4A27))
    }

    is PowerStatus.Off -> StatusColors(Color(0xFF3B4252), Color.White)

    is PowerStatus.AddressEmergency -> if (dark) {
        StatusColors(Color(0xFF4A2210), Color(0xFFFDE4D3))
    } else {
        StatusColors(Color(0xFFFDE4D3), Color(0xFF6F270C))
    }

    is PowerStatus.AddressPlanned -> if (dark) {
        StatusColors(Color(0xFF1B2A5C), Color(0xFFE0E8FF))
    } else {
        StatusColors(Color(0xFFE0E8FF), Color(0xFF1B347C))
    }

    PowerStatus.RegionEmergency,
    PowerStatus.QueueEmergency,
    PowerStatus.NoSchedule,
    -> if (dark) {
        StatusColors(Color(0xFF453500), Color(0xFFFFF0C2))
    } else {
        StatusColors(Color(0xFFFFF0C2), Color(0xFF543F00))
    }
}
