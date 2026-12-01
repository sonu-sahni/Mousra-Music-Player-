package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AuraBeatApp

class LibraryScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = try {
        val repository = (applicationContext as AuraBeatApp).container.musicRepository
        repository.syncLocalLibrary()
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}
