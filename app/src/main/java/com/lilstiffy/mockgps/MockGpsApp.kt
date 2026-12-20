package com.lilstiffy.mockgps

import android.app.Application

class MockGpsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
