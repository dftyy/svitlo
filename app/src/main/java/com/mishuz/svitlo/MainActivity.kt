package com.mishuz.svitlo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mishuz.svitlo.data.AddressStore
import com.mishuz.svitlo.data.OutageApi
import com.mishuz.svitlo.data.addressDataStore
import com.mishuz.svitlo.ui.AddressPickViewModel
import com.mishuz.svitlo.ui.MainViewModel
import com.mishuz.svitlo.ui.SvitloApp
import com.mishuz.svitlo.ui.theme.SvitloTheme

class MainActivity : ComponentActivity() {

    private val repository by lazy { AddressStore(applicationContext.addressDataStore) }

    private val mainViewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(repository, OutageApi()) } }
    }

    private val pickViewModel: AddressPickViewModel by viewModels {
        viewModelFactory { initializer { AddressPickViewModel(repository, OutageApi()) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app has a light theme only, so the system bars always use dark icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            SvitloTheme {
                SvitloApp(mainViewModel, pickViewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.refresh()
    }
}
