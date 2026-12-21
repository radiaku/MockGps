package com.lilstiffy.mockgps.mocking.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.lilstiffy.mockgps.MockGpsApp
import com.lilstiffy.mockgps.mocking.domain.WatchdogAction
import com.lilstiffy.mockgps.mocking.domain.watchdogAction

/**
 * Wakes up on the watchdog alarm, after a reboot and after an app update. If a session the user
 * never stopped isn't being mocked, starts the service to resume it. Android lets a receiver
 * for these three broadcasts start a foreground service from the background.
 */
class MockWatchdogReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_CHECK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> check(context)
        }
    }

    private fun check(context: Context) {
        val container = (context.applicationContext as MockGpsApp).container
        val action = watchdogAction(
            hasSavedSession = container.mockSessionStore.activeTarget() != null,
            serviceIsMocking = MockLocationService.isRunning,
        )
        when (action) {
            WatchdogAction.StopWatching -> container.mockWatchdog.stopWatching()
            WatchdogAction.KeepWatching -> container.mockWatchdog.watch()
            WatchdogAction.Resume -> {
                // Next check first, so a failure below doesn't end the watching.
                container.mockWatchdog.watch()
                resume(context)
            }
        }
    }

    private fun resume(context: Context) {
        try {
            ContextCompat.startForegroundService(context, MockLocationService.resumeIntent(context))
        } catch (e: IllegalStateException) {
            // Includes ForegroundServiceStartNotAllowedException. Keep the session: the next
            // check or opening the app tries again.
            Log.w(TAG, "Couldn't resume mocking from the background", e)
            MockingPausedNotification(context).show()
        } catch (e: SecurityException) {
            Log.w(TAG, "Couldn't resume mocking from the background", e)
            MockingPausedNotification(context).show()
        }
    }

    companion object {
        private const val TAG = "MockWatchdogReceiver"
        const val ACTION_CHECK = "com.lilstiffy.mockgps.action.CHECK_MOCKING"
    }
}
