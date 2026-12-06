package com.opencardiag.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.opencardiag.R
import com.opencardiag.reminders.ReminderNotifier

/**
 * Turning reminders on: explains why notifications are needed, then asks Android for the permission (13 and later).
 * The setting is turned on whatever the answer; when notifications stay blocked the screens say so and link to the
 * system settings, and the reminders still show inside Services.
 */
@Stable
class ReminderControl internal constructor(
    private val blockedState: () -> Boolean,
    private val onToggle: (Boolean) -> Unit,
) {
    /** Notifications are not allowed right now. */
    val blocked: Boolean get() = blockedState()

    fun toggle(enabled: Boolean) = onToggle(enabled)
}

@Composable
fun rememberReminderControl(onSetEnabled: (Boolean) -> Unit): ReminderControl {
    val context = LocalContext.current
    val setEnabled by rememberUpdatedState(onSetEnabled)
    var blocked by remember { mutableStateOf(!ReminderNotifier.canNotify(context)) }
    var explain by rememberSaveable { mutableStateOf(false) }
    // The user may change the permission in system settings and come back.
    LifecycleResumeEffect(Unit) {
        blocked = !ReminderNotifier.canNotify(context)
        onPauseOrDispose {}
    }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            blocked = !granted || !ReminderNotifier.canNotify(context)
            setEnabled(true)
        }
    if (explain) {
        ReminderRationale(
            onContinue = {
                explain = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDismiss = { explain = false },
        )
    }
    return remember(context) {
        ReminderControl(
            blockedState = { blocked },
            onToggle = { enabled ->
                val ask = enabled && blocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                if (ask) explain = true else setEnabled(enabled)
            },
        )
    }
}

@Composable
private fun ReminderRationale(
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_schedule), contentDescription = null) },
        title = { Text(stringResource(R.string.reminders_permission_title)) },
        text = { Text(stringResource(R.string.reminders_permission_body)) },
        confirmButton = { TextButton(onClick = onContinue) { Text(stringResource(R.string.continue_label)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** The system page for this app's notifications. */
fun notificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
