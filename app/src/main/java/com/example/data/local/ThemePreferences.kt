package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "physio_prefs")

enum class ThemeModePreference(val wire: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromWire(value: String?): ThemeModePreference =
            entries.firstOrNull { it.wire == value } ?: SYSTEM
    }
}

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val secondsPerQuestionKey = intPreferencesKey("seconds_per_question")
    private val hasSeenWelcomeBannerKey = booleanPreferencesKey("seen_welcome")

    val themeMode: Flow<ThemeModePreference> = context.dataStore.data.map { prefs ->
        ThemeModePreference.fromWire(prefs[themeModeKey])
    }

    val secondsPerQuestion: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[secondsPerQuestionKey] ?: 90
    }

    suspend fun setThemeMode(mode: ThemeModePreference) {
        context.dataStore.edit { it[themeModeKey] = mode.wire }
    }

    suspend fun setSecondsPerQuestion(seconds: Int) {
        context.dataStore.edit { it[secondsPerQuestionKey] = seconds.coerceIn(30, 180) }
    }

    suspend fun markWelcomeSeen() {
        context.dataStore.edit { it[hasSeenWelcomeBannerKey] = true }
    }
}
