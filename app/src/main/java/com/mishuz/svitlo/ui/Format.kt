package com.mishuz.svitlo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.mishuz.svitlo.data.Address
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// The device time zone is used, the same as for the power status.
private fun format(pattern: String, time: Long): String =
    SimpleDateFormat(pattern, Locale.ROOT).format(Date(time))

fun formatTime(time: Long): String = format("HH:mm", time)

fun formatDate(time: Long): String = format("dd.MM", time)

fun formatDateTime(time: Long): String = "${formatDate(time)} ${formatTime(time)}"

fun formatMinutes(minutes: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)

private val serverTime = Regex("""\d{4}-(\d{2})-(\d{2}) (\d{2}:\d{2}).*""")

/** Turns "2026-12-23 19:00" into "23.12 19:00". Other text is returned unchanged. */
fun formatServerTime(text: String): String {
    val (month, day, time) = serverTime.matchEntire(text)?.destructured ?: return text
    return "$day.$month $time"
}

fun isSameDay(first: Long, second: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = first }
    val b = Calendar.getInstance().apply { timeInMillis = second }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

fun addressTitle(address: Address): String = "${address.city}, ${address.street}, ${address.house}"

@Composable
fun SecondaryText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(
        text = text,
        modifier = modifier,
        textAlign = textAlign,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
