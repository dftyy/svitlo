package com.mishuz.svitlo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mishuz.svitlo.data.NotificationSettings

private enum class Screen { MAIN, ADDRESSES, NEW_ADDRESS, NOTIFICATIONS, SETTINGS }

@Composable
fun SvitloApp(
    mainViewModel: MainViewModel,
    pickViewModel: AddressPickViewModel,
    notificationsViewModel: NotificationsViewModel,
    settingsViewModel: SettingsViewModel,
    onAddWidget: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }
    val main by mainViewModel.state.collectAsState()
    val book = main.book
    val notifications by notificationsViewModel.settings.collectAsState()

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        val content = Modifier.padding(innerPadding).imePadding()
        if (book == null) return@Scaffold

        // Without a saved address there is nothing else to show.
        val noAddress = book.addresses.isEmpty()
        val current = if (noAddress) Screen.NEW_ADDRESS else screen

        BackHandler(enabled = !noAddress && current != Screen.MAIN) {
            pickViewModel.reset()
            screen = Screen.MAIN
        }

        when (current) {
            Screen.MAIN -> MainScreen(
                state = main,
                onOpenAddresses = { screen = Screen.ADDRESSES },
                onRefresh = mainViewModel::refresh,
                onAddWidget = onAddWidget,
                onOpenSettings = { screen = Screen.SETTINGS },
                notifications = notifications ?: NotificationSettings(),
                onOpenNotifications = { screen = Screen.NOTIFICATIONS },
                modifier = content,
            )

            Screen.ADDRESSES -> AddressListScreen(
                book = book,
                onSelect = {
                    mainViewModel.setActive(it)
                    screen = Screen.MAIN
                },
                onDelete = mainViewModel::delete,
                onAdd = { screen = Screen.NEW_ADDRESS },
                modifier = content,
            )

            Screen.NOTIFICATIONS -> NotificationsScreen(notificationsViewModel, modifier = content)

            Screen.SETTINGS -> {
                val theme by settingsViewModel.theme.collectAsState()
                SettingsScreen(theme, settingsViewModel::setTheme, modifier = content)
            }

            Screen.NEW_ADDRESS -> {
                val pick by pickViewModel.state.collectAsState()
                LaunchedEffect(Unit) { pickViewModel.start() }
                AddressPickScreen(
                    state = pick,
                    onRegion = pickViewModel::selectRegion,
                    onCity = pickViewModel::selectCity,
                    onStreet = pickViewModel::selectStreet,
                    onHouse = pickViewModel::selectHouse,
                    onRetry = pickViewModel::retry,
                    onSave = { pickViewModel.save { screen = Screen.MAIN } },
                    modifier = content,
                )
            }
        }
    }
}
