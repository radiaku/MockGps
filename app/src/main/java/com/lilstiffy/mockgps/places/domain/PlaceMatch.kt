package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** A place a search found. [name] is null for a plain address hit, and so are the details. */
data class PlaceMatch(
    val name: String?,
    val address: String?,
    val latLng: LatLng,
    /** Star rating from 1 to 5, when the place has reviews. */
    val rating: Double? = null,
    val reviewCount: Int? = null,
    /** What kind of place it is, such as "Spa" or "Medical office". */
    val category: String? = null,
    /** A photo of the place, sized for a list row. */
    val photoUrl: String? = null,
) {
    /** [name] and [address] on one line, whichever exist; null when neither does. */
    val label: String?
        get() = listOfNotNull(name, address).joinToString(", ").ifEmpty { null }
}
