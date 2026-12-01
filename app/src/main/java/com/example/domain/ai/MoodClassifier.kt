package com.example.domain.ai

import com.example.data.local.entity.SongEntity
import com.example.domain.model.Mood
import kotlin.math.abs

data class AudioAnalysisResult(
    val primaryMood: Mood,
    val featureVector: List<Float> // [energy, valence, tempoProxy, acousticProxy, intensity, durationNorm]
)

class MoodClassifier {

    private val keywordMap: Map<Mood, List<String>> = mapOf(
        Mood.WORKOUT to listOf("gym", "run", "power", "pump", "beast", "workout", "cardio", "hardstyle", "trap", "phonk"),
        Mood.ENERGETIC to listOf("party", "dance", "edm", "rock", "electro", "hype", "club", "fire", "fast", "pop", "hip hop"),
        Mood.HAPPY to listOf("happy", "sun", "smile", "joy", "good", "summer", "bright", "dance", "celebrate", "funk"),
        Mood.RELAX to listOf("chill", "lofi", "lo-fi", "ambient", "sleep", "rain", "calm", "soft", "ocean", "breeze", "acoustic"),
        Mood.FOCUS to listOf("study", "focus", "instrumental", "piano", "classical", "jazz", "deep", "minimal", "meditation"),
        Mood.ROMANTIC to listOf("love", "heart", "kiss", "baby", "forever", "romance", "darling", "slow", "r&b", "soul"),
        Mood.SAD to listOf("sad", "cry", "tears", "lonely", "broken", "hurt", "miss", "goodbye", "pain", "blue", "dark")
    )

    fun analyze(
        title: String,
        artist: String,
        album: String,
        genre: String?,
        durationMs: Long,
        mimeType: String?
    ): AudioAnalysisResult {
        val text = "$title $artist $album ${genre.orEmpty()}".lowercase()
        val scores = Mood.entries.associateWith { 0.1f }.toMutableMap()

        // 1. Keyword & Genre matching
        keywordMap.forEach { (mood, keywords) ->
            keywords.forEach { kw ->
                if (text.contains(kw)) {
                    scores[mood] = (scores[mood] ?: 0f) + 1.0f
                }
            }
        }

        // 2. Duration heuristic: Very short intense tracks vs long ambient/classical tracks
        val durationSec = durationMs / 1000f
        when {
            durationSec in 90f..210f -> {
                scores[Mood.ENERGETIC] = scores.getValue(Mood.ENERGETIC) + 0.3f
                scores[Mood.WORKOUT] = scores.getValue(Mood.WORKOUT) + 0.25f
            }
            durationSec > 320f -> {
                scores[Mood.FOCUS] = scores.getValue(Mood.FOCUS) + 0.4f
                scores[Mood.RELAX] = scores.getValue(Mood.RELAX) + 0.35f
            }
        }

        // 3. Lossless / high-fidelity bias towards Focus/Relax/Acoustic appreciation
        val isLossless = mimeType?.contains("flac", ignoreCase = true) == true ||
            mimeType?.contains("wav", ignoreCase = true) == true
        if (isLossless) {
            scores[Mood.FOCUS] = scores.getValue(Mood.FOCUS) + 0.15f
        }

        val detectedMood = scores.maxByOrNull { it.value }?.key ?: Mood.RELAX

        // 4. Construct compact 6D normalized feature vector for cosine similarity
        val energy = detectedMood.energyTarget
        val valence = detectedMood.valenceTarget
        val tempoProxy = ((if (durationSec in 120f..220f) 0.75f else 0.45f) + energy) / 2f
        val acousticProxy = if (detectedMood in listOf(Mood.RELAX, Mood.FOCUS, Mood.SAD)) 0.8f else 0.25f
        val intensity = if (detectedMood in listOf(Mood.WORKOUT, Mood.ENERGETIC)) 0.9f else 0.4f
        val durationNorm = (durationSec / 400f).coerceIn(0.1f, 1.0f)

        return AudioAnalysisResult(
            primaryMood = detectedMood,
            featureVector = listOf(energy, valence, tempoProxy, acousticProxy, intensity, durationNorm)
        )
    }

    fun moodAffinity(song: SongEntity, targetMood: Mood): Float {
        if (song.mood == targetMood) return 1.0f
        val vec = song.featureVector
        if (vec.size < 2) return 0.2f
        val energyDiff = abs(vec[0] - targetMood.energyTarget)
        val valenceDiff = abs(vec[1] - targetMood.valenceTarget)
        return (1.0f - (energyDiff + valenceDiff) / 2f).coerceIn(0f, 1f)
    }
}
