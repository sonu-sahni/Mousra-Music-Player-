package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Mood

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: String,
    val artworkUri: String?,
    val genre: String?,
    val mimeType: String?,
    val dateAddedSec: Long,
    val mood: Mood = Mood.RELAX,
    val featureVector: List<Float> = listOf(0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f),
    val playCount: Int = 0,
    val skipCount: Int = 0,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val lastPlayedAt: Long = 0L
)
