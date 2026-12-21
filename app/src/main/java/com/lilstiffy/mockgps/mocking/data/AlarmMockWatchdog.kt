package com.lilstiffy.mockgps.mocking.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.lilstiffy.mockgps.mocking.domain.MockWatchdog

/**
 * Checks on the saved session with a one-shot alarm about a minute ahead; each check sets the
 * next one. An exact alarm is used when allowed because Android lets those start a foreground
 * service from the background; otherwise an inexact one, which may be late and may be refused.
 */
class AlarmMockWatchdog(private val context: Context) : MockWatchdog {

    private val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun watch() {
        val at = SystemClock.elapsedRealtime() + CHECK_INTERVAL_MS
        val check = checkIntent()
        try {
            if (canScheduleExact()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, check)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, check)
            }
        } catch (e: SecurityException) {
            // The exact-alarm permission was taken away between the check and the call.
            Log.w(TAG, "Exact alarm refused, using an inexact one", e)
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, check)
        }
    }

    override fun stopWatching() {
        alarms.cancel(checkIntent())
    }

    // Below API 31 exact alarms are always allowed.
    private fun canScheduleExact() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    private fun checkIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, MockWatchdogReceiver::class.java).setAction(MockWatchdogReceiver.ACTION_CHECK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private companion object {
        const val TAG = "AlarmMockWatchdog"
        const val CHECK_INTERVAL_MS = 60_000L
    }
}
