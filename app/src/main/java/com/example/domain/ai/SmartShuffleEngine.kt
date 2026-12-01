package com.example.domain.ai

import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity
import kotlin.math.exp
import kotlin.random.Random

class SmartShuffleEngine(
    private val recommendationEngine: AiRecommendationEngine
) {
    /**
     * Generates an intelligently ordered queue that avoids repetition,
     * spaces out identical artists, and prioritizes user taste.
     */
    fun buildSmartQueue(
        candidates: List<SongEntity>,
        currentSong: SongEntity?,
        profile: UserProfileEntity?
    ): List<SongEntity> {
        val pool = candidates
            .filter { !it.isDisliked && it.id != currentSong?.id }
            .toMutableList()

        if (pool.isEmpty()) return listOfNotNull(currentSong)

        val recommendedOrder = recommendationEngine
            .recommendSongs(pool, profile, seedSong = currentSong, limit = pool.size)
            .mapIndexed { idx, song -> song.id to (pool.size - idx).toFloat() / pool.size }
            .toMap()

        val result = mutableListOf<SongEntity>()
        if (currentSong != null) result.add(currentSong)

        val now = System.currentTimeMillis()
        var lastArtist = currentSong?.artist

        while (pool.isNotEmpty()) {
            val weights = pool.map { song ->
                val aiRank = recommendedOrder[song.id] ?: 0.5f
                val hoursSincePlayed = if (song.lastPlayedAt == 0L) 72f else ((now - song.lastPlayedAt) / 3_600_000f)
                // Exponential recency penalty for recently played songs
                val recencyFactor = 1f - exp(-hoursSincePlayed / 6f).toFloat()
                val sameArtistPenalty = if (song.artist.equals(lastArtist, ignoreCase = true) && pool.size > 3) 0.15f else 1.0f
                val likeFactor = if (song.isLiked) 1.35f else 1.0f

                ((0.3f + aiRank) * (0.2f + recencyFactor) * sameArtistPenalty * likeFactor).coerceAtLeast(0.01f)
            }

            val chosenIndex = weightedRandomIndex(weights)
            val chosen = pool.removeAt(chosenIndex)
            result.add(chosen)
            lastArtist = chosen.artist
        }

        return result
    }

    private fun weightedRandomIndex(weights: List<Float>): Int {
        val total = weights.sum()
        var r = Random.nextFloat() * total
        for (i in weights.indices) {
            r -= weights[i]
            if (r <= 0f) return i
        }
        return weights.lastIndex
    }
}
