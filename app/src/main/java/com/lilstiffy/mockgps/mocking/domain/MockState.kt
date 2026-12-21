package com.lilstiffy.mockgps.mocking.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/**
 * Whether mocking is on, and the point that is (or, when off, would be) reported.
 * [problem] is set while a running session isn't reaching the phone's location.
 */
data class MockState(
    val isMocking: Boolean,
    val target: LatLng?,
    val problem: MockProblem? = null,
)
