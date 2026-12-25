package space.sawn.reminder.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class ThemePreference { SYSTEM, LIGHT, DARK }

class SettingsStore(private val context: Context) {
    private val showMedicationNamesKey = booleanPreferencesKey("show_medication_names")
    private val themePreferenceKey = stringPreferencesKey("theme_preference")
    private val showCompanionKey = booleanPreferencesKey("show_companion")

    val showMedicationNames: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[showMedicationNamesKey] ?: false
    }

    val showCompanion: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[showCompanionKey] ?: false
    }

    val themePreference: Flow<ThemePreference> = context.settingsDataStore.data.map { preferences ->
        preferences[themePreferenceKey]?.let { value ->
            ThemePreference.entries.firstOrNull { it.name == value }
        } ?: ThemePreference.SYSTEM
    }

    suspend fun setShowMedicationNames(show: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[showMedicationNamesKey] = show
        }
    }

    suspend fun setShowCompanion(show: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[showCompanionKey] = show
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.settingsDataStore.edit { preferences ->
            preferences[themePreferenceKey] = theme.name
        }
    }
}
