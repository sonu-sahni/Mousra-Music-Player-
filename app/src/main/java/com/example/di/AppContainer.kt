package com.example.di

import android.content.Context
import androidx.room.Room
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.example.data.local.AuraBeatDatabase
import com.example.data.local.dao.AnalyticsDao
import com.example.data.local.dao.MusicDao
import com.example.data.local.dao.UserDao
import com.example.data.repository.MusicRepository
import com.example.data.scanner.LocalAudioScanner
import com.example.domain.ai.AiAssistantEngine
import com.example.domain.ai.AiRecommendationEngine
import com.example.domain.ai.MoodClassifier
import com.example.domain.ai.SmartShuffleEngine
import com.example.player.PlaybackController
import com.example.worker.AiProfileUpdateWorker
import com.example.worker.LibraryScanWorker

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AuraBeatDatabase by lazy {
        Room.databaseBuilder(appContext, AuraBeatDatabase::class.java, "aurabeat_ai.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    val musicDao: MusicDao by lazy { database.musicDao() }
    val analyticsDao: AnalyticsDao by lazy { database.analyticsDao() }
    val userDao: UserDao by lazy { database.userDao() }

    val moodClassifier: MoodClassifier by lazy { MoodClassifier() }
    val recommendationEngine: AiRecommendationEngine by lazy { AiRecommendationEngine(moodClassifier) }
    val smartShuffleEngine: SmartShuffleEngine by lazy { SmartShuffleEngine(recommendationEngine) }
    val assistantEngine: AiAssistantEngine by lazy { AiAssistantEngine(recommendationEngine) }

    val localAudioScanner: LocalAudioScanner by lazy {
        LocalAudioScanner(appContext, moodClassifier)
    }

    val musicRepository: MusicRepository by lazy {
        MusicRepository(
            musicDao = musicDao,
            analyticsDao = analyticsDao,
            userDao = userDao,
            scanner = localAudioScanner,
            aiEngine = recommendationEngine
        )
    }

    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = appContext,
            repository = musicRepository,
            smartShuffleEngine = smartShuffleEngine
        )
    }

    val workerFactory: WorkerFactory by lazy {
        object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters
            ): ListenableWorker? = when (workerClassName) {
                LibraryScanWorker::class.java.name -> LibraryScanWorker(appContext, workerParameters)
                AiProfileUpdateWorker::class.java.name -> AiProfileUpdateWorker(appContext, workerParameters)
                else -> null
            }
        }
    }
}
