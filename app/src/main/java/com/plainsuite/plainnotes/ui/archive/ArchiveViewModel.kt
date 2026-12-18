package com.plainsuite.plainnotes.ui.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import com.plainsuite.plainnotes.data.local.entity.ReminderEntity
import com.plainsuite.plainnotes.data.local.entity.TaskEntity
import com.plainsuite.plainnotes.data.repository.NoteRepository
import com.plainsuite.plainnotes.data.repository.ReminderRepository
import com.plainsuite.plainnotes.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ArchiveFilter(val label: String) {
    ALL("All"),
    TASKS("Tasks"),
    NOTES("Notes"),
    REMINDERS("Reminders")
}

data class ArchiveUiState(
    val filter: ArchiveFilter = ArchiveFilter.ALL,
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList()
)

class ArchiveViewModel(
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val reminderRepository: ReminderRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(ArchiveFilter.ALL)

    val uiState: StateFlow<ArchiveUiState> = combine(
        filterFlow,
        taskRepository.observeArchivedTasks(),
        noteRepository.observeArchivedNotes(),
        reminderRepository.observeArchivedReminders()
    ) { filter, tasks, notes, reminders ->
        ArchiveUiState(
            filter = filter,
            tasks = tasks,
            notes = notes,
            reminders = reminders
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ArchiveUiState()
    )

    fun setFilter(filter: ArchiveFilter) {
        filterFlow.value = filter
    }

    fun restoreTask(id: Long) {
        viewModelScope.launch { taskRepository.restoreTask(id) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { taskRepository.deleteTask(id) }
    }

    fun restoreNote(id: Long) {
        viewModelScope.launch { noteRepository.restoreNote(id) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { noteRepository.deleteNote(id) }
    }

    fun restoreReminder(id: Long) {
        viewModelScope.launch { reminderRepository.restoreReminder(id) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { reminderRepository.deleteReminder(id) }
    }

    class Factory(
        private val taskRepository: TaskRepository,
        private val noteRepository: NoteRepository,
        private val reminderRepository: ReminderRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ArchiveViewModel(taskRepository, noteRepository, reminderRepository) as T
        }
    }
}
