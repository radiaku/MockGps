package com.lilstiffy.mockgps.places.domain

import com.google.android.gms.maps.model.LatLng

/** Searches near a point first, then anywhere. */
class PlaceSearch(
    private val geocoder: PlaceGeocoder,
    private val nearbyRadiusKm: Double = 25.0,
) {
    fun search(term: String, near: LatLng, result: (GeocodeResult) -> Unit) {
        geocoder.find(term, GeoBounds.around(near, nearbyRadiusKm)) { nearby ->
            if (nearby is GeocodeResult.Found) result(nearby) else geocoder.find(term, null, result)
        }
    }
}
