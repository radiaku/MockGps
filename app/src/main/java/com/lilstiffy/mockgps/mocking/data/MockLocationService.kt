package com.lilstiffy.mockgps.mocking.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.lilstiffy.mockgps.AppContainer
import com.lilstiffy.mockgps.MockGpsApp
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.MockState
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

/**
 * Reports the chosen point as the GPS location. While mocking it runs in the foreground, with a
 * notification and a wake lock, so the system doesn't stop it in the background. The running
 * session is saved, so a restarted service resumes it until the user stops it.
 */
class MockLocationService : Service() {

    companion object {
        const val TAG = "MockLocationService"
        private const val ACTION_STOP = "com.lilstiffy.mockgps.action.STOP_MOCKING"
        private const val NOTIFICATION_ID = 1
    }

    @Volatile
    var isMocking = false
        private set

    /** The point to report. Null until a target is set; mocking won't start without one. */
    var latLng: LatLng? = null

    /** Called on the main thread when mocking starts, stops or resumes. */
    var onStateChanged: ((MockState) -> Unit)? = null

    private var wakeLock: PowerManager.WakeLock? = null

    private val notification by lazy { MockingNotification(this, ACTION_STOP) }

    private val locationManager by lazy {
        getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    private val container: AppContainer
        get() = (application as MockGpsApp).container

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMockingLocation()
        } else if (!isMocking) {
            // A null intent is a restart by the system; either way, pick up a session still running.
            container.mockSessionStore.activeTarget()?.let {
                latLng = it
                startMockingLocation(resuming = true)
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder {
        return MockLocationBinder()
    }

    override fun onDestroy() {
        // The system tore us down, the user didn't stop: keep the saved session for a resume.
        isMocking = false
        releaseWakeLock()
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
    }

    fun currentState() = MockState(isMocking, latLng)

    fun toggleMocking() {
        if (isMocking) stopMockingLocation() else startMockingLocation()
    }

    /** [resuming]: picking up a saved session rather than a Start the user just pressed. */
    @OptIn(DelicateCoroutinesApi::class)
    private fun startMockingLocation(resuming: Boolean = false) {
        val target = latLng
        if (target == null) {
            Log.w(TAG, "Mock location not started: no target point")
            return
        }

        // Will be added to location history if not existing.
        container.history.add(target)

        if (isMocking) return
        isMocking = true
        acquireWakeLock()
        if (!enterForeground(target)) {
            // Can't be kept alive in the background, so don't pretend to: stop.
            isMocking = false
            releaseWakeLock()
            if (resuming) {
                // Android may refuse a foreground start from the background (e.g. without the
                // battery optimisation exemption). The user never stopped, so keep the session:
                // opening the app resumes it.
                Log.w(TAG, "Couldn't resume mocking in the background; resumes when the app opens")
            } else {
                container.mockSessionStore.clear()
                Toast.makeText(
                    applicationContext,
                    "Couldn't keep mocking in the background",
                    Toast.LENGTH_SHORT
                ).show()
            }
            onStateChanged?.invoke(currentState())
            return
        }
        container.mockSessionStore.save(target)
        container.geocoder.addressLine(target) { showPlaceName(target, it) }
        GlobalScope.launch(Dispatchers.IO) {
            mockLocation()
        }
        Log.d(TAG, "Mock location started")
        onStateChanged?.invoke(currentState())
    }

    /** The user asked to stop (app button or notification action): forget the session too. */
    private fun stopMockingLocation() {
        container.mockSessionStore.clear()
        if (!isMocking) return
        isMocking = false
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        Log.d(TAG, "Mock location stopped")
        onStateChanged?.invoke(currentState())
    }

    // Held as long as the user keeps mocking; released when they stop or the service is destroyed.
    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MockGps:mocking")
            .also { it.acquire() }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    /** Returns false when the system doesn't let us run in the foreground right now. */
    private fun enterForeground(target: LatLng): Boolean {
        val shown = notification.build(target, addressLine = null)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Not "location": from API 34 that type needs while-in-use location access, so
                // Android refuses it from the background (the tile, a resume). We read no
                // location; we only feed the test provider.
                startForeground(
                    NOTIFICATION_ID,
                    shown,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    shown,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, shown)
            }
            true
        } catch (e: IllegalStateException) {
            // Includes ForegroundServiceStartNotAllowedException.
            Log.w(TAG, "Couldn't start in the foreground", e)
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Couldn't start in the foreground", e)
            false
        }
    }

    /** Puts the place name at the top of the notification once the address lookup is back. */
    private fun showPlaceName(target: LatLng, addressLine: String?) {
        if (!isMocking || latLng != target || addressLine == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(this)
            .notify(NOTIFICATION_ID, notification.build(target, addressLine))
    }

    private fun addTestProvider(): Boolean {
        var successfullyAdded: Boolean

        val providerName = LocationManager.GPS_PROVIDER
        val requiresNetwork = true
        val requiresSatellite = false
        val requiresCell = false
        val hasMonetaryCost = false
        val supportsAltitude = false
        val supportsSpeed = false
        val supportsBearing = false
        val powerRequirement = ProviderProperties.POWER_USAGE_HIGH
        val accuracy = ProviderProperties.ACCURACY_FINE

        try {
            locationManager.addTestProvider(
                providerName,
                requiresNetwork,
                requiresSatellite,
                requiresCell,
                hasMonetaryCost,
                supportsAltitude,
                supportsSpeed,
                supportsBearing,
                powerRequirement,
                accuracy
            )
            successfullyAdded = true
            return successfullyAdded
        } catch (se: SecurityException) {
            val ctx = applicationContext
            GlobalScope.launch(Dispatchers.Main) {
                Toast.makeText(
                    ctx,
                    "Mock location failed, you must set this app as your selected mock locations app.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            successfullyAdded = false
            return successfullyAdded
        }
    }

    private suspend fun mockLocation() {
        val providerAdded = addTestProvider()
        if (!providerAdded)
            return

        locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true)

        while (isMocking) {
            val target = latLng ?: break
            val mockLocation = Location(LocationManager.GPS_PROVIDER).apply {
                // Set your mock coordinates here
                latitude = target.latitude
                longitude = target.longitude
                altitude = 12.5
                time = System.currentTimeMillis()
                accuracy = 2f
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            }

            locationManager.setTestProviderLocation(
                LocationManager.GPS_PROVIDER,
                mockLocation
            )
            // Sleep for a duration to simulate location update frequency
            kotlinx.coroutines.delay(200L)
        }

        removeTestProvider()
    }

    /** Without this GPS keeps reporting the last fake point after mocking stops. */
    private fun removeTestProvider() {
        // A new session may have started (and added the provider again) as this loop ended.
        if (isMocking) return
        try {
            locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false)
        } catch (e: SecurityException) {
            Log.w(TAG, "Couldn't disable the test provider", e)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Couldn't disable the test provider", e)
        }
        try {
            locationManager.removeTestProvider(LocationManager.GPS_PROVIDER)
        } catch (e: SecurityException) {
            Log.w(TAG, "Couldn't remove the test provider", e)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Couldn't remove the test provider", e)
        }
    }

    inner class MockLocationBinder : Binder() {
        fun getService(): MockLocationService {
            return this@MockLocationService
        }
    }
}
