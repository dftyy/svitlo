package com.mishuz.svitlo.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mishuz.svitlo.MainActivity
import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.AddressStore
import com.mishuz.svitlo.data.NotificationSettingsStore
import com.mishuz.svitlo.data.OutageParser
import com.mishuz.svitlo.data.SavedAddress
import com.mishuz.svitlo.data.addressDataStore
import com.mishuz.svitlo.data.notificationDataStore
import com.mishuz.svitlo.domain.Notice
import com.mishuz.svitlo.domain.NoticeKind
import com.mishuz.svitlo.domain.notices
import com.mishuz.svitlo.ui.formatDateTime
import com.mishuz.svitlo.ui.formatTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val CHANNEL = "outages"

// Several events can ask for a sync at once, and a notification must be sent once.
private val lock = Mutex()

/**
 * Sends the notifications that are due and sets an alarm for the next one. It works from the
 * saved schedule and settings, so it can be called after any change.
 */
suspend fun syncNotifications(context: Context) = lock.withLock {
    val app = context.applicationContext
    val store = NotificationSettingsStore(app.notificationDataStore)
    val entry = AddressStore(app.addressDataStore).book.first().activeEntry
    val result = OutageParser.parseSaved(entry?.response)
    val now = System.currentTimeMillis()
    val planned = if (result == null) emptyList() else notices(result, store.settings.first(), now)

    if (entry != null && NotificationManagerCompat.from(app).areNotificationsEnabled()) {
        val sent = store.sent()
        val due = planned.filter { it.at <= now }.associateBy { key(entry, it) } - sent
        due.values.filterNot { it.silent }.forEach { show(app, it, entry, now) }
        if (due.isNotEmpty()) store.markSent(due.keys, now)
    }
    setAlarm(app, planned.filter { it.at > now && !it.silent }.minOfOrNull { it.at })
}

private fun key(entry: SavedAddress, notice: Notice): String {
    val address = entry.address
    return "${notice.eventTime}|${notice.kind}|${address.regionId}/${address.city}/" +
        "${address.street}/${address.house}"
}

private fun setAlarm(context: Context, at: Long?) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, NotificationReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    when {
        at == null -> alarms.cancel(intent)

        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms() ->
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)

        else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    }
}

private fun show(context: Context, notice: Notice, entry: SavedAddress, now: Long) {
    val title: String
    var text: String
    if (notice.kind == NoticeKind.OUTAGE) {
        // Rounded up, so that an alarm a moment late still says the chosen number.
        val minutes = ((notice.start - now + 59_999) / 60_000).toInt()
        title = context.getString(R.string.notice_outage_title, formatTime(notice.start))
        text = context.getString(R.string.notice_outage_in, minutes)
        notice.end?.let { text = context.getString(R.string.notice_outage_until, text, formatTime(it)) }
    } else {
        title = context.getString(R.string.notice_return_title)
        text = context.getString(R.string.notice_return_text, formatTime(notice.eventTime))
    }
    val fetchedAt = entry.fetchedAt
    if (entry.failed && fetchedAt != null) {
        text = context.getString(R.string.notice_offline, text, formatDateTime(fetchedAt))
    }

    val manager = NotificationManagerCompat.from(context)
    manager.createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName(context.getString(R.string.notice_channel))
            .build(),
    )
    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_outage)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    try {
        // A newer notification of the same kind replaces the older one.
        manager.notify(notice.kind.ordinal + 1, notification)
    } catch (_: SecurityException) {
        // The permission was taken away just now.
    }
}
