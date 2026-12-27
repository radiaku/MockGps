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
import com.lilstiffy.mockgps.mocking.domain.MockProblem
import com.lilstiffy.mockgps.mocking.domain.MockState
import com.lilstiffy.mockgps.mocking.domain.ObservedFix
import com.lilstiffy.mockgps.mocking.domain.mockProblem
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reports the chosen point as the GPS and network location. While mocking it runs in the
 * foreground, with a notification and a wake lock, so the system doesn't stop it in the
 * background. The running session is saved, so a restarted service resumes it until the user
 * stops it.
 */
class MockLocationService : Service() {

    companion object {
        const val TAG = "MockLocationService"
        private const val NANOS_PER_MILLI = 1_000_000L
        private const val ACTION_STOP = "com.lilstiffy.mockgps.action.STOP_MOCKING"
        private const val ACTION_RESUME = "com.lilstiffy.mockgps.action.RESUME_MOCKING"
        private const val ACTION_SHOW_NOTIFICATION = "com.lilstiffy.mockgps.action.SHOW_NOTIFICATION"
        private const val NOTIFICATION_ID = 1

        // Network is mocked too: apps that read it in parallel with GPS (e.g. MiChat) would
        // otherwise keep the real location while only GPS moves.
        private val PROVIDERS = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)

        // Pushing often keeps the fake fix fresh; while stuck there is no point hammering the system.
        private const val PUSH_INTERVAL_MS = 200L
        private const val STUCK_INTERVAL_MS = 2_000L

        // The permission check is a call into the system, so once per second is plenty.
        private const val SETUP_CHECK_INTERVAL_MS = 1_000L

        /** Whether a service in this process is mocking; false again after the process is killed. */
        @Volatile
        var isRunning = false
            private set

        /** For the watchdog: resumes the saved session, started with startForegroundService. */
        fun resumeIntent(context: Context): Intent =
            Intent(context, MockLocationService::class.java).setAction(ACTION_RESUME)
    }

    @Volatile
    var isMocking = false
        private set(value) {
            field = value
            isRunning = value
        }

    /** The point to report. Null until a target is set; mocking won't start without one. */
    var latLng: LatLng? = null

    /** Why the running session isn't reaching the phone, or null when it is. */
    @Volatile
    private var problem: MockProblem? = null

    /** The place name for the notification, once the address lookup is back. */
    private var placeName: String? = null

    /** Called on the main thread when mocking starts, stops, resumes or its problem changes. */
    var onStateChanged: ((MockState) -> Unit)? = null

    private var wakeLock: PowerManager.WakeLock? = null

    private val notification by lazy {
        MockingNotification(this, ACTION_STOP, ACTION_SHOW_NOTIFICATION)
    }

    private val locationManager by lazy {
        getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    private val container: AppContainer
        get() = (application as MockGpsApp).container

    private val pausedNotification by lazy { MockingPausedNotification(this) }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMockingLocation()
        } else if (intent?.action == ACTION_SHOW_NOTIFICATION) {
            // The user swiped the notification away (Android 14+ allows it even for an ongoing
            // foreground service). While mocking, put it straight back: it is the sign that the
            // location is fake, and the way to stop and to get back to the app.
            if (isMocking) latLng?.let { postNotification(it) }
        } else if (!isMocking) {
            // A null intent is a restart by the system; either way, pick up a session still running.
            container.mockSessionStore.activeTarget()?.let {
                latLng = it
                startMockingLocation(resuming = true)
            }
        } else if (intent?.action == ACTION_RESUME) {
            // The watchdog raced a restart and found us mocking. It used startForegroundService,
            // which must be answered with startForeground, even now. Only for this action:
            // MainActivity calls startService on every launch and needs nothing.
            latLng?.let { enterForeground(it) }
        }
        if (intent?.action == ACTION_RESUME && !isMocking) {
            // Resuming failed, or the user stopped in the meantime. The watchdog's
            // startForegroundService still has to be answered with startForeground: stopping
            // without it crashes the app all the same. So enter the foreground, then leave.
            // A later check or opening the app tries again.
            enterForeground(latLng ?: container.history.latest())
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder {
        return MockLocationBinder()
    }

    override fun onDestroy() {
        // The system tore us down, the user didn't stop: keep the saved session for a resume.
        isMocking = false
        problem = null
        releaseWakeLock()
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
    }

    fun currentState() = MockState(isMocking, latLng, problem)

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
        problem = null
        placeName = null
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
                pausedNotification.show()
                container.mockWatchdog.watch()
            } else {
                container.mockSessionStore.clear()
                container.mockWatchdog.stopWatching()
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
        container.mockWatchdog.watch()
        pausedNotification.cancel()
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
        container.mockWatchdog.stopWatching()
        pausedNotification.cancel()
        if (!isMocking) return
        isMocking = false
        problem = null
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
        // The current name and problem: entering again while mocking must not blank them.
        val shown = notification.build(target, placeName, problem)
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

    /** Updates the notification: the place name once the address lookup is back, or a problem. */
    private fun showPlaceName(target: LatLng, addressLine: String?) {
        if (!isMocking || latLng != target || addressLine == null) return
        placeName = addressLine
        postNotification(target)
    }

    private fun postNotification(target: LatLng) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(this)
            .notify(NOTIFICATION_ID, notification.build(target, placeName, problem))
    }

    /** Adds the fake providers and turns them on; false when Android refuses any of them. */
    private fun addTestProviders(): Boolean = PROVIDERS.all(::addTestProvider)

    /** Adds one fake provider and turns it on; false when Android refuses it. */
    private fun addTestProvider(provider: String): Boolean {
        try {
            locationManager.addTestProvider(
                provider,
                true, // requiresNetwork
                false, // requiresSatellite
                false, // requiresCell
                false, // hasMonetaryCost
                false, // supportsAltitude
                false, // supportsSpeed
                false, // supportsBearing
                if (provider == LocationManager.GPS_PROVIDER) {
                    ProviderProperties.POWER_USAGE_HIGH
                } else {
                    ProviderProperties.POWER_USAGE_LOW
                },
                ProviderProperties.ACCURACY_FINE
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "Couldn't add the $provider test provider", e)
            return false
        } catch (e: IllegalArgumentException) {
            // Already there (another app's, or ours from before): use it.
        }
        return try {
            locationManager.setTestProviderEnabled(provider, true)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Couldn't enable the $provider test provider", e)
            false
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Couldn't enable the $provider test provider", e)
            false
        }
    }

    /**
     * Pushes the point to the fake GPS provider until mocking stops. Nothing in here may throw:
     * the provider is shared with every other mocking app, which can remove it at any time, and
     * Android drops our pushes without a word once we're no longer the mock location app. So the
     * loop watches for both, reports a [MockProblem] and keeps retrying until it works again.
     */
    private suspend fun mockLocation() {
        var providerReady = false
        var lastPushMillis = SystemClock.elapsedRealtime()
        var lastSetupCheck = 0L
        var setupProblem: MockProblem? = null
        var lastProblem: MockProblem? = null

        while (isMocking) {
            val target = latLng ?: break

            val now = SystemClock.elapsedRealtime()
            if (lastSetupCheck == 0L || now - lastSetupCheck >= SETUP_CHECK_INTERVAL_MS) {
                lastSetupCheck = now
                val setup = container.mockLocationSetup
                setupProblem = mockProblem(
                    isDeveloperOptionsOn = setup.isDeveloperOptionsEnabled(),
                    isSelectedMockApp = setup.isSelectedMockLocationApp(),
                    lastFix = null,
                    ourLastPushMillis = lastPushMillis,
                    target = target,
                )
                // Back from a lost permission: the provider may be gone, so add it again.
                if (setupProblem != null) providerReady = false
            }

            var current = setupProblem
            if (current == null) {
                if (!providerReady) providerReady = addTestProviders()
                if (providerReady) {
                    current = otherAppProblem(target, lastPushMillis)
                    lastPushMillis = push(target) ?: run {
                        // Provider removed behind our back, or permission just lost: re-check both.
                        providerReady = false
                        lastSetupCheck = 0L
                        lastPushMillis
                    }
                }
            }

            lastProblem = current
            reportProblem(current)
            delay(if (current != null || !providerReady) STUCK_INTERVAL_MS else PUSH_INTERVAL_MS)
        }

        removeTestProviders(otherAppIsMocking = lastProblem == MockProblem.OTHER_APP_MOCKING)
    }

    /**
     * Pushes [target] to every fake provider; returns when it was pushed (elapsed clock), or null
     * if any provider refused it.
     */
    private fun push(target: LatLng): Long? {
        var pushedAt: Long? = null
        for (provider in PROVIDERS) {
            val fix = Location(provider).apply {
                latitude = target.latitude
                longitude = target.longitude
                altitude = 12.5
                time = System.currentTimeMillis()
                accuracy = 2f
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            }
            try {
                locationManager.setTestProviderLocation(provider, fix)
                pushedAt = fix.elapsedRealtimeNanos / NANOS_PER_MILLI
            } catch (e: SecurityException) {
                Log.w(TAG, "Couldn't push the $provider location", e)
                return null
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Couldn't push the $provider location", e)
                return null
            }
        }
        return pushedAt
    }

    /** [MockProblem.OTHER_APP_MOCKING] when the phone's latest fix is another app's, else null. */
    private fun otherAppProblem(target: LatLng, ourLastPushMillis: Long): MockProblem? {
        val last = try {
            locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        } catch (e: SecurityException) {
            null
        } ?: return null
        return mockProblem(
            isDeveloperOptionsOn = true,
            isSelectedMockApp = true,
            lastFix = ObservedFix(
                LatLng(last.latitude, last.longitude),
                last.elapsedRealtimeNanos / NANOS_PER_MILLI
            ),
            ourLastPushMillis = ourLastPushMillis,
            target = target,
        )
    }

    /** Remembers [newProblem] and, when it changed, tells the notification and listeners on the main thread. */
    @OptIn(DelicateCoroutinesApi::class)
    private fun reportProblem(newProblem: MockProblem?) {
        if (newProblem == problem) return
        problem = newProblem
        GlobalScope.launch(Dispatchers.Main) {
            if (!isMocking) return@launch
            latLng?.let { postNotification(it) }
            onStateChanged?.invoke(currentState())
        }
    }

    /** Without this providers keep reporting the last fake point after mocking stops. */
    private fun removeTestProviders(otherAppIsMocking: Boolean) {
        // A new session may have started (and added the providers again) as this loop ended.
        if (isMocking) return
        // The providers are system-wide: removing them would end the other app's session too.
        if (otherAppIsMocking) return
        for (provider in PROVIDERS) {
            try {
                locationManager.setTestProviderEnabled(provider, false)
            } catch (e: SecurityException) {
                Log.w(TAG, "Couldn't disable the $provider test provider", e)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Couldn't disable the $provider test provider", e)
            }
            try {
                locationManager.removeTestProvider(provider)
            } catch (e: SecurityException) {
                Log.w(TAG, "Couldn't remove the $provider test provider", e)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Couldn't remove the $provider test provider", e)
            }
        }
    }

    inner class MockLocationBinder : Binder() {
        fun getService(): MockLocationService {
            return this@MockLocationService
        }
    }
}
