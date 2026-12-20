package com.lilstiffy.mockgps.places.domain

import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceSearchTest {
    private val near = LatLng(-6.40, 106.79)
    private val nearby = GeocodeResult.Found(LatLng(-6.41, 106.80))
    private val far = GeocodeResult.Found(LatLng(3.59, 98.67))

    private class FakeGeocoder(
        private val nearbyResult: GeocodeResult,
        private val globalResult: GeocodeResult,
    ) : PlaceGeocoder {
        val areas = mutableListOf<GeoBounds?>()

        override fun find(term: String, area: GeoBounds?, result: (GeocodeResult) -> Unit) {
            areas.add(area)
            result(if (area != null) nearbyResult else globalResult)
        }

        override fun addressLine(latLng: LatLng, result: (String?) -> Unit) = result(null)
    }

    private fun run(geocoder: FakeGeocoder): GeocodeResult? {
        var out: GeocodeResult? = null
        PlaceSearch(geocoder).search("Jalan Juanda", near) { out = it }
        return out
    }

    @Test
    fun nearbyFoundSkipsGlobalSearch() {
        val geocoder = FakeGeocoder(nearby, far)

        assertEquals(nearby, run(geocoder))
        assertEquals(1, geocoder.areas.size)
        assertNotNull(geocoder.areas[0])
    }

    @Test
    fun nearbyNotFoundFallsBackToGlobal() {
        val geocoder = FakeGeocoder(GeocodeResult.NotFound, far)

        assertEquals(far, run(geocoder))
        assertEquals(2, geocoder.areas.size)
        assertNull(geocoder.areas[1])
    }

    @Test
    fun globalNotFoundIsPassedThrough() {
        val geocoder = FakeGeocoder(GeocodeResult.NotFound, GeocodeResult.NotFound)

        assertEquals(GeocodeResult.NotFound, run(geocoder))
    }

    @Test
    fun nearbyFailedFallsBackToGlobal() {
        val geocoder = FakeGeocoder(GeocodeResult.Failed("boom"), far)

        assertEquals(far, run(geocoder))
        assertEquals(2, geocoder.areas.size)
    }
}
