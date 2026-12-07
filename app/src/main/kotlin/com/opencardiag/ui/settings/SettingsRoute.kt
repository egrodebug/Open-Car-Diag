package com.opencardiag.ui.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opencardiag.R
import com.opencardiag.data.LanguageSettings
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val BACKUP_MIME = "application/json"

/** Settings wired to the Activity: file pickers, the app language and the notification permission. */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    reminders: ReminderControl,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val language = remember(context) { LanguageSettings.get(context) }
    val scope = rememberCoroutineScope()
    val mailSubject = stringResource(R.string.contact_mail_subject)
    val noMailApp = stringResource(R.string.contact_no_mail_app)
    val copied = stringResource(R.string.contact_copied)
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME)) { uri ->
            if (uri != null) viewModel.onEvent(SettingsEvent.Export(uri.toString()))
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onEvent(SettingsEvent.ImportPicked(uri.toString()))
        }
    SettingsContent(
        state = state,
        onEvent = viewModel::onEvent,
        language = language,
        notificationsBlocked = state.remindersEnabled && reminders.blocked,
        actions =
            SettingsActions(
                onLanguage = { chosen ->
                    if (chosen != language) {
                        LanguageSettings.set(context, chosen)
                        // Android 13+ recreates the screen itself.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) (context as? Activity)?.recreate()
                    }
                },
                onReminders = reminders::toggle,
                onOpenNotificationSettings = { context.startActivity(notificationSettingsIntent(context)) },
                // ISO date: ASCII digits whatever the app language, so the name sorts and travels well.
                onExport = { exportLauncher.launch("open-car-diag-backup-${LocalDate.now()}.json") },
                onImport = { importLauncher.launch(arrayOf(BACKUP_MIME, "text/plain", "application/octet-stream")) },
                onEmail = {
                    try {
                        context.startActivity(Contact.mailIntent(mailSubject, Contact.mailBody(context)))
                    } catch (ignored: ActivityNotFoundException) {
                        scope.launch { snackbarHostState.showSnackbar(noMailApp) }
                    }
                },
                onCopyEmail = {
                    context
                        .getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText(mailSubject, Contact.EMAIL))
                    // Android 13+ confirms a copy itself; older versions show nothing.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { snackbarHostState.showSnackbar(copied) }
                    }
                },
            ),
        modifier = modifier,
    )
    if (state.pendingImport != null) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(SettingsEvent.CancelImport) },
            title = { Text(stringResource(R.string.backup_confirm_title)) },
            text = { Text(stringResource(R.string.backup_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.onEvent(SettingsEvent.ConfirmImport) }) {
                    Text(stringResource(R.string.backup_replace), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(SettingsEvent.CancelImport) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    SettingsSnackbar(state.message, snackbarHostState, onShown = { viewModel.onEvent(SettingsEvent.MessageShown) })
}

@Composable
private fun SettingsSnackbar(
    message: SettingsMessage?,
    hostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val text =
        when (message) {
            null -> null
            SettingsMessage.Exported -> stringResource(R.string.backup_exported)
            SettingsMessage.ExportFailed -> stringResource(R.string.backup_export_failed)
            is SettingsMessage.Imported -> stringResource(R.string.backup_imported, message.vehicles, message.records)
            SettingsMessage.ImportInvalid -> stringResource(R.string.backup_invalid)
            SettingsMessage.ImportTooNew -> stringResource(R.string.backup_too_new)
            SettingsMessage.ImportFailed -> stringResource(R.string.backup_read_failed)
        }
    // Shown in its own scope: marking the message shown changes this effect's key, which would cancel it mid-show.
    val scope = rememberCoroutineScope()
    LaunchedEffect(message) {
        if (text != null) {
            scope.launch { hostState.showSnackbar(text) }
            onShown()
        }
    }
}
