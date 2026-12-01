package com.example

import android.app.Application
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import com.example.di.AppContainer
import com.example.worker.AiProfileUpdateWorker
import com.example.worker.LibraryScanWorker
import java.util.concurrent.TimeUnit

class AuraBeatApp : Application(), Configuration.Provider, ImageLoaderFactory {

    val container: AppContainer by lazy { AppContainer(this) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(container.workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        scheduleBackgroundTasks()
    }

    // Strict Coil RAM cap (15%) for smooth performance on 6GB RAM devices
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .crossfade(true)
            .build()

    private fun scheduleBackgroundTasks() {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val scanWork = PeriodicWorkRequestBuilder<LibraryScanWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        val aiWork = PeriodicWorkRequestBuilder<AiProfileUpdateWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        runCatching {
            val wm = WorkManager.getInstance(this)
            wm.enqueueUniquePeriodicWork("library_scan", ExistingPeriodicWorkPolicy.KEEP, scanWork)
            wm.enqueueUniquePeriodicWork("ai_mood_mix", ExistingPeriodicWorkPolicy.KEEP, aiWork)
        }
    }
}
