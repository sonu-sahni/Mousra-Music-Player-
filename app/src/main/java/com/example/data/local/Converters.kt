package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.Mood
import com.example.domain.model.ThemeMode

class Converters {
    @TypeConverter
    fun fromMood(mood: Mood?): String? = mood?.name

    @TypeConverter
    fun toMood(value: String?): Mood? = value?.let { runCatching { Mood.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromThemeMode(mode: ThemeMode): String = mode.name

    @TypeConverter
    fun toThemeMode(value: String): ThemeMode = runCatching { ThemeMode.valueOf(value) }.getOrDefault(ThemeMode.DARK)

    @TypeConverter
    fun fromFloatList(list: List<Float>): String = list.joinToString(",")

    @TypeConverter
    fun toFloatList(data: String): List<Float> =
        if (data.isBlank()) emptyList() else data.split(",").mapNotNull { it.toFloatOrNull() }

    @TypeConverter
    fun fromStringList(list: List<String>): String = list.joinToString("|")

    @TypeConverter
    fun toStringList(data: String): List<String> =
        if (data.isBlank()) emptyList() else data.split("|").filter { it.isNotBlank() }

    @TypeConverter
    fun fromMoodList(list: List<Mood>): String = list.joinToString(",") { it.name }

    @TypeConverter
    fun toMoodList(data: String): List<Mood> =
        if (data.isBlank()) emptyList() else data.split(",").mapNotNull { runCatching { Mood.valueOf(it) }.getOrNull() }
}
