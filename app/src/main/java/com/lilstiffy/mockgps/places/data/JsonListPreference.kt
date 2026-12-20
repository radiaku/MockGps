package com.lilstiffy.mockgps.places.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.gson.Gson
import java.lang.reflect.Type

/**
 * A list stored as one JSON string under [key]. [listType] must be a full generic type,
 * e.g. `object : TypeToken<MutableList<X>>() {}.type`, created where X is concrete.
 */
internal class JsonListPreference<T>(
    private val prefs: SharedPreferences,
    private val key: String,
    private val listType: Type,
) {
    fun read(): MutableList<T> {
        val json = prefs.getString(key, "[]")
        return Gson().fromJson(json, listType)
    }

    fun write(value: MutableList<T>) {
        val json = Gson().toJson(value)
        prefs.edit {
            putString(key, json)
            commit()
        }
    }
}
