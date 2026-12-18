package com.plainsuite.plainnotes.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "plain_notes_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val AUTO_CLEAR_COMPLETED_TASKS = booleanPreferencesKey("auto_clear_completed_tasks")
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_DARK_THEME] ?: true
    }

    val autoClearCompletedTasks: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_CLEAR_COMPLETED_TASKS] ?: true
    }

    suspend fun getIsDarkThemeSnapshot(): Boolean = isDarkTheme.first()

    suspend fun getAutoClearSnapshot(): Boolean = autoClearCompletedTasks.first()

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun setAutoClearCompletedTasks(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CLEAR_COMPLETED_TASKS] = enabled
        }
    }
}
