package com.lilstiffy.mockgps.mocking.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** The running mock session, kept so a restarted service can resume it. */
interface MockSessionStore {
    /** Records that mocking is running at [target]. */
    fun save(target: LatLng)

    /** Records that mocking was stopped on purpose. */
    fun clear()

    /** The point of the session still running, or null when the user stopped it. */
    fun activeTarget(): LatLng?
}
