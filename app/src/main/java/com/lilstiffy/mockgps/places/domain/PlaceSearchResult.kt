package com.lilstiffy.mockgps.places.domain

sealed interface PlaceSearchResult {
    /** [matches] is never empty, best first. */
    data class Found(val matches: List<PlaceMatch>) : PlaceSearchResult
    object NotFound : PlaceSearchResult
    data class Failed(val message: String?) : PlaceSearchResult
}
