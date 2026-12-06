package com.opencardiag.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.opencardiag.ui.theme.Palette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Appearance(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: Palette = Palette.FIROUZEH,
)

/** App-wide preferences other than the language, which Android keeps itself. */
interface AppSettings {
    val appearance: Flow<Appearance>

    /** Whether the daily service check may post notifications. Off until the user turns it on. */
    val remindersEnabled: Flow<Boolean>

    suspend fun setAppearance(appearance: Appearance)

    suspend fun setRemindersEnabled(enabled: Boolean)
}

class DataStoreAppSettings(
    private val dataStore: DataStore<Preferences>,
) : AppSettings {
    override val appearance: Flow<Appearance> =
        dataStore.data.map { prefs ->
            Appearance(
                mode = ThemeMode.entries.find { it.name == prefs[MODE] } ?: ThemeMode.SYSTEM,
                palette = Palette.entries.find { it.name == prefs[PALETTE] } ?: Palette.FIROUZEH,
            )
        }

    override val remindersEnabled: Flow<Boolean> = dataStore.data.map { it[REMINDERS] ?: false }

    override suspend fun setAppearance(appearance: Appearance) {
        dataStore.edit {
            it[MODE] = appearance.mode.name
            it[PALETTE] = appearance.palette.name
        }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[REMINDERS] = enabled }
    }

    private companion object {
        val MODE = stringPreferencesKey("theme_mode")
        val PALETTE = stringPreferencesKey("theme_palette")
        val REMINDERS = booleanPreferencesKey("service_reminders")
    }
}
