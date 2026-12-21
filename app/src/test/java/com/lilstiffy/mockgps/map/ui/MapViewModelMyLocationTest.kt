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
import com.lilstiffy.mockgps.places.domain.PlaceSearch
import com.lilstiffy.mockgps.places.domain.PlaceSearchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapViewModelMyLocationTest {
    private val start = LatLng(1.0, 2.0)
    private val real = LatLng(-6.4, 106.8)

    private class FakeFinder : MyLocationFinder {
        var calls = 0
        private var callback: ((MyLocationResult) -> Unit)? = null

        override fun find(onResult: (MyLocationResult) -> Unit) {
            calls++
            callback = onResult
        }

        fun complete(result: MyLocationResult) = callback!!.invoke(result)
    }

    private class FakeUpdates : MyLocationUpdates {
        var started = 0
        var stopped = 0
        private var listener: ((LatLng) -> Unit)? = null

        override fun start(onLocation: (LatLng) -> Unit) {
            started++
            listener = onLocation
        }

        override fun stop() {
            stopped++
        }

        fun report(latLng: LatLng) = listener!!.invoke(latLng)
    }

    private class FakeMocker(isMocking: Boolean = false) : LocationMocker {
        override var state = MockState(isMocking, null)
            private set
        val listeners = mutableListOf<(MockState) -> Unit>()
        val targets = mutableListOf<LatLng>()
        var isMocking: Boolean
            get() = state.isMocking
            set(value) {
                state = state.copy(isMocking = value)
            }

        override fun setTarget(latLng: LatLng) {
            targets.add(latLng)
        }

        override fun toggle() = Unit
        override fun addListener(listener: (MockState) -> Unit) {
            listeners.add(listener)
        }

        override fun removeListener(listener: (MockState) -> Unit) {
            listeners.remove(listener)
        }

        /** Changes the state the way the service does, e.g. a Stop from the notification. */
        fun fire(newState: MockState) {
            state = newState
            listeners.toList().forEach { it(newState) }
        }
    }

    private class FakeBackgroundRun(var ask: Boolean = true) : BackgroundRunSetup {
        var marked = 0
        override fun shouldAsk() = ask
        override fun markAsked() {
            marked++
        }
    }

    private class FakeGeocoder : PlaceGeocoder {
        override fun find(term: String, area: GeoBounds?, result: (GeocodeResult) -> Unit) =
            result(GeocodeResult.NotFound)

        override fun addressLine(latLng: LatLng, result: (String?) -> Unit) = result(null)
    }

    private class FakeFavorites : FavoritesRepository {
        override fun all() = emptyList<LocationEntry>()
        override fun contains(entry: LocationEntry) = false
        override fun toggle(entry: LocationEntry) = Unit
    }

    private class FakeHistory(private val point: LatLng) : LocationHistory {
        override fun latest() = point
        override fun add(latLng: LatLng) = Unit
    }

    private class FakeSetup : MockLocationSetup {
        override fun isDeveloperOptionsEnabled() = true
        override fun isSelectedMockLocationApp() = true
    }

    private val finder = FakeFinder()
    private val mocker = FakeMocker()
    private val updates = FakeUpdates()
    private val backgroundRun = FakeBackgroundRun()

    private fun viewModel(): MapViewModel {
        val geocoder = FakeGeocoder()
        return MapViewModel(
            favorites = FakeFavorites(),
            history = FakeHistory(start),
            geocoder = geocoder,
            placeSearch = PlaceSearch(
                object : PlaceDirectory {
                    override fun find(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit) =
                        result(PlaceSearchResult.NotFound)
                },
                geocoder
            ),
            mocker = mocker,
            haptics = object : Haptics {
                override fun vibrate() = Unit
            },
            mockLocationSetup = FakeSetup(),
            myLocation = finder,
            myLocationUpdates = updates,
            backgroundRunSetup = backgroundRun,
        )
    }

    @Test
    fun startupMovesMarkerAndCameraInstantly() {
        val vm = viewModel()
        vm.locateOnStartup()
        finder.complete(MyLocationResult.Found(real))

        assertEquals(real, vm.markerPosition.value)
        assertEquals(CameraRequest(real, animate = false), vm.cameraRequest.value)
    }

    @Test
    fun startupWhileMockingDoesNotLookUpLocation() {
        mocker.isMocking = true
        val vm = viewModel()
        vm.locateOnStartup()

        assertEquals(0, finder.calls)
        assertEquals(start, vm.markerPosition.value)
    }

    @Test
    fun startupResultIsDroppedWhenMockingStartedMeanwhile() {
        val vm = viewModel()
        vm.locateOnStartup()
        mocker.isMocking = true
        finder.complete(MyLocationResult.Found(real))

        assertEquals(start, vm.markerPosition.value)
        assertNull(vm.cameraRequest.value)
    }

    @Test
    fun startupResultIsDroppedWhenMarkerWasMovedMeanwhile() {
        val vm = viewModel()
        val picked = LatLng(10.0, 20.0)
        vm.locateOnStartup()
        vm.updateMarkerPosition(picked)
        finder.complete(MyLocationResult.Found(real))

        assertEquals(picked, vm.markerPosition.value)
        assertNull(vm.cameraRequest.value)
    }

    @Test
    fun startupRunsOnlyOnce() {
        val vm = viewModel()
        vm.locateOnStartup()
        finder.complete(MyLocationResult.NotFound)
        vm.locateOnStartup()

        assertEquals(1, finder.calls)
    }

    @Test
    fun startupCanRunAgainAfterNoPermission() {
        val vm = viewModel()
        vm.locateOnStartup()
        finder.complete(MyLocationResult.NoPermission)
        vm.locateOnStartup()

        assertEquals(2, finder.calls)
    }

    @Test
    fun startupStaysSilentWhenLocationIsOff() {
        val vm = viewModel()
        vm.locateOnStartup()
        finder.complete(MyLocationResult.LocationOff)

        assertNull(vm.message.value)
        assertEquals(start, vm.markerPosition.value)
    }

    @Test
    fun buttonWhileMockingDoesNothing() {
        mocker.isMocking = true
        val vm = viewModel()
        vm.goToMyLocation(onNeedPermission = {})

        assertEquals(0, finder.calls)
    }

    @Test
    fun buttonAsksForPermission() {
        val vm = viewModel()
        var asked = false
        vm.goToMyLocation(onNeedPermission = { asked = true })
        finder.complete(MyLocationResult.NoPermission)

        assertTrue(asked)
    }

    @Test
    fun buttonExplainsWhenLocationIsOff() {
        val vm = viewModel()
        vm.goToMyLocation(onNeedPermission = {})
        finder.complete(MyLocationResult.LocationOff)

        assertEquals("Location is off. Turn it on to find where you are.", vm.message.value)
    }

    @Test
    fun buttonExplainsWhenNothingWasFound() {
        val vm = viewModel()
        vm.goToMyLocation(onNeedPermission = {})
        finder.complete(MyLocationResult.NotFound)

        assertEquals("Couldn't find your location. Try again in a moment.", vm.message.value)
    }

    @Test
    fun buttonMovesMarkerAndAnimatesCamera() {
        val vm = viewModel()
        vm.goToMyLocation(onNeedPermission = {})
        finder.complete(MyLocationResult.Found(real))

        assertEquals(real, vm.markerPosition.value)
        assertEquals(CameraRequest(real, animate = true), vm.cameraRequest.value)
    }

    @Test
    fun startAndStopDelegateToTheUpdates() {
        val vm = viewModel()
        vm.startMyLocationUpdates()
        vm.stopMyLocationUpdates()

        assertEquals(1, updates.started)
        assertEquals(1, updates.stopped)
    }

    @Test
    fun anUpdateSetsTheDot() {
        val vm = viewModel()
        assertNull(vm.myLocationDot.value)
        vm.startMyLocationUpdates()
        updates.report(real)

        assertEquals(real, vm.myLocationDot.value)
        assertEquals(start, vm.markerPosition.value)
    }

    @Test
    fun theDotKeepsFollowingTheRealLocationWhileMocking() {
        mocker.isMocking = true
        val vm = viewModel()
        vm.startMyLocationUpdates()
        updates.report(real)

        assertEquals(real, vm.myLocationDot.value)
        assertEquals(start, vm.markerPosition.value)
    }

    @Test
    fun aFoundButtonResultSetsTheDot() {
        val vm = viewModel()
        vm.goToMyLocation(onNeedPermission = {})
        finder.complete(MyLocationResult.Found(real))

        assertEquals(real, vm.myLocationDot.value)
    }

    @Test
    fun aFoundStartupResultSetsTheDot() {
        val vm = viewModel()
        vm.locateOnStartup()
        finder.complete(MyLocationResult.Found(real))

        assertEquals(real, vm.myLocationDot.value)
    }

    @Test
    fun aResumedSessionMovesTheMarkerWithoutChangingTheTarget() {
        val vm = viewModel()
        val resumed = LatLng(10.0, 20.0)
        val targetsBefore = mocker.targets.size
        mocker.fire(MockState(isMocking = true, target = resumed))

        assertEquals(resumed, vm.markerPosition.value)
        assertEquals(targetsBefore, mocker.targets.size)
        assertEquals(CameraRequest(resumed, animate = false), vm.cameraRequest.value)
    }

    @Test
    fun mockStateFollowsStartAndStopFromElsewhere() {
        val vm = viewModel()
        assertFalse(vm.mockState.value.isMocking)

        mocker.fire(MockState(isMocking = true, target = start))
        assertTrue(vm.mockState.value.isMocking)
        assertTrue(vm.isMocking)

        mocker.fire(MockState(isMocking = false, target = start))
        assertFalse(vm.mockState.value.isMocking)
    }

    @Test
    fun aStopDoesNotMoveTheMarker() {
        val vm = viewModel()
        mocker.fire(MockState(isMocking = false, target = LatLng(10.0, 20.0)))

        assertEquals(start, vm.markerPosition.value)
    }

    @Test
    fun aResumedSessionDropsAPendingStartupFix() {
        val vm = viewModel()
        vm.locateOnStartup()
        val resumed = LatLng(10.0, 20.0)
        mocker.fire(MockState(isMocking = true, target = resumed))
        finder.complete(MyLocationResult.Found(real))

        assertEquals(resumed, vm.markerPosition.value)
    }

    @Test
    fun aSessionAlreadyRunningAtStartShowsItsPoint() {
        val running = LatLng(10.0, 20.0)
        mocker.fire(MockState(isMocking = true, target = running))
        val vm = viewModel()

        assertEquals(running, vm.markerPosition.value)
        assertTrue(vm.mockState.value.isMocking)
        assertEquals(CameraRequest(running, animate = false), vm.cameraRequest.value)
    }

    @Test
    fun theBackgroundQuestionDelegates() {
        val vm = viewModel()
        assertTrue(vm.shouldAskToRunInBackground())
        backgroundRun.ask = false
        assertFalse(vm.shouldAskToRunInBackground())

        vm.askedToRunInBackground()
        assertEquals(1, backgroundRun.marked)
    }
}
