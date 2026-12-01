package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Mood
import com.example.domain.model.ThemeMode

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val userName: String = "Music Lover",
    val favoriteGenres: List<String> = listOf("Pop", "Lo-Fi", "Electronic"),
    val preferredMoods: List<Mood> = listOf(Mood.RELAX, Mood.ENERGETIC),
    val tasteVector: List<Float> = listOf(0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f),
    val smartShuffleEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val onboardingCompleted: Boolean = false
)
