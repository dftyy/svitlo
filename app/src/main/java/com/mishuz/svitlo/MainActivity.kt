package com.mishuz.svitlo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mishuz.svitlo.data.AddressStore
import com.mishuz.svitlo.data.NotificationSettingsStore
import com.mishuz.svitlo.data.OutageApi
import com.mishuz.svitlo.data.addressDataStore
import com.mishuz.svitlo.data.notificationDataStore
import com.mishuz.svitlo.notify.syncNotifications
import com.mishuz.svitlo.ui.AddressPickViewModel
import com.mishuz.svitlo.ui.MainViewModel
import com.mishuz.svitlo.ui.NotificationsViewModel
import com.mishuz.svitlo.ui.SvitloApp
import com.mishuz.svitlo.ui.theme.SvitloTheme
import com.mishuz.svitlo.widget.AddWidgetSheet
import com.mishuz.svitlo.widget.canPinWidgets
import com.mishuz.svitlo.widget.syncUpdates
import com.mishuz.svitlo.widget.updateWidgets
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val repository by lazy { AddressStore(applicationContext.addressDataStore) }

    private val mainViewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(repository, OutageApi()) } }
    }

    private val pickViewModel: AddressPickViewModel by viewModels {
        viewModelFactory { initializer { AddressPickViewModel(repository, OutageApi()) } }
    }

    private val notificationsViewModel: NotificationsViewModel by viewModels {
        viewModelFactory {
            initializer {
                NotificationsViewModel(NotificationSettingsStore(applicationContext.notificationDataStore))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app has a light theme only, so the system bars always use dark icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Widgets show the same saved data, so they are redrawn when it changes.
        lifecycleScope.launch {
            repository.book.collect { updateWidgets(applicationContext) }
        }
        // Notifications depend on the schedule and the settings, background checks on the switch.
        val settings = NotificationSettingsStore(applicationContext.notificationDataStore).settings
            .distinctUntilChanged()
        lifecycleScope.launch {
            combine(repository.book, settings) { book, chosen -> book to chosen }
                .collect { syncNotifications(applicationContext) }
        }
        lifecycleScope.launch {
            settings.map { it.enabled }.distinctUntilChanged()
                .collect { syncUpdates(applicationContext) }
        }
        // For widgets added before, or whose jobs were lost.
        syncUpdates(applicationContext)
        val canAddWidget = canPinWidgets(this)
        setContent {
            SvitloTheme {
                var choosingWidget by rememberSaveable { mutableStateOf(false) }
                SvitloApp(
                    mainViewModel = mainViewModel,
                    pickViewModel = pickViewModel,
                    notificationsViewModel = notificationsViewModel,
                    onAddWidget = { choosingWidget = true }.takeIf { canAddWidget },
                )
                val main by mainViewModel.state.collectAsState()
                val book = main.book
                if (choosingWidget && book != null) {
                    AddWidgetSheet(book, onDismiss = { choosingWidget = false })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.refresh()
        // The permission for notifications may have just been given.
        lifecycleScope.launch { syncNotifications(applicationContext) }
    }
}
