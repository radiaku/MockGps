package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** Reports the device's real location as it changes (never a mocked fix). */
interface MyLocationUpdates {
    /** Starts reporting to [onLocation] on the main thread, replacing any earlier listener. Does nothing without location permission. */
    fun start(onLocation: (LatLng) -> Unit)

    fun stop()
}
