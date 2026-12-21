package com.lilstiffy.mockgps.mocking.data

import android.content.SharedPreferences
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.MockSessionStore

/** [MockSessionStore] in SharedPreferences. Coordinates are stored as raw bits to lose no precision. */
class SharedPrefsMockSessionStore(private val prefs: SharedPreferences) : MockSessionStore {

    override fun save(target: LatLng) {
        prefs.edit()
            .putLong(KEY_LAT, target.latitude.toRawBits())
            .putLong(KEY_LNG, target.longitude.toRawBits())
            .apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_LAT).remove(KEY_LNG).apply()
    }

    override fun activeTarget(): LatLng? {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LNG)) return null
        return LatLng(
            Double.fromBits(prefs.getLong(KEY_LAT, 0L)),
            Double.fromBits(prefs.getLong(KEY_LNG, 0L))
        )
    }

    private companion object {
        const val KEY_LAT = "mock_session_lat_bits"
        const val KEY_LNG = "mock_session_lng_bits"
    }
}
