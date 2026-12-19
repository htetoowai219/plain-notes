package com.plainsuite.plainnotes.data.preferences

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "plain_notes_prefs")

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_CLEAR_COMPLETED_TASKS = booleanPreferencesKey("auto_clear_completed_tasks")
        val WELCOME_NOTE_SEEDED = booleanPreferencesKey("welcome_note_seeded")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        when {
            raw != null -> runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
            prefs.contains(Keys.IS_DARK_THEME) -> {
                if (prefs[Keys.IS_DARK_THEME] == true) ThemeMode.DARK else ThemeMode.LIGHT
            }
            else -> ThemeMode.SYSTEM
        }
    }

    val autoClearCompletedTasks: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_CLEAR_COMPLETED_TASKS] ?: true
    }

    fun isSystemDark(): Boolean {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMask == Configuration.UI_MODE_NIGHT_YES
    }

    suspend fun getIsDarkThemeSnapshot(): Boolean {
        return when (themeMode.first()) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemDark()
        }
    }

    suspend fun getAutoClearSnapshot(): Boolean = autoClearCompletedTasks.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAutoClearCompletedTasks(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CLEAR_COMPLETED_TASKS] = enabled
        }
    }

    suspend fun isWelcomeNoteSeeded(): Boolean {
        return context.dataStore.data.map { prefs ->
            prefs[Keys.WELCOME_NOTE_SEEDED] ?: false
        }.first()
    }

    suspend fun markWelcomeNoteSeeded() {
        context.dataStore.edit { prefs ->
            prefs[Keys.WELCOME_NOTE_SEEDED] = true
        }
    }
}
