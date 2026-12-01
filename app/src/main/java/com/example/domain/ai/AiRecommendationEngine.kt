package com.example.domain.ai

import com.example.data.local.entity.ListeningEventEntity
import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.Mood
import java.util.Calendar
import kotlin.math.sqrt

class AiRecommendationEngine(
    private val moodClassifier: MoodClassifier
) {
    /**
     * Updates the user's preference vector incrementally on playback feedback.
     * feedbackWeight: +1.0 (full play), +2.0 (liked), -0.6 (early skip), -1.5 (disliked)
     */
    fun updateTasteVector(
        currentVector: List<Float>,
        songVector: List<Float>,
        feedbackWeight: Float
    ): List<Float> {
        val base = if (currentVector.size == 6) currentVector else List(6) { 0.5f }
        if (songVector.size != 6) return base

        val learningRate = 0.15f
        return base.indices.map { i ->
            val delta = learningRate * feedbackWeight * (songVector[i] - base[i])
            (base[i] + delta).coerceIn(0.0f, 1.0f)
        }
    }

    /**
     * Detects the user's current contextual mood from recent listening history + time of day.
     */
    fun detectCurrentMood(
        recentEvents: List<ListeningEventEntity>,
        songsById: Map<Long, SongEntity>,
        profile: UserProfileEntity?
    ): Mood {
        val moodWeights = Mood.entries.associateWith { 0f }.toMutableMap()

        // 1. Recent listening pattern decay
        recentEvents.take(25).forEachIndexed { index, event ->
            val song = songsById[event.songId] ?: return@forEachIndexed
            val recencyWeight = 1.0f / (1f + index * 0.25f)
            val completionFactor = if (event.wasSkipped) -0.4f else 1.2f
            moodWeights[song.mood] = (moodWeights[song.mood] ?: 0f) + recencyWeight * completionFactor
        }

        // 2. Time-of-day contextual prior
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timePrior = when (hour) {
            in 6..10 -> Mood.ENERGETIC
            in 11..16 -> Mood.FOCUS
            in 17..20 -> Mood.WORKOUT
            in 21..23 -> Mood.RELAX
            else -> Mood.SAD
        }
        moodWeights[timePrior] = (moodWeights[timePrior] ?: 0f) + 0.8f

        // 3. User profile preferred moods boost
        profile?.preferredMoods?.forEach { preferred ->
            moodWeights[preferred] = (moodWeights[preferred] ?: 0f) + 0.5f
        }

        return moodWeights.maxByOrNull { it.value }?.key ?: Mood.RELAX
    }

    /**
     * Ranks candidate songs for personalized recommendations.
     */
    fun recommendSongs(
        allSongs: List<SongEntity>,
        profile: UserProfileEntity?,
        seedSong: SongEntity? = null,
        targetMood: Mood? = null,
        limit: Int = 20
    ): List<SongEntity> {
        if (allSongs.isEmpty()) return emptyList()

        val userVec = profile?.tasteVector?.takeIf { it.size == 6 } ?: List(6) { 0.5f }
        val now = System.currentTimeMillis()

        return allSongs
            .filterNot { it.isDisliked }
            .map { song ->
                val profileSim = cosineSimilarity(userVec, song.featureVector)
                val seedSim = seedSong?.let { cosineSimilarity(it.featureVector, song.featureVector) } ?: 0.5f
                val moodScore = targetMood?.let { moodClassifier.moodAffinity(song, it) } ?: 0.5f
                val likeBoost = if (song.isLiked) 0.25f else 0f
                val genreBoost = if (profile?.favoriteGenres?.any {
                        song.genre?.contains(it, ignoreCase = true) == true
                    } == true) 0.15f else 0f

                // Freshness bonus: slight nudge to avoid recommending the exact same song repeatedly
                val hoursSincePlayed = (now - song.lastPlayedAt) / (1000f * 60f * 60f)
                val freshness = if (song.lastPlayedAt == 0L) 0.15f else (hoursSincePlayed / 24f).coerceAtMost(0.15f)

                val score = (profileSim * 0.35f) +
                    (seedSim * 0.25f) +
                    (moodScore * 0.25f) +
                    likeBoost + genreBoost + freshness -
                    (song.skipCount * 0.05f).coerceAtMost(0.3f)

                song to score
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.size != b.size || a.isEmpty()) return 0.5f
        var dot = 0f
        var magA = 0f
        var magB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            magA += a[i] * a[i]
            magB += b[i] * b[i]
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom == 0f) 0.5f else (dot / denom).coerceIn(0f, 1f)
    }
}
