package com.opencardiag.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opencardiag.data.AppSettings
import com.opencardiag.data.Appearance
import com.opencardiag.data.DocumentStore
import com.opencardiag.data.ThemeMode
import com.opencardiag.garage.GarageRepository
import com.opencardiag.garage.ImportResult
import com.opencardiag.ui.theme.Palette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface SettingsMessage {
    data object Exported : SettingsMessage

    data object ExportFailed : SettingsMessage

    data class Imported(
        val vehicles: Int,
        val records: Int,
    ) : SettingsMessage

    data object ImportInvalid : SettingsMessage

    /** The picked file could not be read. */
    data object ImportFailed : SettingsMessage

    data object ImportTooNew : SettingsMessage
}

data class SettingsUiState(
    val appearance: Appearance = Appearance(),
    val remindersEnabled: Boolean = false,
    val currency: String? = null,
    val vehicleCount: Int = 0,
    /** A picked backup waiting for the user to confirm that it replaces the garage. */
    val pendingImport: String? = null,
    val busy: Boolean = false,
    val message: SettingsMessage? = null,
)

sealed interface SettingsEvent {
    data class SetMode(
        val mode: ThemeMode,
    ) : SettingsEvent

    data class SetPalette(
        val palette: Palette,
    ) : SettingsEvent

    data class SetReminders(
        val enabled: Boolean,
    ) : SettingsEvent

    data class SetCurrency(
        val currency: String,
    ) : SettingsEvent

    data class Export(
        val uri: String,
    ) : SettingsEvent

    data class ImportPicked(
        val uri: String,
    ) : SettingsEvent

    data object ConfirmImport : SettingsEvent

    data object CancelImport : SettingsEvent

    data object MessageShown : SettingsEvent
}

class SettingsViewModel(
    private val settings: AppSettings,
    private val garage: GarageRepository,
    private val documents: DocumentStore,
) : ViewModel() {
    private data class Local(
        val pendingImport: String? = null,
        val busy: Boolean = false,
        val message: SettingsMessage? = null,
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<SettingsUiState> =
        combine(settings.appearance, settings.remindersEnabled, garage.data, local) { appearance, reminders, data, l ->
            SettingsUiState(
                appearance = appearance,
                remindersEnabled = reminders,
                currency = data.currency,
                vehicleCount = data.vehicles.size,
                pendingImport = l.pendingImport,
                busy = l.busy,
                message = l.message,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    init {
        viewModelScope.launch { garage.load() }
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetMode -> {
                launch {
                    settings.setAppearance(
                        uiState.value.appearance.copy(mode = event.mode),
                    )
                }
            }

            is SettingsEvent.SetPalette -> {
                launch {
                    settings.setAppearance(
                        uiState.value.appearance.copy(palette = event.palette),
                    )
                }
            }

            is SettingsEvent.SetReminders -> {
                launch { settings.setRemindersEnabled(event.enabled) }
            }

            is SettingsEvent.SetCurrency -> {
                launch { garage.setCurrency(event.currency) }
            }

            is SettingsEvent.Export -> {
                export(event.uri)
            }

            is SettingsEvent.ImportPicked -> {
                local.update { it.copy(pendingImport = event.uri) }
            }

            SettingsEvent.ConfirmImport -> {
                import()
            }

            SettingsEvent.CancelImport -> {
                local.update { it.copy(pendingImport = null) }
            }

            SettingsEvent.MessageShown -> {
                local.update { it.copy(message = null) }
            }
        }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private fun export(uri: String) =
        busy(onError = SettingsMessage.ExportFailed) {
            garage.load()
            documents.write(uri, garage.export())
            SettingsMessage.Exported
        }

    private fun import() {
        val uri = local.value.pendingImport ?: return
        local.update { it.copy(pendingImport = null) }
        busy(onError = SettingsMessage.ImportFailed) {
            when (val result = garage.import(documents.read(uri))) {
                is ImportResult.Imported -> SettingsMessage.Imported(result.vehicles, result.records)
                ImportResult.Invalid -> SettingsMessage.ImportInvalid
                ImportResult.TooNew -> SettingsMessage.ImportTooNew
            }
        }
    }

    /** Runs a backup step; a file that can't be read or written becomes [onError] instead of a crash. */
    private fun busy(
        onError: SettingsMessage,
        block: suspend () -> SettingsMessage,
    ) {
        local.update { it.copy(busy = true) }
        viewModelScope.launch {
            val message =
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: IOException) {
                    onError
                } catch (_: SecurityException) {
                    onError
                } catch (_: IllegalArgumentException) {
                    onError
                }
            local.update { it.copy(busy = false, message = message) }
        }
    }
}
