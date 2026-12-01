package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.SongEntity
import com.example.data.repository.MusicRepository
import com.example.di.AppContainer
import com.example.domain.ai.AiAssistantEngine
import com.example.domain.ai.AiRecommendationEngine
import com.example.domain.ai.AssistantResponse
import com.example.domain.model.Mood
import com.example.player.PlaybackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AiDiscoverViewModel(
    private val repository: MusicRepository,
    private val aiEngine: AiRecommendationEngine,
    private val assistantEngine: AiAssistantEngine,
    private val playbackController: PlaybackController
) : ViewModel() {

    private val _selectedMood = MutableStateFlow<Mood?>(null)
    val selectedMood: StateFlow<Mood?> = _selectedMood.asStateFlow()

    private val _assistantResponse = MutableStateFlow<AssistantResponse?>(null)
    val assistantResponse: StateFlow<AssistantResponse?> = _assistantResponse.asStateFlow()

    private val _savedMixNotice = MutableStateFlow<String?>(null)
    val savedMixNotice: StateFlow<String?> = _savedMixNotice.asStateFlow()

    val detectedMood: StateFlow<Mood> = combine(
        repository.allSongs, repository.recentEvents, repository.userProfile
    ) { songs, events, profile ->
        aiEngine.detectCurrentMood(events, songs.associateBy { it.id }, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Mood.RELAX)

    val moodTracks: StateFlow<List<SongEntity>> = combine(
        repository.allSongs, repository.userProfile, _selectedMood, detectedMood
    ) { songs, profile, selected, detected ->
        val activeMood = selected ?: detected
        aiEngine.recommendSongs(songs, profile, targetMood = activeMood, limit = 15)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectMood(mood: Mood) {
        _selectedMood.value = mood
    }

    fun clearSavedMixNotice() {
        _savedMixNotice.value = null
    }

    fun askAssistant(query: String) {
        viewModelScope.launch {
            val songs = repository.allSongs.first()
            val profile = repository.userProfile.first()
            val response = assistantEngine.processQuery(query, songs, profile)
            _assistantResponse.value = response
            if (response.detectedMood != null) {
                _selectedMood.value = response.detectedMood
            }
            if (response.autoPlay && response.recommendedSongs.isNotEmpty()) {
                playbackController.playSong(
                    response.recommendedSongs.first(),
                    response.recommendedSongs,
                    profile
                )
            }
        }
    }

    fun generateAndSaveMoodPlaylist(mood: Mood) {
        viewModelScope.launch {
            repository.generateMoodPlaylist(mood)
            _savedMixNotice.value = "Saved \"${mood.displayName} ${mood.emoji} AI Mix\" to your Library"
        }
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AiDiscoverViewModel(
                        repository = container.musicRepository,
                        aiEngine = container.recommendationEngine,
                        assistantEngine = container.assistantEngine,
                        playbackController = container.playbackController
                    ) as T
                }
            }
    }
}
