package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.repository.MusicRepository
import com.example.domain.ai.SmartShuffleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentSong: SongEntity? = null,
    val queue: List<SongEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val smartShuffleOn: Boolean = true,
    val repeatMode: Int = Player.REPEAT_MODE_OFF
)

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository,
    private val smartShuffleEngine: SmartShuffleEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var activeQueue: List<SongEntity> = emptyList()
    private var songStartedAtMs: Long = 0L
    private var lastTrackedSong: SongEntity? = null
    private var positionTickerJob: Job? = null
    private var pendingQueue: Pair<List<SongEntity>, Int>? = null

    init {
        connectToService()
    }

    private fun connectToService() {
        scope.launch {
            try {
                val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
                val mediaController = MediaController.Builder(context, token).buildAsync().await()
                controller = mediaController
                mediaController.addListener(playerListener)
                pendingQueue?.let { (songs, index) ->
                    pendingQueue = null
                    setQueueAndPlay(songs, index)
                } ?: syncStateFromPlayer(mediaController)
            } catch (_: Exception) {
                // Service may connect later when playback is explicitly initiated
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionTicker() else positionTickerJob?.cancel()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            finalizePreviousSongSession(reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
            controller?.let { syncStateFromPlayer(it) }
            songStartedAtMs = System.currentTimeMillis()
            lastTrackedSong = _state.value.currentSong
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                controller?.let { player ->
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = player.duration.coerceAtLeast(it.currentSong?.durationMs ?: 0L)
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private fun syncStateFromPlayer(player: MediaController) {
        val index = player.currentMediaItemIndex
        val song = activeQueue.getOrNull(index)
        _state.update {
            it.copy(
                currentSong = song,
                queue = activeQueue,
                currentIndex = index,
                isPlaying = player.isPlaying,
                durationMs = song?.durationMs ?: player.duration.coerceAtLeast(0L),
                positionMs = player.currentPosition.coerceAtLeast(0L),
                repeatMode = player.repeatMode
            )
        }
    }

    private fun finalizePreviousSongSession(manualSkip: Boolean) {
        val prev = lastTrackedSong ?: return
        val elapsed = (System.currentTimeMillis() - songStartedAtMs).coerceAtMost(prev.durationMs)
        if (elapsed < 2_000L) return
        val wasSkipped = manualSkip && elapsed < (prev.durationMs * 0.35f)
        scope.launch(Dispatchers.IO) {
            repository.recordPlaybackSession(prev, elapsed, wasSkipped)
        }
    }

    fun playSong(song: SongEntity, sourceList: List<SongEntity>, profile: UserProfileEntity? = null) {
        val ordered = if (_state.value.smartShuffleOn && sourceList.size > 1) {
            smartShuffleEngine.buildSmartQueue(sourceList, song, profile)
        } else {
            val idx = sourceList.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
            sourceList.drop(idx) + sourceList.take(idx)
        }
        setQueueAndPlay(ordered, startIndex = 0)
    }

    fun playQueueDirectly(songs: List<SongEntity>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        setQueueAndPlay(songs, startIndex.coerceIn(0, songs.lastIndex))
    }

    fun playQueueIndex(index: Int) {
        val player = controller ?: return
        if (index in activeQueue.indices) {
            player.seekTo(index, 0L)
            player.play()
        }
    }

    private fun setQueueAndPlay(songs: List<SongEntity>, startIndex: Int) {
        val player = controller
        if (player == null) {
            pendingQueue = songs to startIndex
            activeQueue = songs
            _state.update {
                it.copy(
                    currentSong = songs.getOrNull(startIndex),
                    queue = songs,
                    currentIndex = startIndex,
                    durationMs = songs.getOrNull(startIndex)?.durationMs ?: 0L
                )
            }
            connectToService()
            return
        }
        activeQueue = songs
        val mediaItems = songs.map { it.toMediaItem() }
        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        player.play()
        songStartedAtMs = System.currentTimeMillis()
        lastTrackedSong = songs.getOrNull(startIndex)
        syncStateFromPlayer(player)
        startPositionTicker()
    }

    fun syncSongUpdates(updatedSongs: List<SongEntity>) {
        if (activeQueue.isEmpty()) return
        val byId = updatedSongs.associateBy { it.id }
        val refreshedQueue = activeQueue.map { byId[it.id] ?: it }
        activeQueue = refreshedQueue
        val currentIdx = _state.value.currentIndex
        _state.update {
            it.copy(
                queue = refreshedQueue,
                currentSong = refreshedQueue.getOrNull(currentIdx) ?: it.currentSong?.let { cur -> byId[cur.id] ?: cur }
            )
        }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val player = controller ?: return
        if (player.currentPosition > 4_000L) {
            player.seekTo(0L)
        } else {
            player.seekToPreviousMediaItem()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _state.update { it.copy(positionMs = positionMs) }
    }

    fun setSmartShuffleEnabled(enabled: Boolean) {
        _state.update { it.copy(smartShuffleOn = enabled) }
    }

    fun toggleSmartShuffle(allSongs: List<SongEntity>, profile: UserProfileEntity?) {
        val next = !_state.value.smartShuffleOn
        _state.update { it.copy(smartShuffleOn = next) }
        val current = _state.value.currentSong ?: return
        if (next && allSongs.size > 2) {
            val reordered = smartShuffleEngine.buildSmartQueue(allSongs, current, profile)
            val player = controller ?: return
            val upcoming = reordered.drop(1).map { it.toMediaItem() }
            val currentIdx = player.currentMediaItemIndex
            if (currentIdx + 1 < player.mediaItemCount) {
                player.removeMediaItems(currentIdx + 1, player.mediaItemCount)
            }
            player.addMediaItems(upcoming)
            activeQueue = activeQueue.take(currentIdx + 1) + reordered.drop(1)
            _state.update { it.copy(queue = activeQueue) }
        }
    }

    fun cycleRepeatMode() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun SongEntity.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri?.let { Uri.parse(it) })
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }
}
