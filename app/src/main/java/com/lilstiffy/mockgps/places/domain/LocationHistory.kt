package com.lilstiffy.mockgps.places.domain

import com.google.android.gms.maps.model.LatLng

/** Points that have been mocked, oldest first. */
interface LocationHistory {
    /** The most recently added point, or [DEFAULT_LOCATION] when the history is empty. */
    fun latest(): LatLng

    /** Adds the point unless an equal one is already in the history. */
    fun add(latLng: LatLng)

    companion object {
        /** New York City, used before anything has been mocked. */
        val DEFAULT_LOCATION = LatLng(40.712776, -74.005974)
    }
}
