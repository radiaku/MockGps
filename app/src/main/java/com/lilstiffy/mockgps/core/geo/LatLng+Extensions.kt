package com.lilstiffy.mockgps.core.geo

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** "Lat: -6.175308" and "Lng: 106.827111" on two lines: six decimals is about 11 cm. */
fun LatLng.prettyPrint(): String =
    String.format(Locale.US, "Lat: %.6f\nLng: %.6f", latitude, longitude)

/** Distance to [other] in metres along the Earth's surface (haversine, mean Earth radius). */
fun LatLng.distanceMetersTo(other: LatLng): Double {
    val lat1 = Math.toRadians(latitude)
    val lat2 = Math.toRadians(other.latitude)
    val dLat = lat2 - lat1
    val dLng = Math.toRadians(other.longitude - longitude)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

private const val EARTH_RADIUS_M = 6_371_008.8
