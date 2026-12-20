package com.lilstiffy.mockgps.places.domain

/** The user's saved places. Two entries are the same place when their coordinates are equal. */
interface FavoritesRepository {
    fun all(): List<LocationEntry>
    fun contains(entry: LocationEntry): Boolean

    /** Removes the entry if it is saved, otherwise saves it. */
    fun toggle(entry: LocationEntry)
}
