package com.example

import android.app.Application
import com.example.data.db.FormatProDatabase
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.engine.ConversionEngine
import com.example.service.BatchQueueManager
import com.example.service.NotificationHelper

class AppContainer(application: Application) {
    val database = FormatProDatabase.getInstance(application)
    val historyRepository = HistoryRepository(database.historyDao())
    val settingsRepository = SettingsRepository(application)
    val conversionEngine = ConversionEngine(application)
    val queueManager = BatchQueueManager(application, conversionEngine, historyRepository)
}

class FormatProApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        container = AppContainer(this)
    }
}
