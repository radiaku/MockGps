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
import androidx.core.location.LocationManagerCompat
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.MyLocationFinder
import com.lilstiffy.mockgps.places.domain.MyLocationResult
import java.util.concurrent.TimeUnit

/**
 * Uses the platform [LocationManager]. Fixes marked as mock are ignored, so a running or stale
 * mock session is never taken as the real location. The callback is delivered on the main thread.
 */
class AndroidMyLocationFinder(private val context: Context) : MyLocationFinder {
    private val locationManager by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }
    private val mainExecutor = ContextCompat.getMainExecutor(context)

    // The androidx CancellationSignal is the only type the compat getCurrentLocation accepts.
    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    override fun find(onResult: (MyLocationResult) -> Unit) {
        val hasFine = isGranted(ACCESS_FINE_LOCATION)
        if (!hasFine && !isGranted(ACCESS_COARSE_LOCATION)) {
            onResult(MyLocationResult.NoPermission)
            return
        }
        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            onResult(MyLocationResult.LocationOff)
            return
        }

        val providers = enabledProviders(hasFine)
        val lastKnown = freshestLastKnown(providers)
        if (lastKnown != null && ageMs(lastKnown) < RECENT_MS) {
            onResult(MyLocationResult.Found(lastKnown.toLatLng()))
            return
        }

        val provider = providers.firstOrNull()
        if (provider == null) {
            onResult(lastKnown.toResult())
            return
        }
        try {
            LocationManagerCompat.getCurrentLocation(
                locationManager, provider, androidx.core.os.CancellationSignal(), mainExecutor
            ) { current ->
                if (current != null && !LocationCompat.isMock(current)) {
                    onResult(MyLocationResult.Found(current.toLatLng()))
                } else {
                    onResult(freshestLastKnown(providers).toResult())
                }
            }
        } catch (e: SecurityException) {
            onResult(lastKnown.toResult())
        } catch (e: IllegalArgumentException) {
            onResult(lastKnown.toResult())
        }
    }

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Enabled providers, best first: fused (API 31+), network, then GPS (fine permission only). */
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

    private fun Location.toLatLng() = LatLng(latitude, longitude)

    private fun Location?.toResult(): MyLocationResult =
        if (this == null) MyLocationResult.NotFound else MyLocationResult.Found(toLatLng())

    private companion object {
        val RECENT_MS = TimeUnit.MINUTES.toMillis(2)
    }
}
