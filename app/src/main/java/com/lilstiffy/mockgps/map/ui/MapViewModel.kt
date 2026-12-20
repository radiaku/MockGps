package com.lilstiffy.mockgps.map.ui

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.android.gms.maps.model.LatLng
import com.lilstiffy.mockgps.MockGpsApp
import com.lilstiffy.mockgps.core.haptics.Haptics
import com.lilstiffy.mockgps.mocking.domain.LocationMocker
import com.lilstiffy.mockgps.mocking.domain.MockLocationSetup
import com.lilstiffy.mockgps.mocking.domain.MockSetupStep
import com.lilstiffy.mockgps.mocking.domain.missingStep
import com.lilstiffy.mockgps.places.domain.FavoritesRepository
import com.lilstiffy.mockgps.places.domain.LocationEntry
import com.lilstiffy.mockgps.places.domain.LocationHistory
import com.lilstiffy.mockgps.places.domain.PlaceGeocoder

class MapViewModel(
    private val favorites: FavoritesRepository,
    history: LocationHistory,
    private val geocoder: PlaceGeocoder,
    private val mocker: LocationMocker,
    private val haptics: Haptics,
    private val mockLocationSetup: MockLocationSetup,
) : ViewModel() {
    var markerPosition: MutableState<LatLng> = mutableStateOf(history.latest())
        private set
    var addressLine: MutableState<String?> = mutableStateOf(null)
        private set

    var markerPositionIsFavorite: MutableState<Boolean> = mutableStateOf(false)

    init {
        // Until the user picks a point, mock the marker the screen opens on.
        mocker.setTarget(markerPosition.value)
    }

    fun updateMarkerPosition(latLng: LatLng) {
        markerPosition.value = latLng
        mocker.setTarget(latLng)

        geocoder.addressLine(latLng) { foundAddressLine ->
            addressLine.value = foundAddressLine
        }

        checkIfFavorite()
    }

    /** Moves the marker to the first match for [term]; calls [onFound] only when there is one. */
    fun search(term: String, onFound: () -> Unit) {
        geocoder.search(term) { foundLatLng ->
            foundLatLng?.let {
                updateMarkerPosition(it)
                onFound()
            }
        }
    }

    /** The setting the user still has to turn on before Start can work, or null when ready. */
    fun missingMockSetupStep(): MockSetupStep? = mockLocationSetup.missingStep()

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
                    mocker = container.mocker,
                    haptics = container.haptics,
                    mockLocationSetup = container.mockLocationSetup,
                )
            }
        }
    }
}
