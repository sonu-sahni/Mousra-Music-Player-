package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.dao.ArtistPlayCount
import com.example.data.local.dao.MonthlyStat
import com.example.data.local.entity.PlaylistWithSongs
import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.repository.MusicRepository
import com.example.di.AppContainer
import com.example.domain.ai.AiRecommendationEngine
import com.example.domain.model.Mood
import com.example.domain.model.SortOption
import com.example.domain.model.ThemeMode
import com.example.player.PlaybackController
import com.example.player.PlaybackUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: MusicRepository,
    private val playbackController: PlaybackController,
    private val aiEngine: AiRecommendationEngine
) : ViewModel() {

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state
    val allSongs: StateFlow<List<SongEntity>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentlyPlayed: StateFlow<List<SongEntity>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val likedSongs: StateFlow<List<SongEntity>> = repository.likedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mostPlayed: StateFlow<List<SongEntity>> = repository.mostPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists: StateFlow<List<PlaylistWithSongs>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val userProfile: StateFlow<UserProfileEntity?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Analytics flows
    val totalListeningMs: StateFlow<Long> = repository.totalListeningMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val topArtists: StateFlow<List<ArtistPlayCount>> = repository.topArtists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val monthlyStats: StateFlow<List<MonthlyStat>> = repository.monthlyStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Library search & sort
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TITLE)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val detectedMood: StateFlow<Mood> = combine(
        allSongs, repository.recentEvents, userProfile
    ) { songs, events, profile ->
        aiEngine.detectCurrentMood(events, songs.associateBy { it.id }, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Mood.RELAX)

    val filteredSongs: StateFlow<List<SongEntity>> = combine(
        allSongs, _searchQuery, _sortOption
    ) { songs, query, sort ->
        val filtered = if (query.isBlank()) songs else songs.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
        when (sort) {
            SortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortOption.ALBUM -> filtered.sortedBy { it.album.lowercase() }
            SortOption.DURATION -> filtered.sortedByDescending { it.durationMs }
            SortOption.RECENT -> filtered.sortedByDescending { it.dateAddedSec }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalizedRecommendations: StateFlow<List<SongEntity>> = combine(
        allSongs, userProfile, playbackState
    ) { songs, profile, playState ->
        aiEngine.recommendSongs(songs, profile, seedSong = playState.currentSong, limit = 12)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
        }
        viewModelScope.launch {
            allSongs.collect { songs ->
                playbackController.syncSongUpdates(songs)
            }
        }
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null) {
                    playbackController.setSmartShuffleEnabled(profile.smartShuffleEnabled)
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun scanLibrary(showEmptyMessage: Boolean = true) {
        viewModelScope.launch {
            _isScanning.value = true
            val count = repository.syncLocalLibrary()
            _isScanning.value = false
            if (count > 0) {
                _statusMessage.value = "Indexed $count local audio tracks"
            } else if (showEmptyMessage) {
                _statusMessage.value = "No device audio found. Use Import Files to add MP3, FLAC, or WAV tracks."
            }
        }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            var imported = 0
            uris.forEach { uri ->
                if (repository.importLocalAudioFile(uri)) imported++
            }
            _isScanning.value = false
            _statusMessage.value = if (imported > 0) {
                "Imported $imported audio track${if (imported == 1) "" else "s"} into library"
            } else {
                "Could not read audio metadata from selected file"
            }
        }
    }

    fun updateSearch(q: String) {
        _searchQuery.value = q
    }

    fun updateSort(option: SortOption) {
        _sortOption.value = option
    }

    fun playSong(song: SongEntity, queueContext: List<SongEntity> = allSongs.value) {
        playbackController.playSong(song, queueContext, userProfile.value)
    }

    fun playQueueDirectly(songs: List<SongEntity>, startIndex: Int = 0) {
        playbackController.playQueueDirectly(songs, startIndex)
    }

    fun playQueueIndex(index: Int) {
        playbackController.playQueueIndex(index)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(ms: Long) = playbackController.seekTo(ms)
    fun toggleSmartShuffle() = playbackController.toggleSmartShuffle(allSongs.value, userProfile.value)
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun toggleLike(song: SongEntity) {
        viewModelScope.launch { repository.toggleLike(song) }
    }

    fun toggleDislike(song: SongEntity) {
        viewModelScope.launch { repository.toggleDislike(song) }
    }

    fun updateSongMood(songId: Long, mood: Mood) {
        viewModelScope.launch {
            repository.updateSongMood(songId, mood)
            _statusMessage.value = "Track mood updated to ${mood.displayName}"
        }
    }

    fun createPlaylist(name: String, description: String = "", songs: List<SongEntity> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name.trim(), description.trim(), songs = songs)
            _statusMessage.value = "Created playlist \"${name.trim()}\""
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
            _statusMessage.value = "Added track to playlist"
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _statusMessage.value = "Playlist deleted"
        }
    }

    fun saveProfile(
        name: String,
        genres: List<String>,
        moods: List<Mood>,
        themeMode: ThemeMode,
        smartShuffle: Boolean
    ) {
        viewModelScope.launch {
            val current = userProfile.value ?: UserProfileEntity()
            repository.saveProfile(
                current.copy(
                    userName = name.ifBlank { "Music Lover" },
                    favoriteGenres = genres,
                    preferredMoods = moods,
                    themeMode = themeMode,
                    smartShuffleEnabled = smartShuffle,
                    onboardingCompleted = true
                )
            )
            playbackController.setSmartShuffleEnabled(smartShuffle)
            _statusMessage.value = "Studio profile updated"
        }
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        repository = container.musicRepository,
                        playbackController = container.playbackController,
                        aiEngine = container.recommendationEngine
                    ) as T
                }
            }
    }
}
