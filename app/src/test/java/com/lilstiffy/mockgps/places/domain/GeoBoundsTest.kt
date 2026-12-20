package com.lilstiffy.mockgps.places.domain

import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Test

class GeoBoundsTest {
    @Test
    fun aroundDepokGivesAboutQuarterDegreeBox() {
        val box = GeoBounds.around(LatLng(-6.40, 106.79), 25.0)

        assertEquals(-6.40 - 0.225, box.southWest.latitude, 0.002)
        assertEquals(-6.40 + 0.225, box.northEast.latitude, 0.002)
        assertEquals(106.79 - 0.226, box.southWest.longitude, 0.002)
        assertEquals(106.79 + 0.226, box.northEast.longitude, 0.002)
    }

    @Test
    fun clampsNearPole() {
        val box = GeoBounds.around(LatLng(89.9, 170.0), 25.0)

        assertEquals(90.0, box.northEast.latitude, 0.0)
        assertEquals(180.0, box.northEast.longitude, 0.001)
    }
}
