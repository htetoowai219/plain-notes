package com.plainsuite.plainnotes.ui.settings

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.preferences.PreferencesRepository
import com.plainsuite.plainnotes.data.preferences.ThemeMode
import com.plainsuite.plainnotes.data.repository.ImportConflictStrategy
import com.plainsuite.plainnotes.data.repository.ImportPreview
import com.plainsuite.plainnotes.data.repository.NoteRepository
import com.plainsuite.plainnotes.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoClearCompletedTasks: Boolean = true,
    val exportStatus: String? = null,
    val importStatus: String? = null,
    val pendingImport: ImportPreview? = null
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val noteRepository: NoteRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val exportStatusFlow = MutableStateFlow<String?>(null)
    private val importStatusFlow = MutableStateFlow<String?>(null)
    private val pendingImportFlow = MutableStateFlow<ImportPreview?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.themeMode,
        preferencesRepository.autoClearCompletedTasks,
        exportStatusFlow,
        importStatusFlow,
        pendingImportFlow
    ) { mode, autoClear, exportStatus, importStatus, pendingImport ->
        SettingsUiState(
            themeMode = mode,
            autoClearCompletedTasks = autoClear,
            exportStatus = exportStatus,
            importStatus = importStatus,
            pendingImport = pendingImport
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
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

    fun inspectImportUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val fileName = resolveDisplayName(contentResolver, uri)
            val result = runCatching {
                contentResolver.openInputStream(uri)?.use { stream ->
                    noteRepository.parseImportStream(fileName, stream)
                }
            }
            result.fold(
                onSuccess = { preview ->
                    if (preview == null || preview.notes.isEmpty()) {
                        importStatusFlow.value = "No Markdown notes found"
                        pendingImportFlow.value = null
                    } else {
                        importStatusFlow.value = null
                        pendingImportFlow.value = preview
                    }
                },
                onFailure = {
                    importStatusFlow.value = "Could not read file"
                    pendingImportFlow.value = null
                }
            )
        }
    }

    fun confirmImport(strategy: ImportConflictStrategy) {
        val preview = pendingImportFlow.value ?: return
        pendingImportFlow.value = null
        viewModelScope.launch {
            val result = runCatching {
                noteRepository.importNotes(preview.notes, strategy, preview.images)
            }
            importStatusFlow.value = result.fold(
                onSuccess = { res ->
                    val parts = buildList {
                        if (res.importedCount > 0) {
                            add("${res.importedCount} added")
                        }
                        if (res.updatedCount > 0) {
                            add("${res.updatedCount} updated")
                        }
                        if (res.skippedCount > 0) {
                            add("${res.skippedCount} skipped")
                        }
                    }
                    if (parts.isEmpty()) "No changes" else parts.joinToString(" · ")
                },
                onFailure = { "Import failed" }
            )
        }
    }

    fun dismissImportPreview() {
        pendingImportFlow.value = null
    }

    private fun resolveDisplayName(contentResolver: ContentResolver, uri: Uri): String? {
        return runCatching {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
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
