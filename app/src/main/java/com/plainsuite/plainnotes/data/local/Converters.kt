package com.plainsuite.plainnotes.data.local

import androidx.room.TypeConverter
import com.plainsuite.plainnotes.data.local.entity.RepeatInterval

class Converters {
    @TypeConverter
    fun fromRepeatInterval(value: RepeatInterval): String = value.name

    @TypeConverter
    fun toRepeatInterval(value: String): RepeatInterval =
        runCatching { RepeatInterval.valueOf(value) }.getOrDefault(RepeatInterval.NONE)
}
