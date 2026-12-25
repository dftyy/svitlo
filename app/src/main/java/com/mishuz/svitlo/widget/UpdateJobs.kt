package com.mishuz.svitlo.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mishuz.svitlo.data.AddressStore
import com.mishuz.svitlo.data.NotificationSettingsStore
import com.mishuz.svitlo.data.OutageApi
import com.mishuz.svitlo.data.addressDataStore
import com.mishuz.svitlo.data.notificationDataStore
import com.mishuz.svitlo.data.refreshSchedule
import com.mishuz.svitlo.notify.syncNotifications
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private const val REFRESH_WORK = "refresh-schedule"
private const val REDRAW_WORK = "redraw-widgets"
private const val REFRESH_MINUTES = 15L

/**
 * Checks the schedule in the background while there is a widget or notifications are on, and
 * redraws the widgets while there are any.
 */
fun syncUpdates(context: Context) {
    val work = WorkManager.getInstance(context)
    val widgets = hasWidgets(context)
    // A short read of a small file, needed here because widget events do not wait.
    val notifications = runBlocking {
        NotificationSettingsStore(context.applicationContext.notificationDataStore).settings.first().enabled
    }
    if (widgets || notifications) {
        work.enqueueUniquePeriodicWork(
            REFRESH_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<RefreshWorker>(REFRESH_MINUTES, TimeUnit.MINUTES).build(),
        )
    } else {
        work.cancelUniqueWork(REFRESH_WORK)
    }
    if (widgets) {
        scheduleRedraw(context, ExistingWorkPolicy.REPLACE)
    } else {
        work.cancelUniqueWork(REDRAW_WORK)
    }
}

private fun hasWidgets(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    return listOf(LargeStatusWidgetReceiver::class.java, SmallStatusWidgetReceiver::class.java)
        .any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
}

private fun scheduleRedraw(context: Context, policy: ExistingWorkPolicy) {
    val request = OneTimeWorkRequestBuilder<RedrawWorker>()
        .setInitialDelay(millisToNextHalfHour(System.currentTimeMillis()), TimeUnit.MILLISECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(REDRAW_WORK, policy, request)
}

/** Outages start and end on the hour or half hour, in the device's time zone. */
internal fun millisToNextHalfHour(now: Long): Long {
    val calendar = Calendar.getInstance().apply { timeInMillis = now }
    val passed = TimeUnit.MINUTES.toMillis(calendar.get(Calendar.MINUTE) % 30L) +
        TimeUnit.SECONDS.toMillis(calendar.get(Calendar.SECOND).toLong()) +
        calendar.get(Calendar.MILLISECOND)
    return TimeUnit.MINUTES.toMillis(30) - passed
}

/**
 * Requests the schedule of the active address. It has no network constraint, so that
 * without a connection the widgets are still redrawn and marked as out of date.
 */
class RefreshWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val repository = AddressStore(applicationContext.addressDataStore)
        repository.book.first().active?.let { refreshSchedule(it, repository, OutageApi()) }
        updateWidgets(applicationContext)
        syncNotifications(applicationContext)
        return Result.success()
    }
}

/** Redraws the widgets from the saved schedule, then schedules the next redraw. */
class RedrawWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        updateWidgets(applicationContext)
        // Replacing would cancel this run, so the next one is appended to it.
        scheduleRedraw(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}

/** Redraws the widgets and resets the alarms when the time or the time zone changes. */
class TimeChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIME_CHANGED &&
            intent.action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                updateWidgets(context.applicationContext)
                syncUpdates(context.applicationContext)
                syncNotifications(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}
