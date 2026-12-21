package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** Finds businesses and landmarks by name. */
interface PlaceDirectory {
    /** Matches for [term], best first, ranked around [near]. */
    fun find(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit)
}
