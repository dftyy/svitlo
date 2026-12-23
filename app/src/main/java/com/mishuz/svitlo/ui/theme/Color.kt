package com.mishuz.svitlo.ui.theme

import androidx.compose.ui.graphics.Color
import com.mishuz.svitlo.domain.PowerStatus

val Blue = Color(0xFF1C4ED8)
val Ink = Color(0xFF171A21)
val Gray = Color(0xFF565D6B)
val Mist = Color(0xFFF6F7F9)
val MistDark = Color(0xFFE4E8F0)

// The day timeline, in the app and the large widget.
val TimelineOn = Color(0xFFBFE6CC)
val TimelineOff = Color(0xFF3B4252)

/** For the dark "power off" background, where [TimelineOff] would not be seen. */
val TimelineOffOnDark = Color(0xFF151922)
val TimelineNow = Color(0xFFC2410C)

data class StatusColors(val background: Color, val content: Color)

fun statusColors(status: PowerStatus): StatusColors = when (status) {
    is PowerStatus.On -> StatusColors(Color(0xFFDCF3E4), Color(0xFF0D4A27))
    is PowerStatus.Off -> StatusColors(Color(0xFF3B4252), Color.White)
    is PowerStatus.AddressEmergency -> StatusColors(Color(0xFFFDE4D3), Color(0xFF6F270C))
    is PowerStatus.AddressPlanned -> StatusColors(Color(0xFFE0E8FF), Color(0xFF1B347C))
    PowerStatus.RegionEmergency,
    PowerStatus.QueueEmergency,
    PowerStatus.NoSchedule,
    -> StatusColors(Color(0xFFFFF0C2), Color(0xFF543F00))
}
