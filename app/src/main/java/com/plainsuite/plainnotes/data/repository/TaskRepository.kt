package com.plainsuite.plainnotes.data.repository

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.plainsuite.plainnotes.data.local.dao.TaskDao
import com.plainsuite.plainnotes.data.local.entity.TaskEntity
import com.plainsuite.plainnotes.widget.PlainTasksWidget
import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val context: Context,
    private val taskDao: TaskDao
) {
    fun observeActiveTasks(): Flow<List<TaskEntity>> = taskDao.observeActiveTasks()

    fun observeCompletedTasks(): Flow<List<TaskEntity>> = taskDao.observeCompletedTasks()

    fun observeArchivedTasks(): Flow<List<TaskEntity>> = taskDao.observeArchivedTasks()

    suspend fun addTask(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val minOrder = taskDao.getMinActiveSortOrder() ?: 0
        taskDao.insert(TaskEntity(title = trimmed, sortOrder = minOrder - 1))
        notifyWidgets()
    }

    suspend fun reorderActiveTasks(orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        taskDao.reorderTasks(orderedIds)
        notifyWidgets()
    }

    suspend fun toggleTask(taskId: Long) {
        val task = taskDao.getById(taskId) ?: return
        val nowCompleted = !task.isCompleted
        val nextSortOrder = if (!nowCompleted) {
            (taskDao.getMinActiveSortOrder() ?: 0) - 1
        } else {
            task.sortOrder
        }
        taskDao.update(
            task.copy(
                isCompleted = nowCompleted,
                completedAt = if (nowCompleted) System.currentTimeMillis() else null,
                sortOrder = nextSortOrder
            )
        )
        notifyWidgets()
    }

    suspend fun archiveTask(taskId: Long) {
        val task = taskDao.getById(taskId) ?: return
        taskDao.update(task.copy(isArchived = true))
        notifyWidgets()
    }

    suspend fun restoreTask(taskId: Long) {
        val task = taskDao.getById(taskId) ?: return
        taskDao.update(task.copy(isArchived = false))
        notifyWidgets()
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteById(taskId)
        notifyWidgets()
    }

    suspend fun clearExpiredCompletedTasks(cutoffMillis: Long): Int {
        val count = taskDao.deleteCompletedBefore(cutoffMillis)
        if (count > 0) {
            notifyWidgets()
        }
        return count
    }

    suspend fun notifyWidgets() {
        runCatching {
            PlainTasksWidget().updateAll(context)
        }
    }
}
