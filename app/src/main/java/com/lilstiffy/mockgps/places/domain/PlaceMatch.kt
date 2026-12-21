package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** A place a search found. [name] is null for a plain address hit. */
data class PlaceMatch(val name: String?, val address: String?, val latLng: LatLng) {
    /** [name] and [address] on one line, whichever exist; null when neither does. */
    val label: String?
        get() = listOfNotNull(name, address).joinToString(", ").ifEmpty { null }
}
