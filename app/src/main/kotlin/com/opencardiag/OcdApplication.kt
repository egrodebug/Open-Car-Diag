package com.opencardiag

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.opencardiag.data.BluetoothTransportFactory
import com.opencardiag.data.DashboardSettings
import com.opencardiag.data.DataStoreDashboardSettings
import com.opencardiag.data.FileLogStore
import com.opencardiag.data.LogStore
import com.opencardiag.data.TransportFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The one DataStore for app settings; a second instance on the same file would corrupt it. */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Manual dependency container. Small enough not to need Hilt yet; switch when there are more than a handful of
 * dependencies or a second screen-level ViewModel.
 */
class OcdApplication : Application() {
    /** Work that must finish even when a screen goes away, such as closing the Bluetooth socket. */
    val applicationScope: CoroutineScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    val transportFactory: TransportFactory by lazy { BluetoothTransportFactory(this, Dispatchers.IO) }

    val dashboardSettings: DashboardSettings by lazy { DataStoreDashboardSettings(settingsDataStore) }

    val logStore: LogStore by lazy { FileLogStore(this, Dispatchers.IO) }
}
