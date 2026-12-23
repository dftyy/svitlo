package com.mishuz.svitlo.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mishuz.svitlo.R

/** Whether the app can ask the launcher to add a widget: Android 8 and a launcher that allows it. */
fun canPinWidgets(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

private fun pinWidget(context: Context, receiver: Class<*>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AppWidgetManager.getInstance(context)
            .requestPinAppWidget(ComponentName(context, receiver), null, null)
    }
}

@Composable
fun AddWidgetDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current

    @Composable
    fun Choice(label: Int, receiver: Class<*>) {
        TextButton(
            onClick = {
                pinWidget(context, receiver)
                onDismiss()
            },
        ) {
            Text(stringResource(label))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_widget)) },
        text = {
            Column {
                Choice(R.string.widget_large, LargeStatusWidgetReceiver::class.java)
                Choice(R.string.widget_small, SmallStatusWidgetReceiver::class.java)
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
