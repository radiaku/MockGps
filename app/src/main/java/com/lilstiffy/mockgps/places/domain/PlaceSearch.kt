package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/**
 * Asks the [directory] for businesses and landmarks first; when it finds none or fails, searches
 * addresses with the [geocoder], near a point first, then anywhere.
 */
class PlaceSearch(
    private val directory: PlaceDirectory,
    private val geocoder: PlaceGeocoder,
    private val nearbyRadiusKm: Double = 25.0,
) {
    fun search(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit) {
        directory.find(term, near) { listed ->
            if (listed is PlaceSearchResult.Found) result(listed) else geocode(term, near, result)
        }
    }

    private fun geocode(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit) {
        geocoder.find(term, GeoBounds.around(near, nearbyRadiusKm)) { nearby ->
            if (nearby is GeocodeResult.Found) {
                result(nearby.toSearchResult())
            } else {
                geocoder.find(term, null) { result(it.toSearchResult()) }
            }
        }
    }

    private fun GeocodeResult.toSearchResult(): PlaceSearchResult = when (this) {
        is GeocodeResult.Found -> PlaceSearchResult.Found(listOf(PlaceMatch(null, null, latLng)))
        GeocodeResult.NotFound -> PlaceSearchResult.NotFound
        is GeocodeResult.Failed -> PlaceSearchResult.Failed(message)
    }
}
