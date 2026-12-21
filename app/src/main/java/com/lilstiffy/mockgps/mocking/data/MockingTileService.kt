package com.lilstiffy.mockgps.mocking.data

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.IBinder
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.lilstiffy.mockgps.AppContainer
import com.lilstiffy.mockgps.MainActivity
import com.lilstiffy.mockgps.MockGpsApp
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.MockState
import com.lilstiffy.mockgps.mocking.domain.missingStep
import com.lilstiffy.mockgps.places.domain.LocationHistory

/**
 * Quick Settings tile: shows whether mocking is on, and turns it on or off without opening
 * the app. When mocking can't start from here (nothing mocked yet, setup unfinished, or
 * Android refuses a location service started from the background), it opens the app.
 */
class MockingTileService : TileService() {

    private val container: AppContainer
        get() = (application as MockGpsApp).container

    private var bindRequested = false
    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val service = (binder as MockLocationService.MockLocationBinder).getService()
            container.mocker.attach(service)
            bound = true
            showState(container.mocker.state)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bound = false
        }
    }

    private val stateListener: (MockState) -> Unit = { showState(it) }

    override fun onStartListening() {
        super.onStartListening()
        container.mocker.addListener(stateListener)
        showState(container.mocker.state)
        // Bound while the panel is open, so the tile sees the real state and can toggle it.
        bindRequested = bindService(serviceIntent(), connection, Context.BIND_AUTO_CREATE)
    }

    override fun onStopListening() {
        container.mocker.removeListener(stateListener)
        if (bindRequested) unbindService(connection)
        bindRequested = false
        bound = false
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val mocker = container.mocker
        when {
            !bound -> openApp()
            mocker.state.isMocking -> mocker.toggle()
            !startHere() -> openApp()
        }
    }

    /** Starts mocking without opening the app; false when that isn't possible. */
    private fun startHere(): Boolean {
        if (container.mockLocationSetup.missingStep() != null) return false
        val target = startPoint() ?: return false
        try {
            // Started, not only bound, so mocking outlives the tile's binding.
            startService(serviceIntent())
        } catch (e: IllegalStateException) {
            return false
        }
        val mocker = container.mocker
        mocker.setTarget(target)
        mocker.toggle()
        return mocker.state.isMocking
    }

    /** The session the user never stopped, else the screen's point, else the last mocked one. */
    private fun startPoint(): LatLng? =
        container.mockSessionStore.activeTarget()
            ?: container.mocker.state.target
            ?: container.history.latest().takeIf { it != LocationHistory.DEFAULT_LOCATION }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            // The PendingIntent overload only exists from API 34, where this one throws.
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun showState(state: MockState) {
        val tile = qsTile ?: return
        tile.state = if (state.isMocking) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (state.isMocking) "On" else "Off"
        }
        tile.updateTile()
    }

    private fun serviceIntent() = Intent(this, MockLocationService::class.java)
}
