package com.plainsuite.plainnotes.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.local.entity.ReminderEntity
import com.plainsuite.plainnotes.data.local.entity.RepeatInterval
import com.plainsuite.plainnotes.data.repository.ReminderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RemindersUiState(
    val reminders: List<ReminderEntity> = emptyList()
)

class RemindersViewModel(
    private val reminderRepository: ReminderRepository
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = reminderRepository.observeActiveReminders()
        .map { RemindersUiState(reminders = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RemindersUiState()
        )

    fun saveReminder(
        id: Long = 0L,
        title: String,
        body: String,
        triggerAtMillis: Long,
        repeatInterval: RepeatInterval
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            reminderRepository.upsertReminder(
                id = id,
                title = title,
                body = body,
                triggerAtMillis = triggerAtMillis,
                repeatInterval = repeatInterval,
                isActive = true
            )
        }
    }

    fun toggleActive(reminderId: Long) {
        viewModelScope.launch {
            reminderRepository.toggleActive(reminderId)
        }
    }

    fun archiveReminder(reminderId: Long) {
        viewModelScope.launch {
            reminderRepository.archiveReminder(reminderId)
        }
    }

    fun deleteReminder(reminderId: Long) {
        viewModelScope.launch {
            reminderRepository.deleteReminder(reminderId)
        }
    }

    class Factory(
        private val reminderRepository: ReminderRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RemindersViewModel(reminderRepository) as T
        }
    }
}
