package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.data.local.entity.ListeningEventEntity
import kotlinx.coroutines.flow.Flow

data class ArtistPlayCount(val artist: String, val plays: Int, val totalMs: Long)
data class MonthlyStat(val yearMonth: String, val totalMs: Long, val playCount: Int)

@Dao
interface AnalyticsDao {
    @Insert
    suspend fun insertEvent(event: ListeningEventEntity)

    @Query("SELECT COALESCE(SUM(playedDurationMs), 0) FROM listening_events")
    fun observeTotalListeningMs(): Flow<Long>

    @Query("SELECT * FROM listening_events ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentEvents(): Flow<List<ListeningEventEntity>>

    @Query("SELECT * FROM listening_events ORDER BY timestamp DESC LIMIT 50")
    suspend fun getRecentEventsOnce(): List<ListeningEventEntity>

    @Query(
        """
        SELECT artist, COUNT(*) as plays, SUM(playedDurationMs) as totalMs 
        FROM listening_events 
        WHERE wasSkipped = 0 
        GROUP BY artist 
        ORDER BY totalMs DESC 
        LIMIT 8
        """
    )
    fun observeTopArtists(): Flow<List<ArtistPlayCount>>

    @Query(
        """
        SELECT yearMonth, SUM(playedDurationMs) as totalMs, COUNT(*) as playCount 
        FROM listening_events 
        GROUP BY yearMonth 
        ORDER BY yearMonth DESC 
        LIMIT 6
        """
    )
    fun observeMonthlyStats(): Flow<List<MonthlyStat>>
}
