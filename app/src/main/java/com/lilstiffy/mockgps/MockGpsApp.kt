package com.lilstiffy.mockgps

import android.app.Application
import com.lilstiffy.mockgps.core.haptics.VibratorService
import com.lilstiffy.mockgps.places.data.StorageManager

class MockGpsApp : Application() {
    companion object {
        lateinit var shared: MockGpsApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        shared = this
        StorageManager.initialise(this)
        VibratorService.initialise(this)
    }

}