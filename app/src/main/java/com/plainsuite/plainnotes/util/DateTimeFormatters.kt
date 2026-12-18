package com.plainsuite.plainnotes.util

import com.plainsuite.plainnotes.data.local.entity.RepeatInterval
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeFormatters {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d · HH:mm", Locale.US)
    private val dayOfWeekTimeFormatter = DateTimeFormatter.ofPattern("EEE · HH:mm", Locale.US)
    private val dayOfMonthFormatter = DateTimeFormatter.ofPattern("d", Locale.US)

    fun formatTimestamp(millis: Long): String {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)
        val today = LocalDate.now(zone)
        return when (dt.toLocalDate()) {
            today -> "Today · ${dt.format(timeFormatter)}"
            today.minusDays(1) -> "Yesterday · ${dt.format(timeFormatter)}"
            else -> dt.format(dateTimeFormatter)
        }
    }

    fun formatEditedTimestamp(millis: Long): String {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)
        val today = LocalDate.now(zone)
        return when (dt.toLocalDate()) {
            today -> "Edited Today ${dt.format(timeFormatter)}"
            today.minusDays(1) -> "Edited Yesterday ${dt.format(timeFormatter)}"
            else -> "Edited ${dt.format(dateTimeFormatter)}"
        }
    }

    fun formatReminderSchedule(triggerAtMillis: Long, repeatInterval: RepeatInterval): String {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(triggerAtMillis), zone)
        val today = LocalDate.now(zone)
        return when (repeatInterval) {
            RepeatInterval.DAILY -> "Daily · ${dt.format(timeFormatter)}"
            RepeatInterval.WEEKLY -> "Weekly · ${dt.format(dayOfWeekTimeFormatter)}"
            RepeatInterval.MONTHLY -> "Monthly · Day ${dt.format(dayOfMonthFormatter)} · ${dt.format(timeFormatter)}"
            RepeatInterval.NONE -> when (dt.toLocalDate()) {
                today -> "Today · ${dt.format(timeFormatter)}"
                today.plusDays(1) -> "Tomorrow · ${dt.format(timeFormatter)}"
                else -> dt.format(dateTimeFormatter)
            }
        }
    }
}
