package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AuraBeatApp

class AiProfileUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = try {
        val container = (applicationContext as AuraBeatApp).container
        val songs = container.musicDao.getAllSongsOnce().associateBy { it.id }
        val events = container.analyticsDao.getRecentEventsOnce()
        if (events.isNotEmpty() && songs.isNotEmpty()) {
            val dominantMood = container.recommendationEngine.detectCurrentMood(events, songs, null)
            container.musicRepository.generateMoodPlaylist(dominantMood)
        }
        Result.success()
    } catch (_: Exception) {
        Result.success()
    }
}
