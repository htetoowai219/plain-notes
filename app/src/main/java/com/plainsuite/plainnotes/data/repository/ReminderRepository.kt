package com.plainsuite.plainnotes.data.repository

import com.plainsuite.plainnotes.alarm.ReminderScheduler
import com.plainsuite.plainnotes.data.local.dao.ReminderDao
import com.plainsuite.plainnotes.data.local.entity.ReminderEntity
import com.plainsuite.plainnotes.data.local.entity.RepeatInterval
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val scheduler: ReminderScheduler
) {
    fun observeActiveReminders(): Flow<List<ReminderEntity>> = reminderDao.observeActiveReminders()

    fun observeArchivedReminders(): Flow<List<ReminderEntity>> = reminderDao.observeArchivedReminders()

    suspend fun upsertReminder(
        id: Long = 0L,
        title: String,
        body: String,
        triggerAtMillis: Long,
        repeatInterval: RepeatInterval,
        isActive: Boolean = true
    ): Long {
        val entity = ReminderEntity(
            id = id,
            title = title.trim(),
            body = body.trim(),
            triggerAtMillis = triggerAtMillis,
            repeatInterval = repeatInterval,
            isActive = isActive,
            isArchived = false
        )
        val savedId = reminderDao.insert(entity)
        val saved = entity.copy(id = if (id != 0L) id else savedId)
        if (saved.isActive && !saved.isArchived) {
            scheduler.schedule(saved)
        } else {
            scheduler.cancel(saved.id)
        }
        return saved.id
    }

    suspend fun toggleActive(reminderId: Long) {
        val reminder = reminderDao.getById(reminderId) ?: return
        val nextActive = !reminder.isActive
        var nextTrigger = reminder.triggerAtMillis
        if (nextActive && nextTrigger <= System.currentTimeMillis() && reminder.repeatInterval != RepeatInterval.NONE) {
            nextTrigger = computeNextOccurrence(nextTrigger, reminder.repeatInterval)
        }
        val updated = reminder.copy(isActive = nextActive, triggerAtMillis = nextTrigger)
        reminderDao.update(updated)
        if (updated.isActive && !updated.isArchived) {
            scheduler.schedule(updated)
        } else {
            scheduler.cancel(updated.id)
        }
    }

    suspend fun archiveReminder(reminderId: Long) {
        val reminder = reminderDao.getById(reminderId) ?: return
        reminderDao.update(reminder.copy(isArchived = true, isActive = false))
        scheduler.cancel(reminder.id)
    }

    suspend fun restoreReminder(reminderId: Long) {
        val reminder = reminderDao.getById(reminderId) ?: return
        val shouldBeActive = reminder.triggerAtMillis > System.currentTimeMillis() ||
            reminder.repeatInterval != RepeatInterval.NONE
        val nextTrigger = if (shouldBeActive && reminder.triggerAtMillis <= System.currentTimeMillis()) {
            computeNextOccurrence(reminder.triggerAtMillis, reminder.repeatInterval)
        } else {
            reminder.triggerAtMillis
        }
        val restored = reminder.copy(
            isArchived = false,
            isActive = shouldBeActive,
            triggerAtMillis = nextTrigger
        )
        reminderDao.update(restored)
        if (restored.isActive) {
            scheduler.schedule(restored)
        }
    }

    suspend fun deleteReminder(reminderId: Long) {
        scheduler.cancel(reminderId)
        reminderDao.deleteById(reminderId)
    }

    suspend fun handleAlarmFired(reminderId: Long): ReminderEntity? {
        val reminder = reminderDao.getById(reminderId) ?: return null
        if (reminder.isArchived || !reminder.isActive) return null

        val updated = if (reminder.repeatInterval == RepeatInterval.NONE) {
            reminder.copy(isActive = false)
        } else {
            val nextMillis = computeNextOccurrence(reminder.triggerAtMillis, reminder.repeatInterval)
            reminder.copy(triggerAtMillis = nextMillis, isActive = true)
        }
        reminderDao.update(updated)
        if (updated.isActive) {
            scheduler.schedule(updated)
        }
        return reminder
    }

    suspend fun rescheduleAllActive() {
        val reminders = reminderDao.getScheduledRemindersSnapshot()
        val now = System.currentTimeMillis()
        for (reminder in reminders) {
            if (reminder.triggerAtMillis <= now && reminder.repeatInterval != RepeatInterval.NONE) {
                val next = computeNextOccurrence(reminder.triggerAtMillis, reminder.repeatInterval)
                val updated = reminder.copy(triggerAtMillis = next)
                reminderDao.update(updated)
                scheduler.schedule(updated)
            } else if (reminder.triggerAtMillis > now) {
                scheduler.schedule(reminder)
            } else {
                reminderDao.update(reminder.copy(isActive = false))
            }
        }
    }

    companion object {
        fun computeNextOccurrence(
            currentTriggerMillis: Long,
            repeatInterval: RepeatInterval,
            nowMillis: Long = System.currentTimeMillis()
        ): Long {
            if (repeatInterval == RepeatInterval.NONE) return currentTriggerMillis
            val zone = ZoneId.systemDefault()
            var dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(currentTriggerMillis), zone)
            val nowDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
            do {
                dt = when (repeatInterval) {
                    RepeatInterval.DAILY -> dt.plusDays(1)
                    RepeatInterval.WEEKLY -> dt.plusWeeks(1)
                    RepeatInterval.MONTHLY -> dt.plusMonths(1)
                    RepeatInterval.NONE -> dt
                }
            } while (!dt.isAfter(nowDt))
            return dt.atZone(zone).toInstant().toEpochMilli()
        }
    }
}
