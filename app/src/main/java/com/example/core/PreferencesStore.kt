package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "boston_phonk_prefs")

data class LocalPrefs(
    val darkMode: Boolean = true,
    val accentTheme: AccentTheme = AccentTheme.CRIMSON,
    val notificationsEnabled: Boolean = true,
    val bassVisualizerEnabled: Boolean = true,
)

class PreferencesStore(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyAccent = stringPreferencesKey("accent_theme")
    private val keyNotifications = booleanPreferencesKey("notifications_enabled")
    private val keyBass = booleanPreferencesKey("bass_visualizer_enabled")

    val prefsFlow: Flow<LocalPrefs> = context.dataStore.data.map { prefs ->
        LocalPrefs(
            darkMode = prefs[keyDarkMode] ?: true,
            accentTheme = AccentTheme.fromRaw(prefs[keyAccent]),
            notificationsEnabled = prefs[keyNotifications] ?: true,
            bassVisualizerEnabled = prefs[keyBass] ?: true,
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun setAccentTheme(theme: AccentTheme) {
        context.dataStore.edit { it[keyAccent] = theme.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keyNotifications] = enabled }
    }

    suspend fun setBassVisualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keyBass] = enabled }
    }
}
