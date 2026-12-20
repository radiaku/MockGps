package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

sealed interface GeocodeResult {
    data class Found(val latLng: LatLng) : GeocodeResult
    object NotFound : GeocodeResult
    data class Failed(val message: String?) : GeocodeResult
}
