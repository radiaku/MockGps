package com.lilstiffy.mockgps.places.ui

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.core.geo.distanceMetersTo
import com.lilstiffy.mockgps.places.domain.PlaceMatch
import java.util.Locale
import kotlin.math.roundToInt

/** The star in [placeFacts], so the row can colour it. */
internal const val RATING_STAR = "★"

/**
 * One line of facts for a search result: "4.7 ★ (1487) · 2.4 km · Spa", with only the parts
 * the place has. The distance is from [from]. Null when there is nothing to say.
 */
internal fun placeFacts(match: PlaceMatch, from: LatLng?): String? {
    val rating = match.rating?.let { stars ->
        val count = match.reviewCount?.let { " ($it)" }.orEmpty()
        String.format(Locale.US, "%.1f $RATING_STAR", stars) + count
    }
    val distance = from?.let { distanceText(it.distanceMetersTo(match.latLng)) }
    return listOfNotNull(rating, distance, match.category)
        .joinToString(" · ")
        .ifEmpty { null }
}

/** "350 m" under a kilometre, "2.4 km" under ten, then whole kilometres. */
internal fun distanceText(meters: Double): String {
    // Choose the unit after rounding, so 999.9 m reads "1.0 km", not "1000 m".
    val tens = (meters / 10).roundToInt() * 10
    return when {
        tens < 1_000 -> "$tens m"
        meters < 9_950 -> String.format(Locale.US, "%.1f km", meters / 1_000)
        else -> "${(meters / 1_000).roundToInt()} km"
    }
}
