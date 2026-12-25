package com.mishuz.svitlo.notify

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mishuz.svitlo.widget.syncUpdates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives the notification alarm, and the events after which alarms must be set again: a
 * restart, an app update and permission for exact alarms.
 */
class NotificationReceiver : BroadcastReceiver() {

    // The permission event is newer than minSdk; older versions never send it.
    @SuppressLint("InlinedApi")
    override fun onReceive(context: Context, intent: Intent) {
        // The alarm is sent to this class without an action.
        val expected = intent.action == null ||
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!expected) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (intent.action != null) syncUpdates(context.applicationContext)
                syncNotifications(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}
