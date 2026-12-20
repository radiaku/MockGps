package com.lilstiffy.mockgps.places.domain

import com.google.android.gms.maps.model.LatLng

/** Turns search text into a point, and a point into a readable address. */
interface PlaceGeocoder {
    /** First match for [term], limited to [area] when it is not null. */
    fun find(term: String, area: GeoBounds?, result: (GeocodeResult) -> Unit)

    /** First address at [latLng] as one line, or null. */
    fun addressLine(latLng: LatLng, result: (String?) -> Unit)
}
