package com.lilstiffy.mockgps.map.ui

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lilstiffy.mockgps.MockGpsApp
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.core.haptics.Haptics
import com.lilstiffy.mockgps.mocking.domain.BackgroundRunSetup
import com.lilstiffy.mockgps.mocking.domain.LocationMocker
import com.lilstiffy.mockgps.mocking.domain.MockLocationSetup
import com.lilstiffy.mockgps.mocking.domain.MockSetupStep
import com.lilstiffy.mockgps.mocking.domain.MockState
import com.lilstiffy.mockgps.mocking.domain.missingStep
import com.lilstiffy.mockgps.places.domain.FavoritesRepository
import com.lilstiffy.mockgps.places.domain.LocationEntry
import com.lilstiffy.mockgps.places.domain.LocationHistory
import com.lilstiffy.mockgps.places.domain.MyLocationFinder
import com.lilstiffy.mockgps.places.domain.MyLocationResult
import com.lilstiffy.mockgps.places.domain.MyLocationUpdates
import com.lilstiffy.mockgps.places.domain.PlaceGeocoder
import com.lilstiffy.mockgps.places.domain.PlaceMatch
import com.lilstiffy.mockgps.places.domain.PlaceSearch
import com.lilstiffy.mockgps.places.domain.PlaceSearchResult

/** A one-shot request for the map camera to move to [target]. */
data class CameraRequest(val target: LatLng, val animate: Boolean)

class MapViewModel(
    private val favorites: FavoritesRepository,
    history: LocationHistory,
    private val geocoder: PlaceGeocoder,
    private val placeSearch: PlaceSearch,
    private val mocker: LocationMocker,
    private val haptics: Haptics,
    private val mockLocationSetup: MockLocationSetup,
    private val myLocation: MyLocationFinder,
    private val myLocationUpdates: MyLocationUpdates,
    private val backgroundRunSetup: BackgroundRunSetup,
) : ViewModel() {
    var markerPosition: MutableState<LatLng> = mutableStateOf(history.latest())
        private set
    var addressLine: MutableState<String?> = mutableStateOf(null)
        private set

    /** A photo of the place under the marker, when it came from a search result that had one. */
    var placePhotoUrl: MutableState<String?> = mutableStateOf(null)
        private set

    var markerPositionIsFavorite: MutableState<Boolean> = mutableStateOf(false)

    /** Whether mocking is on and its point. Follows stops and resumes the screen didn't ask for. */
    var mockState: MutableState<MockState> = mutableStateOf(mocker.state)
        private set

    private val mockListener: (MockState) -> Unit = { state ->
        mockState.value = state
        val target = state.target
        // A session resumed by the service keeps its point; show it without changing the target.
        if (state.isMocking && target != null && target != markerPosition.value) {
            showMarker(target)
            cameraRequest.value = CameraRequest(target, animate = false)
        }
    }

    /** True while the phone is being fed the marker as its location. */
    val isMocking: Boolean get() = mocker.state.isMocking

    /** Counts marker moves, so a slow location fix can tell the marker was moved meanwhile. */
    private var markerMoves = 0
    private var startupLocateDone = false
    private var startPointShown = false

    /**
     * Looks up the address of the point the screen opens on. Once per view model: the screen
     * calls it on every (re)creation, such as a theme change or rotation, and a second call
     * would swap a picked place's name and photo for a looked-up street.
     */
    fun showStartPoint() {
        if (startPointShown) return
        startPointShown = true
        updateMarkerPosition(markerPosition.value)
    }

    /**
     * Moves the marker to [latLng]; a [knownAddress] is shown as is instead of looking one up.
     * [photoUrl] is the place's photo; any move without one clears the previous photo.
     */
    fun updateMarkerPosition(latLng: LatLng, knownAddress: String? = null, photoUrl: String? = null) {
        showMarker(latLng, knownAddress, photoUrl)
        mocker.setTarget(latLng)
    }

    /** Shows [latLng] as the marker, without telling the mocker. */
    private fun showMarker(latLng: LatLng, knownAddress: String? = null, photoUrl: String? = null) {
        markerMoves++
        markerPosition.value = latLng
        placePhotoUrl.value = photoUrl

        if (knownAddress != null) {
            addressLine.value = knownAddress
        } else {
            geocoder.addressLine(latLng) { foundAddressLine ->
                addressLine.value = foundAddressLine
            }
        }

        checkIfFavorite()
    }

    /** Where the phone really is, for the you-are-here dot; null until known. Real even while mocking. */
    var myLocationDot: MutableState<LatLng?> = mutableStateOf(null)
        private set

    /** Starts following the real location; does nothing without location permission. */
    fun startMyLocationUpdates() {
        myLocationUpdates.start { myLocationDot.value = it }
    }

    fun stopMyLocationUpdates() {
        myLocationUpdates.stop()
    }

    override fun onCleared() {
        mocker.removeListener(mockListener)
        myLocationUpdates.stop()
    }

    /** Message for the user after a search or a my-location request that failed; null when none. */
    var message: MutableState<String?> = mutableStateOf(null)
        private set

    fun messageShown() {
        message.value = null
    }

    /** The camera move the screen still has to carry out; null when none. */
    var cameraRequest: MutableState<CameraRequest?> = mutableStateOf(null)
        private set

    fun cameraRequestHandled() {
        cameraRequest.value = null
    }

    // After every property the listener touches (cameraRequest included): Kotlin initialises
    // properties in declaration order, and the listener runs here at once.
    init {
        // Until the user picks a point, mock the marker the screen opens on.
        mocker.setTarget(markerPosition.value)
        mocker.addListener(mockListener)
        mockListener(mocker.state)
    }

    /**
     * Opens the map at the real location, at most once. Does nothing while mocking, and never
     * overrides a point the user picked while the fix was pending. Stays silent when it fails.
     */
    fun locateOnStartup() {
        if (startupLocateDone || mocker.state.isMocking) return
        val movesAtRequest = markerMoves
        myLocation.find { result ->
            if (result == MyLocationResult.NoPermission) return@find
            startupLocateDone = true
            if (result is MyLocationResult.Found) myLocationDot.value = result.latLng
            if (result is MyLocationResult.Found && markerMoves == movesAtRequest && !mocker.state.isMocking) {
                updateMarkerPosition(result.latLng)
                cameraRequest.value = CameraRequest(result.latLng, animate = false)
            }
        }
    }

    /** Moves the marker and camera to the real location; does nothing while mocking. */
    fun goToMyLocation(onNeedPermission: () -> Unit) {
        if (mocker.state.isMocking) return
        myLocation.find { result ->
            when (result) {
                is MyLocationResult.Found -> if (!mocker.state.isMocking) {
                    myLocationDot.value = result.latLng
                    updateMarkerPosition(result.latLng)
                    cameraRequest.value = CameraRequest(result.latLng, animate = true)
                }
                MyLocationResult.NoPermission -> onNeedPermission()
                MyLocationResult.LocationOff ->
                    message.value = "Location is off. Turn it on to find where you are."
                MyLocationResult.NotFound ->
                    message.value = "Couldn't find your location. Try again in a moment."
            }
        }
    }

    /** The user refused the location permission that the my-location button asked for. */
    fun myLocationPermissionDenied() {
        message.value = "Allow location access to find where you are."
    }

    /** The places a search found when there were several to choose from; empty when none. */
    var searchResults: MutableState<List<PlaceMatch>> = mutableStateOf(emptyList())
        private set

    /** The text that produced [searchResults], for the list's title. */
    var searchTerm: MutableState<String> = mutableStateOf("")
        private set

    /**
     * Searches for [term]. One match moves the marker to it and calls [onFound]; several are put in
     * [searchResults] for the user to pick from (the marker stays). Otherwise sets [message].
     */
    fun search(term: String, onFound: () -> Unit) {
        val trimmed = term.trim()
        if (trimmed.isEmpty()) return

        placeSearch.search(trimmed, markerPosition.value) { found ->
            when (found) {
                is PlaceSearchResult.Found -> {
                    val match = found.matches.singleOrNull()
                    if (match != null) {
                        updateMarkerPosition(match.latLng, match.label, match.photoUrl)
                        onFound()
                    } else {
                        searchTerm.value = trimmed
                        searchResults.value = found.matches
                    }
                }
                PlaceSearchResult.NotFound -> message.value = "No place found for \"$trimmed\""
                is PlaceSearchResult.Failed ->
                    message.value = "Search failed. Check your connection and try again."
            }
        }
    }

    /** Moves the marker and camera to the [match] the user chose from [searchResults]. */
    fun pickSearchResult(match: PlaceMatch) {
        searchResults.value = emptyList()
        // Mocking may have started (tile, notification) while the list was open.
        if (mocker.state.isMocking) return
        updateMarkerPosition(match.latLng, match.label, match.photoUrl)
        cameraRequest.value = CameraRequest(match.latLng, animate = true)
    }

    fun searchResultsDismissed() {
        searchResults.value = emptyList()
    }

    /** The setting the user still has to turn on before Start can work, or null when ready. */
    fun missingMockSetupStep(): MockSetupStep? = mockLocationSetup.missingStep()

    /** True when Start should offer to exempt the app from battery optimisation (asked once ever). */
    fun shouldAskToRunInBackground(): Boolean = backgroundRunSetup.shouldAsk()

    fun askedToRunInBackground() = backgroundRunSetup.markAsked()

    fun favoriteEntries(): List<LocationEntry> = favorites.all()

    fun toggleFavoriteForLocation() {
        favorites.toggle(currentLocationEntry())
        checkIfFavorite()
        haptics.vibrate()
    }

    private fun checkIfFavorite() {
        val currentLocationEntry = currentLocationEntry()
        markerPositionIsFavorite.value = favorites.contains(currentLocationEntry)
    }

    private fun currentLocationEntry(): LocationEntry {
        return LocationEntry(
            latLng = markerPosition.value,
            addressLine = addressLine.value
        )
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as MockGpsApp).container
                MapViewModel(
                    favorites = container.favorites,
                    history = container.history,
                    geocoder = container.geocoder,
                    placeSearch = container.placeSearch,
                    mocker = container.mocker,
                    haptics = container.haptics,
                    mockLocationSetup = container.mockLocationSetup,
                    myLocation = container.myLocation,
                    myLocationUpdates = container.myLocationUpdates,
                    backgroundRunSetup = container.backgroundRunSetup,
                )
            }
        }
    }
}
