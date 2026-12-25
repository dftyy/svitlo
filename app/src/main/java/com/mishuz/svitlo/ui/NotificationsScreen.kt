package com.mishuz.svitlo.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.NotificationSettings
import com.mishuz.svitlo.ui.theme.LocalDarkTheme
import com.mishuz.svitlo.ui.theme.SvitloTheme
import com.mishuz.svitlo.ui.theme.statusColors
import com.mishuz.svitlo.domain.PowerStatus

private val QUICK_LEADS = listOf(10, 15, 30, 60)

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    // The window gets the focus back after the permission dialog and the system settings.
    val focused = LocalWindowInfo.current.isWindowFocused
    val permissions = remember(focused) { notificationPermissions(context) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    NotificationsContent(
        settings = settings ?: return,
        permissions = permissions,
        onEnabled = { enabled ->
            viewModel.setEnabled(enabled)
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                request.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onLeadMinutes = viewModel::setLeadMinutes,
        onLeadChange = viewModel::changeLeadMinutes,
        onPowerReturn = viewModel::setPowerReturn,
        onQuietHours = viewModel::setQuietHours,
        onQuietStart = viewModel::setQuietStart,
        onQuietEnd = viewModel::setQuietEnd,
        onOpenNotificationSettings = { openNotificationSettings(context) },
        onOpenAlarmSettings = { openExactAlarmSettings(context) },
        modifier = modifier,
    )
}

@Composable
private fun NotificationsContent(
    settings: NotificationSettings,
    permissions: NotificationPermissions,
    onEnabled: (Boolean) -> Unit,
    onLeadMinutes: (Int) -> Unit,
    onLeadChange: (Int) -> Unit,
    onPowerReturn: (Boolean) -> Unit,
    onQuietHours: (Boolean) -> Unit,
    onQuietStart: (Int) -> Unit,
    onQuietEnd: (Int) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAlarmSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.notifications), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)

        if (settings.enabled) {
            if (!permissions.notifications) {
                Warning(R.string.notifications_blocked, onOpenNotificationSettings)
            }
            if (!permissions.exactAlarms) {
                Warning(R.string.exact_alarms_blocked, onOpenAlarmSettings)
            }
        }

        Card {
            SwitchRow(R.string.notifications, R.string.notifications_hint, settings.enabled, onEnabled)
        }
        if (!settings.enabled) return@Column

        LeadTime(settings.leadMinutes, onLeadMinutes, onLeadChange)
        Card {
            SwitchRow(R.string.power_return, R.string.power_return_hint, settings.powerReturn, onPowerReturn)
        }
        Card {
            SwitchRow(R.string.quiet_hours, R.string.quiet_hours_hint, settings.quietHours, onQuietHours)
            if (settings.quietHours) {
                QuietTimes(settings, onQuietStart, onQuietEnd)
            }
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
private fun SwitchRow(title: Int, hint: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), fontWeight = FontWeight.SemiBold)
            SecondaryText(stringResource(hint))
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Warning(text: Int, onOpenSettings: () -> Unit) {
    val colors = statusColors(PowerStatus.NoSchedule, LocalDarkTheme.current)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.background,
        contentColor = colors.content,
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(text), fontWeight = FontWeight.SemiBold)
            Button(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
        }
    }
}

@Composable
private fun LeadTime(minutes: Int, onSelect: (Int) -> Unit, onChange: (Int) -> Unit) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SecondaryText(stringResource(R.string.warn_before))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    text = "−",
                    description = R.string.decrease_minutes,
                    enabled = minutes > NotificationSettings.MIN_LEAD,
                    onClick = { onChange(-NotificationSettings.LEAD_STEP) },
                )
                Text(
                    stringResource(R.string.minutes_short, minutes),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                StepButton(
                    text = "+",
                    description = R.string.increase_minutes,
                    enabled = minutes < NotificationSettings.MAX_LEAD,
                    onClick = { onChange(NotificationSettings.LEAD_STEP) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QUICK_LEADS.forEach {
                    FilterChip(
                        selected = it == minutes,
                        onClick = { onSelect(it) },
                        label = { Text("$it") },
                    )
                }
            }
        }
    }
}

@Composable
private fun StepButton(text: String, description: Int, enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(description)
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(56.dp).semantics { contentDescription = label },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) {
        Text(text, fontSize = 28.sp)
    }
}

private enum class QuietTime { START, END }

@Composable
private fun QuietTimes(
    settings: NotificationSettings,
    onStart: (Int) -> Unit,
    onEnd: (Int) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<QuietTime?>(null) }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TimeButton(R.string.quiet_from, settings.quietStart, Modifier.weight(1f)) {
            editing = QuietTime.START
        }
        TimeButton(R.string.quiet_to, settings.quietEnd, Modifier.weight(1f)) {
            editing = QuietTime.END
        }
    }

    when (editing) {
        QuietTime.START -> TimeDialog(
            title = R.string.quiet_start_title,
            initial = settings.quietStart,
            unavailable = settings.quietEnd,
            onConfirm = onStart,
            onDismiss = { editing = null },
        )

        QuietTime.END -> TimeDialog(
            title = R.string.quiet_end_title,
            initial = settings.quietEnd,
            unavailable = settings.quietStart,
            onConfirm = onEnd,
            onDismiss = { editing = null },
        )

        null -> Unit
    }
}

@Composable
private fun TimeButton(label: Int, minute: Int, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SecondaryText(stringResource(label))
            Text(formatMinutes(minute), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** A 24-hour clock. The time [unavailable] cannot be confirmed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(
    title: Int,
    initial: Int,
    unavailable: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initial / 60, initial % 60, is24Hour = true)
    val selected = state.hour * 60 + state.minute
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TimePicker(state, layoutType = TimePickerLayoutType.Vertical)
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected != unavailable,
                onClick = {
                    onConfirm(selected)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun NotificationsContentPreview() {
    SvitloTheme {
        NotificationsContent(
            settings = NotificationSettings(enabled = true, quietHours = true),
            permissions = NotificationPermissions(exactAlarms = false),
            onEnabled = {},
            onLeadMinutes = {},
            onLeadChange = {},
            onPowerReturn = {},
            onQuietHours = {},
            onQuietStart = {},
            onQuietEnd = {},
            onOpenNotificationSettings = {},
            onOpenAlarmSettings = {},
        )
    }
}
