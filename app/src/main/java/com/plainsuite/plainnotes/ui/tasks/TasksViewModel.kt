package com.plainsuite.plainnotes.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.local.entity.TaskEntity
import com.plainsuite.plainnotes.data.preferences.PreferencesRepository
import com.plainsuite.plainnotes.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksUiState(
    val activeTasks: List<TaskEntity> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val autoClearEnabled: Boolean = true
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val optimisticOrderIds = MutableStateFlow<List<Long>?>(null)

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeActiveTasks(),
        taskRepository.observeCompletedTasks(),
        preferencesRepository.autoClearCompletedTasks,
        optimisticOrderIds
    ) { active, completed, autoClear, optimisticIds ->
        val resolvedActive = if (optimisticIds != null) {
            val byId = active.associateBy { it.id }
            val reordered = optimisticIds.mapNotNull { byId[it] }
            val remaining = active.filter { it.id !in optimisticIds.toSet() }
            remaining + reordered
        } else {
            active
        }
        TasksUiState(
            activeTasks = resolvedActive,
            completedTasks = completed,
            autoClearEnabled = autoClear
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState()
    )

    fun addTask(title: String) {
        viewModelScope.launch {
            optimisticOrderIds.value = null
            taskRepository.addTask(title)
        }
    }

    fun toggleTask(taskId: Long) {
        viewModelScope.launch {
            optimisticOrderIds.value = null
            taskRepository.toggleTask(taskId)
        }
    }

    fun archiveTask(taskId: Long) {
        viewModelScope.launch {
            optimisticOrderIds.value = null
            taskRepository.archiveTask(taskId)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            optimisticOrderIds.value = null
            taskRepository.deleteTask(taskId)
        }
    }

    fun reorderActiveTasks(orderedIds: List<Long>) {
        optimisticOrderIds.value = orderedIds
        viewModelScope.launch {
            try {
                taskRepository.reorderActiveTasks(orderedIds)
            } finally {
                optimisticOrderIds.value = null
            }
        }
    }

    class Factory(
        private val taskRepository: TaskRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasksViewModel(taskRepository, preferencesRepository) as T
        }
    }
}
