package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** Finds where the device really is (never a mocked fix). */
interface MyLocationFinder {
    /** Calls [onResult] exactly once, on the main thread. */
    fun find(onResult: (MyLocationResult) -> Unit)
}

sealed interface MyLocationResult {
    data class Found(val latLng: LatLng) : MyLocationResult
    data object NoPermission : MyLocationResult
    data object LocationOff : MyLocationResult
    data object NotFound : MyLocationResult
}
