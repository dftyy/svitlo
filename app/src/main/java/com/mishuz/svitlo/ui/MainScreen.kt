package com.mishuz.svitlo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.NotificationSettings
import com.mishuz.svitlo.data.OutageParser
import com.mishuz.svitlo.data.SavedAddress
import com.mishuz.svitlo.data.TimeRange
import com.mishuz.svitlo.domain.PowerStatus
import com.mishuz.svitlo.domain.powerStatus
import com.mishuz.svitlo.domain.rangesOn
import com.mishuz.svitlo.ui.theme.LocalDarkTheme
import com.mishuz.svitlo.ui.theme.SvitloTheme
import com.mishuz.svitlo.ui.theme.statusColors
import com.mishuz.svitlo.ui.theme.timelineColors
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay

private const val CLOCK_STEP_MILLIS = 15_000L

@Composable
fun MainScreen(
    state: MainUiState,
    onOpenAddresses: () -> Unit,
    onRefresh: () -> Unit,
    onAddWidget: (() -> Unit)?,
    notifications: NotificationSettings,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = state.book?.activeEntry ?: return
    // The status follows the system clock while the screen is open.
    val now by produceState(remember { mutableLongStateOf(System.currentTimeMillis()) }.longValue) {
        while (true) {
            value = System.currentTimeMillis()
            delay(CLOCK_STEP_MILLIS)
        }
    }
    MainContent(
        entry = entry,
        refreshing = state.refreshing,
        refreshFailed = state.refreshFailed,
        now = now,
        onOpenAddresses = onOpenAddresses,
        onRefresh = onRefresh,
        onAddWidget = onAddWidget,
        notifications = notifications,
        onOpenNotifications = onOpenNotifications,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

@Composable
private fun MainContent(
    entry: SavedAddress,
    refreshing: Boolean,
    refreshFailed: Boolean,
    now: Long,
    onOpenAddresses: () -> Unit,
    onRefresh: () -> Unit,
    onAddWidget: (() -> Unit)?,
    notifications: NotificationSettings,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = remember(entry.response) { OutageParser.parseSaved(entry.response) }
    val queue = result?.queues?.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.app_name), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (queue != null) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            stringResource(R.string.queue_number, queue.number),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Surface(onClick = onOpenSettings, shape = CircleShape) {
                    Icon(
                        painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.settings),
                        modifier = Modifier.padding(11.dp),
                    )
                }
            }
        }

        Surface(onClick = onOpenAddresses, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                SecondaryText(stringResource(R.string.active_address))
                Text(addressTitle(entry.address), fontWeight = FontWeight.SemiBold)
            }
        }

        NotificationsRow(notifications, onClick = onOpenNotifications)

        if (result == null) {
            if (refreshing) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            } else {
                Text(stringResource(R.string.schedule_load_failed))
                Button(onClick = onRefresh) { Text(stringResource(R.string.retry)) }
            }
            return@Column
        }

        val status = powerStatus(result, now)
        StatusCard(status, now)

        val scheduleApplies =
            status != PowerStatus.RegionEmergency && status != PowerStatus.QueueEmergency
        if (queue != null && scheduleApplies) {
            ScheduleCard(
                today = rangesOn(queue, 0, now),
                tomorrow = rangesOn(queue, 1, now),
                now = now,
            )
        }

        val fetchedAt = entry.fetchedAt
        if (fetchedAt != null) {
            val time = formatDateTime(fetchedAt)
            SecondaryText(
                text = stringResource(
                    if (refreshFailed) R.string.offline_data_from else R.string.data_updated,
                    time,
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }

        if (onAddWidget != null) {
            Button(onClick = onAddWidget, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.add_widget))
            }
        }
    }
}

@Composable
private fun NotificationsRow(
    settings: NotificationSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_notifications), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.notifications), fontWeight = FontWeight.SemiBold)
                SecondaryText(
                    if (settings.enabled) {
                        stringResource(R.string.notifications_before, settings.leadMinutes)
                    } else {
                        stringResource(R.string.notifications_off)
                    },
                )
            }
            Text("›", fontSize = 22.sp, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

@Preview
@Composable
private fun NotificationsRowPreview() {
    SvitloTheme {
        NotificationsRow(NotificationSettings(enabled = true), onClick = {})
    }
}

@Composable
private fun StatusCard(status: PowerStatus, now: Long, modifier: Modifier = Modifier) {
    val colors = statusColors(status, LocalDarkTheme.current)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.background,
        contentColor = colors.content,
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (status) {
                is PowerStatus.On -> {
                    Headline(stringResource(R.string.power_on))
                    val next = status.nextOutage
                    if (next == null) {
                        Text(stringResource(R.string.no_outages_planned))
                    } else {
                        Text(
                            if (isSameDay(now, next.start)) {
                                stringResource(R.string.next_outage)
                            } else {
                                stringResource(R.string.next_outage_on, formatDate(next.start))
                            },
                        )
                        Value("${formatTime(next.start)} – ${formatTime(next.end)}")
                    }
                }

                is PowerStatus.Off -> {
                    Headline(stringResource(R.string.power_off))
                    val until = status.until
                    if (until == null) {
                        Text(stringResource(R.string.return_unknown))
                    } else {
                        Text(stringResource(R.string.power_returns_at))
                        Value(
                            if (isSameDay(now, until)) formatTime(until) else formatDateTime(until),
                        )
                    }
                }

                PowerStatus.RegionEmergency -> Message(
                    stringResource(R.string.region_emergency_title),
                    stringResource(R.string.region_emergency_text),
                )

                PowerStatus.QueueEmergency -> Message(
                    stringResource(R.string.schedule_inactive_title),
                    stringResource(R.string.queue_emergency_text),
                )

                is PowerStatus.AddressEmergency -> Message(
                    stringResource(R.string.emergency_title),
                    status.estimatedEnd?.let {
                        stringResource(R.string.emergency_estimated_end, formatServerTime(it))
                    } ?: stringResource(R.string.return_unknown),
                )

                is PowerStatus.AddressPlanned -> Message(
                    stringResource(R.string.planned_title),
                    stringResource(
                        R.string.planned_period,
                        status.start?.let(::formatServerTime) ?: "—",
                        status.end?.let(::formatServerTime) ?: "—",
                    ),
                )

                PowerStatus.NoSchedule -> Message(
                    stringResource(R.string.no_schedule_title),
                    stringResource(R.string.no_schedule_text),
                )
            }
        }
    }
}

@Composable
private fun Headline(text: String) {
    Text(text, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Value(text: String) {
    Text(text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Message(title: String, text: String) {
    Text(title, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
    Text(text)
}

@Composable
private fun ScheduleCard(
    today: List<TimeRange>,
    tomorrow: List<TimeRange>,
    now: Long,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DayHeader(R.string.today, now)
            Timeline(today, now)
            DayRanges(today)
            DayHeader(R.string.tomorrow, tomorrowOf(now))
            DayRanges(tomorrow)
        }
    }
}

@Composable
private fun ColumnScope.DayRanges(ranges: List<TimeRange>) {
    if (ranges.isEmpty()) {
        Text(stringResource(R.string.no_outages_day))
    }
    ranges.forEach {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.without_power))
            Text(
                "${formatMinutes(it.startMinute)} – ${formatMinutes(it.endMinute)}",
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun DayHeader(label: Int, time: Long) {
    Text("${stringResource(label)}, ${formatDate(time)}", fontWeight = FontWeight.ExtraBold)
}

/** The day from 00:00 to 24:00, with periods without power and the current time marked. */
@Composable
private fun Timeline(ranges: List<TimeRange>, now: Long) {
    val description = stringResource(R.string.timeline_description)
    val colors = timelineColors(LocalDarkTheme.current)
    val calendar = Calendar.getInstance().apply { timeInMillis = now }
    val nowMinute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .semantics { contentDescription = description },
    ) {
        drawRect(colors.on)
        val perMinute = size.width / (24 * 60)
        ranges.forEach {
            drawRect(
                color = colors.off,
                topLeft = Offset(it.startMinute * perMinute, 0f),
                size = Size((it.endMinute - it.startMinute) * perMinute, size.height),
            )
        }
        drawRect(
            color = colors.now,
            topLeft = Offset(nowMinute * perMinute, 0f),
            size = Size(3.dp.toPx(), size.height),
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("00", "06", "12", "18", "24").forEach { SecondaryText(it) }
    }
}

private fun tomorrowOf(now: Long): Long =
    Calendar.getInstance(TimeZone.getDefault()).apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis

@Preview(showBackground = true)
@Composable
private fun MainContentPreview() {
    val response = """
        {"queues":[{"number":"4.2","schedule":{"wednesday":["16:00-18:00"],"thursday":["09:00-12:30"]}}]}
    """
    SvitloTheme {
        MainContent(
            entry = SavedAddress(Address(5, "м. Зразкове", "Прикладна", "3"), response, 0L),
            refreshing = false,
            refreshFailed = false,
            now = System.currentTimeMillis(),
            onOpenAddresses = {},
            onRefresh = {},
            onAddWidget = {},
            notifications = NotificationSettings(),
            onOpenNotifications = {},
            onOpenSettings = {},
        )
    }
}
