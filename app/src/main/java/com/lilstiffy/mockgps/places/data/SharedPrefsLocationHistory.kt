package com.lilstiffy.mockgps.places.data

import android.content.SharedPreferences
import com.google.android.gms.maps.model.LatLng
import com.google.gson.reflect.TypeToken
import com.lilstiffy.mockgps.places.domain.LocationHistory

class SharedPrefsLocationHistory(prefs: SharedPreferences) : LocationHistory {
    private val store = JsonListPreference<LatLng>(
        prefs,
        KEY_HISTORY,
        object : TypeToken<MutableList<LatLng>>() {}.type
    )

    override fun latest(): LatLng {
        return store.read().lastOrNull() ?: LocationHistory.DEFAULT_LOCATION
    }

    override fun add(latLng: LatLng) {
        val history = store.read()
        if (!history.contains(latLng)) {
            history.add(latLng)
            store.write(history)
        }
    }

    private companion object {
        const val KEY_HISTORY = "history"
    }
}
