package com.opencardiag.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opencardiag.R
import com.opencardiag.data.FileLogStore
import com.opencardiag.ui.theme.Spacing

private data class TabSpec(
    val tab: MainTab,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
)

private val Tabs =
    listOf(
        TabSpec(MainTab.LIVE, R.string.tab_live, R.drawable.ic_dashboard),
        TabSpec(MainTab.DTC, R.string.tab_dtc, R.drawable.ic_warning),
    )

/** From this width (landscape phones, tablets) the tabs move to a side rail, leaving more height for data. */
private val RailMinWidth = 600.dp

@Composable
fun OcdApp(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    var showPortGuide by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            onEvent(MainEvent.RefreshAdapters)
        }
    val requestPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }
    // Bluetooth may have been switched on or an adapter paired while the app was in the background.
    LifecycleResumeEffect(Unit) {
        onEvent(MainEvent.RefreshAdapters)
        onPauseOrDispose { }
    }
    ShareLogEffect(state.shareLogUri, onHandled = { onEvent(MainEvent.LogShareHandled) })

    val snackbarHostState = remember { SnackbarHostState() }
    val messageText =
        when (state.message) {
            UserMessage.CODES_CLEARED -> stringResource(R.string.codes_cleared)
            UserMessage.CLEAR_FAILED -> stringResource(R.string.clear_failed)
            UserMessage.CLEAR_NOT_SUPPORTED -> stringResource(R.string.clear_not_supported)
            UserMessage.LOG_SAVE_FAILED -> stringResource(R.string.log_save_failed)
            null -> null
        }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onEvent(MainEvent.MessageShown)
        }
    }
    val snackbarHost = @Composable { SnackbarHost(snackbarHostState) }

    val connection = state.connection
    when {
        connection is ConnectionUi.Connected -> {
            ConnectedScaffold(state, connection, onEvent, snackbarHost, modifier)
        }

        showPortGuide -> {
            Scaffold(modifier = modifier) { padding ->
                PortGuideScreen(onBack = { showPortGuide = false }, modifier = Modifier.padding(padding))
            }
        }

        else -> {
            Scaffold(modifier = modifier, snackbarHost = snackbarHost) { padding ->
                ConnectContent(
                    state = state,
                    onEvent = onEvent,
                    onRequestPermission = requestPermission,
                    onShowPortGuide = { showPortGuide = true },
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
}

@Composable
private fun ConnectedScaffold(
    state: MainUiState,
    connection: ConnectionUi.Connected,
    onEvent: (MainEvent) -> Unit,
    snackbarHost: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= RailMinWidth
        Scaffold(
            topBar = {
                ConnectionBar(
                    connection,
                    onShareLog = { onEvent(MainEvent.ShareLog) },
                    onDisconnect = { onEvent(MainEvent.Disconnect) },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        Tabs.forEach { spec ->
                            NavigationBarItem(
                                selected = state.tab == spec.tab,
                                onClick = { onEvent(MainEvent.SelectTab(spec.tab)) },
                                icon = { Icon(painterResource(spec.icon), contentDescription = null) },
                                label = { Text(stringResource(spec.label)) },
                            )
                        }
                    }
                }
            },
            snackbarHost = snackbarHost,
        ) { padding ->
            Row(modifier = Modifier.padding(padding)) {
                // In the right-to-left layout the rail sits on the right, where the tabs start.
                if (useRail) {
                    NavigationRail(windowInsets = WindowInsets(0)) {
                        Tabs.forEach { spec ->
                            NavigationRailItem(
                                selected = state.tab == spec.tab,
                                onClick = { onEvent(MainEvent.SelectTab(spec.tab)) },
                                icon = { Icon(painterResource(spec.icon), contentDescription = null) },
                                label = { Text(stringResource(spec.label)) },
                            )
                        }
                    }
                }
                val contentModifier = Modifier.weight(1f)
                when (state.tab) {
                    MainTab.LIVE -> LiveScreen(state, onEvent, contentModifier)
                    MainTab.DTC -> DtcContent(state.dtc, state.showClearConfirm, onEvent, contentModifier)
                }
            }
        }
    }
}

/** Always-visible connection status, so the user knows the data is live. */
@Composable
private fun ConnectionBar(
    connection: ConnectionUi.Connected,
    onShareLog: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier =
                Modifier
                    // Top and sides: in landscape the navigation bar or a camera cutout can sit at either side.
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ).padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val isDemo = connection.adapterName == null
            Icon(
                painterResource(if (isDemo) R.drawable.ic_car else R.drawable.ic_bluetooth),
                contentDescription = null,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        stringResource(
                            R.string.status_connected,
                            connection.adapterName ?: stringResource(R.string.demo_adapter_name),
                        ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.status_protocol, connection.protocolName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShareLog) {
                Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(R.string.share_log))
            }
            OutlinedButton(onClick = onDisconnect) { Text(stringResource(R.string.disconnect)) }
        }
    }
}

/** Hands a saved log to the system share sheet once, then reports it handled. */
@Composable
private fun ShareLogEffect(
    uri: String?,
    onHandled: () -> Unit,
) {
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.share_log)
    LaunchedEffect(uri) {
        if (uri == null) return@LaunchedEffect
        try {
            context.startActivity(FileLogStore.shareIntent(uri, chooserTitle))
        } catch (ignored: ActivityNotFoundException) {
            // No app can receive it; nothing else to do.
        }
        onHandled()
    }
}
