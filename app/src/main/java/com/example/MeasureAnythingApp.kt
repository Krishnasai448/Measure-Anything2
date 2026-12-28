package com.example

import android.app.Application
import com.example.ar.DeviceCapabilityManager
import com.example.data.local.MeasureAnythingDatabase
import com.example.data.repository.MeasurementHistoryRepository
import com.example.data.repository.UserPreferencesRepository

class AppContainer(application: Application) {
    val database: MeasureAnythingDatabase by lazy {
        MeasureAnythingDatabase.getInstance(application)
    }
    val historyRepository: MeasurementHistoryRepository by lazy {
        MeasurementHistoryRepository(database.measurementDao())
    }
    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(application)
    }
    val capabilityManager: DeviceCapabilityManager by lazy {
        DeviceCapabilityManager(application)
    }
}

class MeasureAnythingApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
