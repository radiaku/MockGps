package com.lilstiffy.mockgps.places.data

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.MyLocationUpdates
import java.util.concurrent.TimeUnit

/**
 * Listens on every enabled provider at once. While mocking, GPS and fused report the fake point
 * (dropped as mock) but the network provider still reports the real one, so the dot stays real.
 */
class AndroidMyLocationUpdates(private val context: Context) : MyLocationUpdates {
    private val locationManager by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private val listeners = mutableListOf<LocationListenerCompat>()
    private var latest: Location? = null

    @SuppressLint("MissingPermission")
    override fun start(onLocation: (LatLng) -> Unit) {
        stop()
        val hasFine = isGranted(ACCESS_FINE_LOCATION)
        if (!hasFine && !isGranted(ACCESS_COARSE_LOCATION)) return

        val request = LocationRequestCompat.Builder(INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_DISTANCE_M)
            .build()
        val accepted = { location: Location ->
            if (shouldAccept(location)) {
                latest = location
                onLocation(LatLng(location.latitude, location.longitude))
            }
        }
        for (provider in enabledProviders(hasFine)) {
            val listener = LocationListenerCompat { location -> accepted(location) }
            try {
                LocationManagerCompat.requestLocationUpdates(
                    locationManager, provider, request, mainExecutor, listener
                )
                listeners += listener
            } catch (e: SecurityException) {
                // Permission was revoked meanwhile; skip this provider.
            } catch (e: IllegalArgumentException) {
                // The provider vanished; skip it.
            }
        }

        freshestLastKnown(enabledProviders(hasFine))?.let(accepted)
    }

    override fun stop() {
        for (listener in listeners) {
            try {
                // The compat call: below API 31 the compat request wraps the listener, so the
                // platform removeUpdates(listener) would leave it registered.
                LocationManagerCompat.removeUpdates(locationManager, listener)
            } catch (e: SecurityException) {
                // Nothing left to remove.
            }
        }
        listeners.clear()
        latest = null
    }

    /** Not a mock fix, and not clearly worse than a recent one from another provider. */
    private fun shouldAccept(location: Location): Boolean {
        if (LocationCompat.isMock(location)) return false
        val previous = latest ?: return true
        return location.accuracy <= previous.accuracy + ACCURACY_SLACK_M ||
            ageMs(previous) > STALE_MS
    }

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Enabled providers: fused (API 31+), network, and GPS (fine permission only). */
    private fun enabledProviders(hasFine: Boolean): List<String> {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (hasFine) add(LocationManager.GPS_PROVIDER)
        }
        return candidates.filter { provider ->
            try {
                LocationManagerCompat.hasProvider(locationManager, provider) &&
                    locationManager.isProviderEnabled(provider)
            } catch (e: IllegalArgumentException) {
                false
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun freshestLastKnown(providers: List<String>): Location? =
        providers.mapNotNull { provider ->
            try {
                locationManager.getLastKnownLocation(provider)
            } catch (e: SecurityException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        }
            .filter { !LocationCompat.isMock(it) }
            .maxByOrNull { it.elapsedRealtimeNanos }

    private fun ageMs(location: Location): Long =
        TimeUnit.NANOSECONDS.toMillis(SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos)

    private companion object {
        const val INTERVAL_MS = 5_000L
        const val MIN_DISTANCE_M = 5f
        const val ACCURACY_SLACK_M = 10f
        val STALE_MS = TimeUnit.SECONDS.toMillis(20)
    }
}
