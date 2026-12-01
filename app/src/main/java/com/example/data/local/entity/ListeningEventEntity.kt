package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "listening_events")
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val songId: Long,
    val artist: String,
    val playedDurationMs: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val yearMonth: String, // e.g. "2026-12"
    val wasSkipped: Boolean = false
)
