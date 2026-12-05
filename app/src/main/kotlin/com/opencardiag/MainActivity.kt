package com.opencardiag

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.opencardiag.ui.MainViewModel
import com.opencardiag.ui.OcdApp
import com.opencardiag.ui.theme.OcdTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as OcdApplication
        val factory =
            viewModelFactory {
                initializer {
                    MainViewModel(
                        transportFactory = app.transportFactory,
                        dashboardSettings = app.dashboardSettings,
                        logStore = app.logStore,
                        externalScope = app.applicationScope,
                        clock = SystemClock::elapsedRealtime,
                    )
                }
            }
        setContent {
            OcdTheme {
                OcdApp(viewModel = viewModel(factory = factory))
            }
        }
    }
}
