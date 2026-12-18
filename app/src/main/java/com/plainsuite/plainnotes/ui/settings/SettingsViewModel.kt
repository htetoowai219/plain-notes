package com.plainsuite.plainnotes.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.preferences.PreferencesRepository
import com.plainsuite.plainnotes.data.repository.NoteRepository
import com.plainsuite.plainnotes.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isDarkTheme: Boolean = true,
    val autoClearCompletedTasks: Boolean = true,
    val exportStatus: String? = null
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val noteRepository: NoteRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val exportStatusFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.isDarkTheme,
        preferencesRepository.autoClearCompletedTasks,
        exportStatusFlow
    ) { isDark, autoClear, status ->
        SettingsUiState(
            isDarkTheme = isDark,
            autoClearCompletedTasks = autoClear,
            exportStatus = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(isDark)
            taskRepository.notifyWidgets()
        }
    }

    fun setAutoClear(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoClearCompletedTasks(enabled)
        }
    }

    fun exportNotes(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                contentResolver.openOutputStream(uri)?.use { stream ->
                    noteRepository.exportNotesToZip(stream)
                } ?: 0
            }
            exportStatusFlow.value = result.fold(
                onSuccess = { count ->
                    if (count == 1) "Exported 1 note" else "Exported $count notes"
                },
                onFailure = { "Export failed" }
            )
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val noteRepository: NoteRepository,
        private val taskRepository: TaskRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository, noteRepository, taskRepository) as T
        }
    }
}
