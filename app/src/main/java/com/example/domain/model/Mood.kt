package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class Mood(
    val displayName: String,
    val emoji: String,
    val accentColorHex: Long,
    val energyTarget: Float,
    val valenceTarget: Float
) {
    HAPPY("Happy", "☀️", 0xFFFFB300, 0.78f, 0.90f),
    SAD("Sad", "💔", 0xFF8B7CF6, 0.25f, 0.15f),
    RELAX("Relax", "🌊", 0xFF2CE5C6, 0.30f, 0.60f),
    ROMANTIC("Romantic", "💖", 0xFFF45B93, 0.45f, 0.70f),
    ENERGETIC("Energetic", "⚡", 0xFFFF6B4A, 0.92f, 0.78f),
    FOCUS("Focus", "🎯", 0xFF4DA8FF, 0.40f, 0.50f),
    WORKOUT("Workout", "🔥", 0xFFFF4757, 0.95f, 0.72f);

    val color: Color get() = Color(accentColorHex)
}

enum class SortOption(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
    RECENT("Recently Added")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    ARTISTS("Artists")
}

data class AnalyticsSummary(
    val totalListeningMs: Long = 0L,
    val totalSongsCount: Int = 0,
    val likedSongsCount: Int = 0,
    val topMood: Mood = Mood.RELAX,
    val tasteVector: List<Float> = listOf(0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f)
)
