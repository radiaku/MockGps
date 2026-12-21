package com.lilstiffy.mockgps.map.ui

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.core.haptics.Haptics
import com.lilstiffy.mockgps.mocking.domain.BackgroundRunSetup
import com.lilstiffy.mockgps.mocking.domain.LocationMocker
import com.lilstiffy.mockgps.mocking.domain.MockLocationSetup
import com.lilstiffy.mockgps.mocking.domain.MockState
import com.lilstiffy.mockgps.places.domain.FavoritesRepository
import com.lilstiffy.mockgps.places.domain.GeoBounds
import com.lilstiffy.mockgps.places.domain.GeocodeResult
import com.lilstiffy.mockgps.places.domain.LocationEntry
import com.lilstiffy.mockgps.places.domain.LocationHistory
import com.lilstiffy.mockgps.places.domain.MyLocationFinder
import com.lilstiffy.mockgps.places.domain.MyLocationResult
import com.lilstiffy.mockgps.places.domain.MyLocationUpdates
import com.lilstiffy.mockgps.places.domain.PlaceDirectory
import com.lilstiffy.mockgps.places.domain.PlaceGeocoder
import com.lilstiffy.mockgps.places.domain.PlaceMatch
import com.lilstiffy.mockgps.places.domain.PlaceSearch
import com.lilstiffy.mockgps.places.domain.PlaceSearchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class MapViewModelSearchTest {
    private val start = LatLng(1.0, 2.0)
    private val one = PlaceMatch("Cafe One", "Jl. A 1", LatLng(-6.4, 106.8))
    private val two = PlaceMatch("Cafe Two", null, LatLng(-6.5, 106.9))

    private class FakeDirectory(var outcome: PlaceSearchResult) : PlaceDirectory {
        override fun find(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit) =
            result(outcome)
    }

    private class FakeGeocoder : PlaceGeocoder {
        var addressLineCalls = 0

        override fun find(term: String, area: GeoBounds?, result: (GeocodeResult) -> Unit) =
            result(GeocodeResult.NotFound)

        override fun addressLine(latLng: LatLng, result: (String?) -> Unit) {
            addressLineCalls++
            result("reverse address")
        }
    }

    private class FakeMocker : LocationMocker {
        override var state = MockState(false, null)
        val targets = mutableListOf<LatLng>()

        override fun setTarget(latLng: LatLng) {
            targets.add(latLng)
        }

        override fun toggle() = Unit
        override fun addListener(listener: (MockState) -> Unit) = Unit
        override fun removeListener(listener: (MockState) -> Unit) = Unit
    }

    private val geocoder = FakeGeocoder()
    private val mocker = FakeMocker()

    private fun viewModel(outcome: PlaceSearchResult): MapViewModel = MapViewModel(
        favorites = object : FavoritesRepository {
            override fun all() = emptyList<LocationEntry>()
            override fun contains(entry: LocationEntry) = false
            override fun toggle(entry: LocationEntry) = Unit
        },
        history = object : LocationHistory {
            override fun latest() = start
            override fun add(latLng: LatLng) = Unit
        },
        geocoder = geocoder,
        placeSearch = PlaceSearch(FakeDirectory(outcome), geocoder),
        mocker = mocker,
        haptics = object : Haptics {
            override fun vibrate() = Unit
        },
        mockLocationSetup = object : MockLocationSetup {
            override fun isDeveloperOptionsEnabled() = true
            override fun isSelectedMockLocationApp() = true
        },
        myLocation = object : MyLocationFinder {
            override fun find(onResult: (MyLocationResult) -> Unit) = Unit
        },
        myLocationUpdates = object : MyLocationUpdates {
            override fun start(onLocation: (LatLng) -> Unit) = Unit
            override fun stop() = Unit
        },
        backgroundRunSetup = object : BackgroundRunSetup {
            override fun shouldAsk() = false
            override fun markAsked() = Unit
        },
    )

    @Test
    fun severalMatchesAreListedAndTheMarkerStays() {
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, two)))
        var found = false
        vm.search(" cafe ") { found = true }

        assertEquals(listOf(one, two), vm.searchResults.value)
        assertEquals("cafe", vm.searchTerm.value)
        assertEquals(start, vm.markerPosition.value)
        assertTrue(!found)
    }

    @Test
    fun oneMatchMovesTheMarkerAndShowsItsLabel() {
        val vm = viewModel(PlaceSearchResult.Found(listOf(one)))
        var found = false
        vm.search("cafe") { found = true }

        assertTrue(found)
        assertEquals(one.latLng, vm.markerPosition.value)
        assertEquals("Cafe One, Jl. A 1", vm.addressLine.value)
        assertTrue(vm.searchResults.value.isEmpty())
    }

    @Test
    fun pickingAMatchMovesTheMarkerAndTheCamera() {
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, two)))
        vm.search("cafe") {}
        vm.pickSearchResult(two)

        assertEquals(two.latLng, vm.markerPosition.value)
        assertEquals(two.latLng, mocker.targets.last())
        assertEquals(CameraRequest(two.latLng, animate = true), vm.cameraRequest.value)
        assertTrue(vm.searchResults.value.isEmpty())
        assertEquals("Cafe Two", vm.addressLine.value)
    }

    @Test
    fun pickingDoesNotLookTheAddressUp() {
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, two)))
        val callsBefore = geocoder.addressLineCalls
        vm.pickSearchResult(one)

        assertEquals(callsBefore, geocoder.addressLineCalls)
        assertEquals("Cafe One, Jl. A 1", vm.addressLine.value)
    }

    @Test
    fun aPickWhileMockingLeavesTheMarker() {
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, two)))
        vm.search("cafe") {}
        val markerBefore = vm.markerPosition.value
        val targetsBefore = mocker.targets.size
        mocker.state = MockState(true, markerBefore)
        vm.pickSearchResult(two)

        assertEquals(markerBefore, vm.markerPosition.value)
        assertEquals(targetsBefore, mocker.targets.size)
        assertTrue(vm.searchResults.value.isEmpty())
    }

    @Test
    fun aPickedPlaceShowsItsPhotoUntilTheMarkerMovesElsewhere() {
        val withPhoto = two.copy(photoUrl = "https://example.com/p=w800-h450")
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, withPhoto)))
        vm.search("cafe") {}
        vm.pickSearchResult(withPhoto)

        assertEquals(withPhoto.photoUrl, vm.placePhotoUrl.value)

        vm.updateMarkerPosition(LatLng(3.0, 4.0))
        assertNull(vm.placePhotoUrl.value)
    }

    @Test
    fun aRecreatedScreenKeepsThePickedPlace() {
        val withPhoto = two.copy(photoUrl = "https://example.com/p=w800-h450")
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, withPhoto)))
        vm.showStartPoint()
        vm.search("cafe") {}
        vm.pickSearchResult(withPhoto)
        val callsBefore = geocoder.addressLineCalls

        vm.showStartPoint() // the screen was recreated (theme change, rotation)

        assertEquals(withPhoto.photoUrl, vm.placePhotoUrl.value)
        assertEquals("Cafe Two", vm.addressLine.value)
        assertEquals(callsBefore, geocoder.addressLineCalls)
    }

    @Test
    fun aSingleMatchShowsItsPhotoAndOneWithoutClearsIt() {
        val withPhoto = one.copy(photoUrl = "https://example.com/q=w800-h450")
        val vm = viewModel(PlaceSearchResult.Found(listOf(withPhoto)))
        vm.search("cafe") {}
        assertEquals(withPhoto.photoUrl, vm.placePhotoUrl.value)

        vm.pickSearchResult(two)
        assertNull(vm.placePhotoUrl.value)
    }

    @Test
    fun dismissingClearsTheResults() {
        val vm = viewModel(PlaceSearchResult.Found(listOf(one, two)))
        vm.search("cafe") {}
        vm.searchResultsDismissed()

        assertTrue(vm.searchResults.value.isEmpty())
    }

    @Test
    fun notFoundAndFailedSetAMessage() {
        val vm = viewModel(PlaceSearchResult.NotFound)
        vm.search("zzz") {}
        // The directory finds nothing, so the geocoder (which also finds nothing) answers.
        assertEquals("No place found for \"zzz\"", vm.message.value)
        assertNull(vm.cameraRequest.value)
    }
}
