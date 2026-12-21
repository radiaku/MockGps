package com.lilstiffy.mockgps.places.domain

import com.lilstiffy.mockgps.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceSearchTest {
    private val near = LatLng(-6.40, 106.79)
    private val nearbyPoint = LatLng(-6.41, 106.80)
    private val farPoint = LatLng(3.59, 98.67)
    private val nearby = GeocodeResult.Found(nearbyPoint)
    private val far = GeocodeResult.Found(farPoint)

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

    private class FakeDirectory(private val outcome: PlaceSearchResult) : PlaceDirectory {
        var calls = 0

        override fun find(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit) {
            calls++
            result(outcome)
        }
    }

    private fun run(
        geocoder: FakeGeocoder,
        directory: PlaceDirectory = FakeDirectory(PlaceSearchResult.NotFound),
    ): PlaceSearchResult? {
        var out: PlaceSearchResult? = null
        PlaceSearch(directory, geocoder).search("Jalan Juanda", near) { out = it }
        return out
    }

    private fun foundAt(latLng: LatLng) =
        PlaceSearchResult.Found(listOf(PlaceMatch(null, null, latLng)))

    @Test
    fun nearbyFoundSkipsGlobalSearch() {
        val geocoder = FakeGeocoder(nearby, far)

        assertEquals(foundAt(nearbyPoint), run(geocoder))
        assertEquals(1, geocoder.areas.size)
        assertNotNull(geocoder.areas[0])
    }

    @Test
    fun nearbyNotFoundFallsBackToGlobal() {
        val geocoder = FakeGeocoder(GeocodeResult.NotFound, far)

        assertEquals(foundAt(farPoint), run(geocoder))
        assertEquals(2, geocoder.areas.size)
        assertNull(geocoder.areas[1])
    }

    @Test
    fun globalNotFoundIsPassedThrough() {
        val geocoder = FakeGeocoder(GeocodeResult.NotFound, GeocodeResult.NotFound)

        assertEquals(PlaceSearchResult.NotFound, run(geocoder))
    }

    @Test
    fun globalFailedIsPassedThrough() {
        val geocoder = FakeGeocoder(GeocodeResult.NotFound, GeocodeResult.Failed("boom"))

        assertEquals(PlaceSearchResult.Failed("boom"), run(geocoder))
    }

    @Test
    fun nearbyFailedFallsBackToGlobal() {
        val geocoder = FakeGeocoder(GeocodeResult.Failed("boom"), far)

        assertEquals(foundAt(farPoint), run(geocoder))
        assertEquals(2, geocoder.areas.size)
    }

    @Test
    fun directoryFoundIsReturnedWithoutTheGeocoder() {
        val listed = PlaceSearchResult.Found(
            listOf(
                PlaceMatch("Cafe One", "Jl. A", LatLng(1.0, 2.0)),
                PlaceMatch("Cafe Two", null, LatLng(3.0, 4.0)),
            )
        )
        val geocoder = FakeGeocoder(nearby, far)

        assertEquals(listed, run(geocoder, FakeDirectory(listed)))
        assertTrue(geocoder.areas.isEmpty())
    }

    @Test
    fun directoryNotFoundRunsTheGeocoder() {
        val geocoder = FakeGeocoder(nearby, far)
        val directory = FakeDirectory(PlaceSearchResult.NotFound)

        assertEquals(foundAt(nearbyPoint), run(geocoder, directory))
        assertEquals(1, directory.calls)
    }

    @Test
    fun directoryFailedRunsTheGeocoder() {
        val geocoder = FakeGeocoder(nearby, far)

        assertEquals(foundAt(nearbyPoint), run(geocoder, FakeDirectory(PlaceSearchResult.Failed("x"))))
    }

    @Test
    fun aGeocoderHitHasNoName() {
        val match = (run(FakeGeocoder(nearby, far)) as PlaceSearchResult.Found).matches.single()

        assertNull(match.name)
        assertNull(match.label)
    }

    @Test
    fun labelJoinsWhatIsPresent() {
        val point = LatLng(0.0, 0.0)

        assertEquals("A, B", PlaceMatch("A", "B", point).label)
        assertEquals("A", PlaceMatch("A", null, point).label)
        assertEquals("B", PlaceMatch(null, "B", point).label)
    }
}
