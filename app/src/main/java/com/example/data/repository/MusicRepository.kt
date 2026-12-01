package com.example.data.repository

import android.net.Uri
import com.example.data.local.dao.AnalyticsDao
import com.example.data.local.dao.MusicDao
import com.example.data.local.dao.UserDao
import com.example.data.local.entity.ListeningEventEntity
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistSongCrossRef
import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.scanner.LocalAudioScanner
import com.example.domain.ai.AiRecommendationEngine
import com.example.domain.model.Mood
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MusicRepository(
    private val musicDao: MusicDao,
    private val analyticsDao: AnalyticsDao,
    private val userDao: UserDao,
    private val scanner: LocalAudioScanner,
    private val aiEngine: AiRecommendationEngine
) {
    val allSongs = musicDao.observeAllSongs()
    val recentlyPlayed = musicDao.observeRecentlyPlayed()
    val likedSongs = musicDao.observeLikedSongs()
    val mostPlayed = musicDao.observeMostPlayed()
    val playlists = musicDao.observePlaylistsWithSongs()
    val userProfile = userDao.observeProfile()
    val totalListeningMs = analyticsDao.observeTotalListeningMs()
    val recentEvents = analyticsDao.observeRecentEvents()
    val topArtists = analyticsDao.observeTopArtists()
    val monthlyStats = analyticsDao.observeMonthlyStats()

    suspend fun ensureDefaultProfile() {
        if (userDao.getProfileOnce() == null) {
            userDao.upsertProfile(UserProfileEntity())
        }
    }

    suspend fun syncLocalLibrary(): Int {
        ensureDefaultProfile()
        val scanned = scanner.scanDeviceAudio()
        if (scanned.isNotEmpty()) {
            musicDao.insertNewSongs(scanned)
        }
        return scanned.size
    }

    suspend fun importLocalAudioFile(uri: Uri): Boolean {
        ensureDefaultProfile()
        val song = scanner.importFromUri(uri) ?: return false
        musicDao.insertNewSongs(listOf(song))
        return true
    }

    suspend fun recordPlaybackSession(song: SongEntity, playedDurationMs: Long, wasSkipped: Boolean) {
        val now = System.currentTimeMillis()
        if (wasSkipped) {
            musicDao.recordSkip(song.id, now)
        } else {
            musicDao.recordPlay(song.id, now)
        }

        val ym = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
        analyticsDao.insertEvent(
            ListeningEventEntity(
                songId = song.id,
                artist = song.artist,
                playedDurationMs = playedDurationMs.coerceAtLeast(0L),
                timestamp = now,
                yearMonth = ym,
                wasSkipped = wasSkipped
            )
        )

        val profile = userDao.getProfileOnce() ?: UserProfileEntity()
        val weight = if (wasSkipped) -0.6f else 1.0f
        val updatedVec = aiEngine.updateTasteVector(profile.tasteVector, song.featureVector, weight)
        userDao.upsertProfile(profile.copy(tasteVector = updatedVec))
    }

    suspend fun toggleLike(song: SongEntity) {
        val newLiked = !song.isLiked
        musicDao.setLiked(song.id, newLiked)
        if (newLiked) {
            val profile = userDao.getProfileOnce() ?: UserProfileEntity()
            val updated = aiEngine.updateTasteVector(profile.tasteVector, song.featureVector, 2.0f)
            userDao.upsertProfile(profile.copy(tasteVector = updated))
        }
    }

    suspend fun toggleDislike(song: SongEntity) {
        val newDisliked = !song.isDisliked
        musicDao.setDisliked(song.id, newDisliked)
        if (newDisliked) {
            val profile = userDao.getProfileOnce() ?: UserProfileEntity()
            val updated = aiEngine.updateTasteVector(profile.tasteVector, song.featureVector, -1.5f)
            userDao.upsertProfile(profile.copy(tasteVector = updated))
        }
    }

    suspend fun updateSongMood(songId: Long, mood: Mood) = musicDao.updateSongMood(songId, mood)

    suspend fun createPlaylist(name: String, description: String = "", songs: List<SongEntity> = emptyList()): Long {
        val id = musicDao.insertPlaylist(PlaylistEntity(name = name, description = description))
        songs.forEach { musicDao.addSongToPlaylist(PlaylistSongCrossRef(id, it.id)) }
        return id
    }

    suspend fun generateMoodPlaylist(mood: Mood): Long {
        val all = musicDao.getAllSongsOnce()
        val profile = userDao.getProfileOnce()
        val selected = aiEngine.recommendSongs(all, profile, targetMood = mood, limit = 20)
        musicDao.deleteAiMoodPlaylist(mood)
        val playlistId = musicDao.insertPlaylist(
            PlaylistEntity(
                name = "${mood.displayName} ${mood.emoji} AI Mix",
                description = "Auto-curated offline mix for your ${mood.displayName.lowercase()} vibe",
                isAiGenerated = true,
                moodTag = mood
            )
        )
        selected.forEach { musicDao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, it.id)) }
        return playlistId
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) =
        musicDao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, songId))

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        musicDao.removeSongFromPlaylist(playlistId, songId)

    suspend fun deletePlaylist(playlistId: Long) = musicDao.deletePlaylist(playlistId)

    suspend fun saveProfile(profile: UserProfileEntity) = userDao.upsertProfile(profile)
}
