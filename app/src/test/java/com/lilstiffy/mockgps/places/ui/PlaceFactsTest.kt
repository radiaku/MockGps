package com.lilstiffy.mockgps.places.ui

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceFactsTest {
    private val here = LatLng(0.0, 0.0)

    @Test
    fun ratingDistanceAndCategoryOnOneLine() {
        // 0.0216 degrees of longitude at the equator is about 2.4 km.
        val match = PlaceMatch("Spa One", null, LatLng(0.0, 0.0216), 4.66, 1487, "Spa")

        assertEquals("4.7 ★ (1487) · 2.4 km · Spa", placeFacts(match, here))
    }

    @Test
    fun onlyThePartsThePlaceHas() {
        val match = PlaceMatch("Shop", null, LatLng(0.0, 0.0), category = "Store")

        assertEquals("Store", placeFacts(match, null))
        assertEquals("4.0 ★", placeFacts(match.copy(category = null, rating = 4.0), null))
    }

    @Test
    fun nothingToSayIsNull() {
        assertNull(placeFacts(PlaceMatch(null, "Jl. A", LatLng(0.0, 0.0)), null))
    }

    @Test
    fun distancesAreRoundedForReading() {
        assertEquals("350 m", distanceText(347.0))
        assertEquals("1.0 km", distanceText(999.9))
        assertEquals("9.9 km", distanceText(9_940.0))
        assertEquals("12 km", distanceText(12_400.0))
    }
}
