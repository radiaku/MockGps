package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng
import kotlin.math.cos
import kotlin.math.max

/** A lat/lng rectangle. It does not wrap over the antimeridian. */
data class GeoBounds(val southWest: LatLng, val northEast: LatLng) {
    companion object {
        private const val KM_PER_DEGREE_LAT = 111.0
        private const val MIN_COS = 0.01

        /**
         * A box [radiusKm] around [center] in every direction. Latitude and longitude are clamped
         * to their valid ranges, and the box is not wrapped over the antimeridian.
         */
        fun around(center: LatLng, radiusKm: Double): GeoBounds {
            val latDelta = radiusKm / KM_PER_DEGREE_LAT
            val cosLat = max(cos(Math.toRadians(center.latitude)), MIN_COS)
            val lngDelta = radiusKm / (KM_PER_DEGREE_LAT * cosLat)
            return GeoBounds(
                southWest = LatLng(
                    (center.latitude - latDelta).coerceIn(-90.0, 90.0),
                    (center.longitude - lngDelta).coerceIn(-180.0, 180.0)
                ),
                northEast = LatLng(
                    (center.latitude + latDelta).coerceIn(-90.0, 90.0),
                    (center.longitude + lngDelta).coerceIn(-180.0, 180.0)
                )
            )
        }
    }
}
