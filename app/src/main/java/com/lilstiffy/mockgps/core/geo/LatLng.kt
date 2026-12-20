package com.lilstiffy.mockgps.core.geo

/**
 * A point on Earth in degrees: [latitude] from -90 to 90, [longitude] from -180 to 180.
 *
 * Saved as JSON (history and favourites) with these field names, so don't rename them;
 * `proguard-rules.pro` keeps them in release builds.
 */
data class LatLng(val latitude: Double, val longitude: Double)
