package com.lilstiffy.mockgps

import android.content.Context
import com.lilstiffy.mockgps.core.haptics.Haptics
import com.lilstiffy.mockgps.core.haptics.VibratorHaptics
import com.lilstiffy.mockgps.mocking.data.AndroidBackgroundRunSetup
import com.lilstiffy.mockgps.mocking.data.AlarmMockWatchdog
import com.lilstiffy.mockgps.mocking.data.AndroidMockLocationSetup
import com.lilstiffy.mockgps.mocking.data.ServiceLocationMocker
import com.lilstiffy.mockgps.mocking.data.SharedPrefsMockSessionStore
import com.lilstiffy.mockgps.mocking.domain.BackgroundRunSetup
import com.lilstiffy.mockgps.mocking.domain.MockLocationSetup
import com.lilstiffy.mockgps.mocking.domain.MockSessionStore
import com.lilstiffy.mockgps.mocking.domain.MockWatchdog
import com.lilstiffy.mockgps.places.data.AndroidMyLocationFinder
import com.lilstiffy.mockgps.places.data.AndroidMyLocationUpdates
import com.lilstiffy.mockgps.places.data.AndroidPlaceGeocoder
import com.lilstiffy.mockgps.places.data.GoogleMapsPlaceDirectory
import com.lilstiffy.mockgps.places.data.SharedPrefsFavoritesRepository
import com.lilstiffy.mockgps.places.data.SharedPrefsLocationHistory
import com.lilstiffy.mockgps.places.domain.FavoritesRepository
import com.lilstiffy.mockgps.places.domain.LocationHistory
import com.lilstiffy.mockgps.places.domain.MyLocationFinder
import com.lilstiffy.mockgps.places.domain.MyLocationUpdates
import com.lilstiffy.mockgps.places.domain.PlaceGeocoder
import com.lilstiffy.mockgps.places.domain.PlaceSearch

/** Builds the app's dependencies once, at startup. The only place that names implementations. */
class AppContainer(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val favorites: FavoritesRepository = SharedPrefsFavoritesRepository(prefs)
    val history: LocationHistory = SharedPrefsLocationHistory(prefs)
    val geocoder: PlaceGeocoder = AndroidPlaceGeocoder(context)
    val placeSearch = PlaceSearch(GoogleMapsPlaceDirectory(context), geocoder)
    val myLocation: MyLocationFinder = AndroidMyLocationFinder(context)
    val myLocationUpdates: MyLocationUpdates = AndroidMyLocationUpdates(context)
    val haptics: Haptics = VibratorHaptics(context)
    val mockLocationSetup: MockLocationSetup = AndroidMockLocationSetup(context)
    val mockSessionStore: MockSessionStore = SharedPrefsMockSessionStore(prefs)
    val mockWatchdog: MockWatchdog = AlarmMockWatchdog(context)
    val backgroundRunSetup: BackgroundRunSetup = AndroidBackgroundRunSetup(context, prefs)

    /** Concrete type: MainActivity attaches the bound service to it. */
    val mocker = ServiceLocationMocker()

    private companion object {
        const val PREFS_NAME = "gpsprefs"
    }
}
