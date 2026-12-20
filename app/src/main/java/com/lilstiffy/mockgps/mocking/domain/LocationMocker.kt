package com.lilstiffy.mockgps.mocking.domain

import com.google.android.gms.maps.model.LatLng

/** Feeds a chosen point to the device as its GPS location. */
interface LocationMocker {
    val isMocking: Boolean

    /** The point to report. While mocking, a new target takes effect on the next update. */
    fun setTarget(latLng: LatLng)

    /** Starts mocking if stopped, stops it if running. */
    fun toggle()
}
