package com.opencardiag.ui.settings

import com.google.common.truth.Truth.assertThat
import com.opencardiag.data.AppSettings
import com.opencardiag.data.Appearance
import com.opencardiag.data.DocumentStore
import com.opencardiag.data.ThemeMode
import com.opencardiag.garage.GarageRepository
import com.opencardiag.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

private class FakeSettings : AppSettings {
    override val appearance = MutableStateFlow(Appearance())
    override val remindersEnabled = MutableStateFlow(false)

    override suspend fun setAppearance(appearance: Appearance) {
        this.appearance.value = appearance
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        remindersEnabled.value = enabled
    }
}

private class FakeDocuments : DocumentStore {
    val files = mutableMapOf<String, String>()
    var failing = false

    override suspend fun write(
        uri: String,
        text: String,
    ) {
        if (failing) throw IOException("disk full")
        files[uri] = text
    }

    override suspend fun read(uri: String): String = files[uri] ?: throw IOException("missing")
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()
    private val settings = FakeSettings()
    private val documents = FakeDocuments()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.garage(name: String) =
        GarageRepository(File(folder.root, "$name.json"), StandardTestDispatcher(testScheduler))

    @Test
    fun `theme mode and palette are saved separately`() =
        runTest(dispatcher) {
            val viewModel = SettingsViewModel(settings, garage("g"), documents)
            viewModel.onEvent(SettingsEvent.SetMode(ThemeMode.DARK))
            advanceUntilIdle()
            viewModel.onEvent(SettingsEvent.SetPalette(Palette.ANAR))
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.appearance).isEqualTo(Appearance(ThemeMode.DARK, Palette.ANAR))
        }

    @Test
    fun `a backup moves the garage to another phone after confirmation`() =
        runTest(dispatcher) {
            val source = garage("source")
            source.addVehicle("Pride", odometerKm = 120_000, today = 20_000)
            val exporter = SettingsViewModel(settings, source, documents)
            exporter.onEvent(SettingsEvent.Export("content://backup"))
            advanceUntilIdle()
            assertThat(exporter.uiState.value.message).isEqualTo(SettingsMessage.Exported)

            val target = garage("target")
            val importer = SettingsViewModel(settings, target, documents)
            importer.onEvent(SettingsEvent.ImportPicked("content://backup"))
            advanceUntilIdle()
            // Nothing is replaced until the user confirms.
            assertThat(importer.uiState.value.pendingImport).isEqualTo("content://backup")
            assertThat(target.data.value.vehicles).isEmpty()

            importer.onEvent(SettingsEvent.ConfirmImport)
            advanceUntilIdle()
            assertThat(importer.uiState.value.message).isEqualTo(SettingsMessage.Imported(vehicles = 1, records = 0))
            assertThat(
                target.data.value.vehicles
                    .map { it.name },
            ).containsExactly("Pride")
        }

    @Test
    fun `cancelling an import or a bad file changes nothing`() =
        runTest(dispatcher) {
            val target = garage("t")
            target.addVehicle("Mine", odometerKm = 1_000, today = 20_000)
            val viewModel = SettingsViewModel(settings, target, documents)
            viewModel.onEvent(SettingsEvent.ImportPicked("content://x"))
            viewModel.onEvent(SettingsEvent.CancelImport)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.pendingImport).isNull()

            documents.files["content://photo"] = "not json"
            viewModel.onEvent(SettingsEvent.ImportPicked("content://photo"))
            viewModel.onEvent(SettingsEvent.ConfirmImport)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.message).isEqualTo(SettingsMessage.ImportInvalid)

            viewModel.onEvent(SettingsEvent.ImportPicked("content://gone"))
            viewModel.onEvent(SettingsEvent.ConfirmImport)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.message).isEqualTo(SettingsMessage.ImportFailed)
            assertThat(
                target.data.value.vehicles
                    .map { it.name },
            ).containsExactly("Mine")
        }

    @Test
    fun `a failed export is reported, not thrown`() =
        runTest(dispatcher) {
            documents.failing = true
            val viewModel = SettingsViewModel(settings, garage("g"), documents)
            viewModel.onEvent(SettingsEvent.Export("content://backup"))
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.message).isEqualTo(SettingsMessage.ExportFailed)
            assertThat(viewModel.uiState.value.busy).isFalse()
        }
}
