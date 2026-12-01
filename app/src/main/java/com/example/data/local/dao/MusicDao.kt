package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistSongCrossRef
import com.example.data.local.entity.PlaylistWithSongs
import com.example.data.local.entity.SongEntity
import com.example.domain.model.Mood
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs ORDER BY title ASC")
    fun observeAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs")
    suspend fun getAllSongsOnce(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getSongById(id: Long): SongEntity?

    @Query("SELECT * FROM songs WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isLiked = 1 ORDER BY title ASC")
    fun observeLikedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE playCount > 0 ORDER BY playCount DESC LIMIT 15")
    fun observeMostPlayed(): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewSongs(songs: List<SongEntity>)

    @Update
    suspend fun updateSong(song: SongEntity)

    @Query("UPDATE songs SET isLiked = :liked, isDisliked = CASE WHEN :liked = 1 THEN 0 ELSE isDisliked END WHERE id = :songId")
    suspend fun setLiked(songId: Long, liked: Boolean)

    @Query("UPDATE songs SET isDisliked = :disliked, isLiked = CASE WHEN :disliked = 1 THEN 0 ELSE isLiked END WHERE id = :songId")
    suspend fun setDisliked(songId: Long, disliked: Boolean)

    @Query("UPDATE songs SET mood = :mood WHERE id = :songId")
    suspend fun updateSongMood(songId: Long, mood: Mood)

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedAt = :playedAt WHERE id = :songId")
    suspend fun recordPlay(songId: Long, playedAt: Long)

    @Query("UPDATE songs SET skipCount = skipCount + 1, lastPlayedAt = :playedAt WHERE id = :songId")
    suspend fun recordSkip(songId: Long, playedAt: Long)

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY isAiGenerated DESC, createdAt DESC")
    fun observePlaylistsWithSongs(): Flow<List<PlaylistWithSongs>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE playlistId = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSongToPlaylist(ref: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlists WHERE isAiGenerated = 1 AND moodTag = :mood")
    suspend fun deleteAiMoodPlaylist(mood: Mood)
}
