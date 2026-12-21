package com.lilstiffy.mockgps.mocking.data

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.lilstiffy.mockgps.MainActivity
import com.lilstiffy.mockgps.R
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.MockProblem

/**
 * The ongoing notification shown while mocking: the place name first, the coordinates under
 * it (the whole address when expanded), a tap opens the app and a Stop action sends
 * [stopAction] to the service. Swiping it away sends [showAgainAction]: from Android 14 users
 * can dismiss even an ongoing foreground-service notification, and the service puts it back.
 */
internal class MockingNotification(
    private val service: Service,
    private val stopAction: String,
    private val showAgainAction: String,
) {
    /**
     * Builds the notification for [target]; [addressLine] is null until the place name is known.
     * A [problem] replaces the usual text, so the user sees at once that nothing is being faked.
     */
    fun build(target: LatLng, addressLine: String?, problem: MockProblem? = null): Notification {
        createChannel()

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val openApp = PendingIntent.getActivity(
            service, 0, Intent(service, MainActivity::class.java), flags
        )
        val stop = PendingIntent.getService(
            service, 1, Intent(service, service::class.java).setAction(stopAction), flags
        )
        val showAgain = PendingIntent.getService(
            service, 2, Intent(service, service::class.java).setAction(showAgainAction), flags
        )

        if (problem != null) {
            // Tapping opens the app, where the footer has a Fix button for the setup problems.
            return NotificationCompat.Builder(service, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_my_location)
                .setContentTitle(PROBLEM_TITLE)
                .setContentText(problemNotificationText(problem))
                .setStyle(NotificationCompat.BigTextStyle().bigText(problemNotificationText(problem)))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(openApp)
                .setDeleteIntent(showAgain)
                .addAction(0, "Stop", stop)
                .build()
        }

        val name = placeTitle(addressLine)
        val coordinates = coordinatesText(target)
        // Not in the header (sub text): some phones put the header on the title's line, which
        // leaves the place name almost no room.
        val status = "Mocking · $coordinates"
        return NotificationCompat.Builder(service, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_my_location)
            .setContentTitle(name ?: "Mocking location")
            .setContentText(if (name != null) status else coordinates)
            // Expanded: the whole address, which the one-line title cuts off.
            .setStyle(
                name?.let {
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle("Mocking location")
                        .bigText("$it\n$coordinates")
                }
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp)
            .setDeleteIntent(showAgain)
            .addAction(0, "Stop", stop)
            .build()
    }

    private fun createChannel() {
        NotificationManagerCompat.from(service).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Mocking")
                .build()
        )
    }

    private companion object {
        const val CHANNEL_ID = "mocking"
    }
}
