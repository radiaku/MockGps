package com.lilstiffy.mockgps.mocking.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** Feeds a chosen point to the device as its GPS location. */
interface LocationMocker {
    /** Whether mocking is on, and the point being reported. */
    val state: MockState

    /** The point to report when mocking starts. Ignored while mocking: the point is frozen then. */
    fun setTarget(latLng: LatLng)

    /** Starts mocking if stopped, stops it if running. */
    fun toggle()

    /** Called on the main thread whenever [state] changes, including a stop or resume the app didn't ask for. */
    fun addListener(listener: (MockState) -> Unit)

    fun removeListener(listener: (MockState) -> Unit)
}
