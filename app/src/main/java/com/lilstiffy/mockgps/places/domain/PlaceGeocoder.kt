package com.lilstiffy.mockgps.places.domain

import com.google.android.gms.maps.model.LatLng

/** Turns search text into a point, and a point into a readable address. */
interface PlaceGeocoder {
    /** Calls [result] with the first match for [term], or null when nothing matches. */
    fun search(term: String, result: (LatLng?) -> Unit)

    /** Calls [result] with the first address at [latLng] as one line, or null when none is found. */
    fun addressLine(latLng: LatLng, result: (String?) -> Unit)
}
