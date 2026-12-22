package it.casachiara.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "casachiara_settings")

data class AppSettings(
    val notificationsEnabled: Boolean = false,
    val defaultReminderDays: Int = 3,
    val darkModeEnabled: Boolean = false
)

class SettingsManager(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            notificationsEnabled = preferences[NotificationsEnabled] ?: false,
            defaultReminderDays = preferences[DefaultReminderDays] ?: 3,
            darkModeEnabled = preferences[DarkModeEnabled] ?: false
        )
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[NotificationsEnabled] = enabled
        }
    }

    suspend fun setDefaultReminderDays(days: Int) {
        require(days in 0..30)
        dataStore.edit { preferences ->
            preferences[DefaultReminderDays] = days
        }
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DarkModeEnabled] = enabled
        }
    }

    private companion object {
        val NotificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val DefaultReminderDays = intPreferencesKey("default_reminder_days")
        val DarkModeEnabled = booleanPreferencesKey("dark_mode_enabled")
    }
}
