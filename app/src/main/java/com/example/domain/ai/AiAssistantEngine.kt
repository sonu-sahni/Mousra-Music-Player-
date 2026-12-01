package com.example.domain.ai

import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.Mood

data class AssistantResponse(
    val message: String,
    val detectedMood: Mood?,
    val recommendedSongs: List<SongEntity>,
    val autoPlay: Boolean
)

class AiAssistantEngine(
    private val recommendationEngine: AiRecommendationEngine
) {
    fun processQuery(
        rawQuery: String,
        library: List<SongEntity>,
        profile: UserProfileEntity?
    ): AssistantResponse {
        val q = rawQuery.trim().lowercase()
        if (library.isEmpty()) {
            return AssistantResponse(
                message = "Your offline library is empty right now. Scan device audio or import local tracks to unlock AI DJ curation.",
                detectedMood = null,
                recommendedSongs = emptyList(),
                autoPlay = false
            )
        }

        if (q.isBlank()) {
            val picks = recommendationEngine.recommendSongs(library, profile, limit = 10)
            return AssistantResponse(
                message = "Here are fresh picks tailored to your listening profile.",
                detectedMood = null,
                recommendedSongs = picks,
                autoPlay = false
            )
        }

        val shouldAutoPlay = q.startsWith("play") || q.contains("put on") || q.contains("start")

        // Activity & Mood intent extraction
        val mood = when {
            listOf("relax", "calm", "chill", "sleep", "unwind", "peace").any { q.contains(it) } -> Mood.RELAX
            listOf("workout", "gym", "run", "exercise", "cardio", "training").any { q.contains(it) } -> Mood.WORKOUT
            listOf("energetic", "energy", "hype", "pump", "party", "upbeat").any { q.contains(it) } -> Mood.ENERGETIC
            listOf("focus", "study", "work", "coding", "read", "concentrate").any { q.contains(it) } -> Mood.FOCUS
            listOf("sad", "cry", "heartbreak", "lonely", "down", "blue").any { q.contains(it) } -> Mood.SAD
            listOf("romantic", "love", "date", "night", "passion").any { q.contains(it) } -> Mood.ROMANTIC
            listOf("happy", "good", "cheer", "joy", "morning", "smile").any { q.contains(it) } -> Mood.HAPPY
            else -> null
        }

        // Check direct favorites / artist / title mentions
        if (q.contains("favorite") || q.contains("favourite") || q.contains("liked")) {
            val liked = library.filter { it.isLiked }.ifEmpty {
                recommendationEngine.recommendSongs(library, profile, limit = 15)
            }
            return AssistantResponse(
                message = if (library.any { it.isLiked }) {
                    "Loaded ${liked.size} of your favorite tracks."
                } else {
                    "No liked tracks yet — here are ${liked.size} personalized picks from your device."
                },
                detectedMood = mood,
                recommendedSongs = liked,
                autoPlay = shouldAutoPlay
            )
        }

        // Artist / Title partial match
        val stopWords = setOf("play", "suggest", "recommend", "me", "some", "songs", "music", "for", "by", "the", "a", "my")
        val tokens = q.split(Regex("\\s+")).filter { it.length > 2 && it !in stopWords }

        val keywordMatches = if (mood == null && tokens.isNotEmpty()) {
            library.filter { song ->
                tokens.any { token ->
                    song.title.lowercase().contains(token) ||
                        song.artist.lowercase().contains(token) ||
                        song.album.lowercase().contains(token)
                }
            }
        } else emptyList()

        val results = when {
            keywordMatches.isNotEmpty() -> keywordMatches.take(20)
            mood != null -> recommendationEngine.recommendSongs(library, profile, targetMood = mood, limit = 20)
            else -> recommendationEngine.recommendSongs(library, profile, limit = 20)
        }

        val reply = when {
            keywordMatches.isNotEmpty() -> "Found ${results.size} tracks matching \"${tokens.joinToString(" ")}\"."
            mood != null -> "Curated a ${mood.displayName} ${mood.emoji} mix of ${results.size} songs from your device."
            else -> "Picked ${results.size} songs based on your listening history."
        }

        return AssistantResponse(
            message = reply,
            detectedMood = mood,
            recommendedSongs = results,
            autoPlay = shouldAutoPlay
        )
    }
}
