package com.plainsuite.plainnotes.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RepeatInterval {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val body: String = "",
    val triggerAtMillis: Long,
    val repeatInterval: RepeatInterval = RepeatInterval.NONE,
    val isActive: Boolean = true,
    val isArchived: Boolean = false
)
