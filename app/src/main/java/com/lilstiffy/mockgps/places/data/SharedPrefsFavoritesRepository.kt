package com.lilstiffy.mockgps.places.data

import android.content.SharedPreferences
import com.google.gson.reflect.TypeToken
import com.lilstiffy.mockgps.core.geo.equalTo
import com.lilstiffy.mockgps.places.domain.FavoritesRepository
import com.lilstiffy.mockgps.places.domain.LocationEntry

class SharedPrefsFavoritesRepository(prefs: SharedPreferences) : FavoritesRepository {
    private val store = JsonListPreference<LocationEntry>(
        prefs,
        KEY_FAVORITES,
        object : TypeToken<MutableList<LocationEntry>>() {}.type
    )

    override fun all(): List<LocationEntry> = store.read()

    override fun contains(entry: LocationEntry): Boolean {
        return store.read().any { it.latLng.equalTo(entry.latLng) }
    }

    override fun toggle(entry: LocationEntry) {
        if (contains(entry)) remove(entry) else add(entry)
    }

    private fun add(entry: LocationEntry) {
        val favorites = store.read()
        favorites.add(entry)
        store.write(favorites)
    }

    private fun remove(entry: LocationEntry) {
        val favorites = store.read()
        favorites.removeIf { it.latLng.equalTo(entry.latLng) }
        store.write(favorites)
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
    }
}
