package com.lilstiffy.mockgps.mocking.domain

import com.lilstiffy.mockgps.core.geo.LatLng

/** Whether mocking is on, and the point that is (or, when off, would be) reported. */
data class MockState(val isMocking: Boolean, val target: LatLng?)
