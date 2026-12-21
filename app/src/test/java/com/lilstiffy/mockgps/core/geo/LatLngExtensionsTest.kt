package com.lilstiffy.mockgps.core.geo

import org.junit.Assert.assertEquals
import org.junit.Test

class LatLngExtensionsTest {
    @Test
    fun oneDegreeOfLongitudeAtTheEquator() {
        assertEquals(111_195.0, LatLng(0.0, 0.0).distanceMetersTo(LatLng(0.0, 1.0)), 1.0)
    }

    @Test
    fun theSamePointIsZero() {
        val point = LatLng(-6.4, 106.8)
        assertEquals(0.0, point.distanceMetersTo(point), 0.0)
    }

    @Test
    fun prettyPrintKeepsSixDecimals() {
        assertEquals("Lat: -6.175308\nLng: 106.827111", LatLng(-6.175308299999999, 106.8271106).prettyPrint())
    }
}
