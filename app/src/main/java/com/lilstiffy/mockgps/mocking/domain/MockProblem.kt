package com.lilstiffy.mockgps.mocking.domain

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.core.geo.distanceMetersTo

/** Why a running mocking session is not reaching the phone's location. */
enum class MockProblem { NOT_MOCK_LOCATION_APP, DEVELOPER_OPTIONS_OFF, OTHER_APP_MOCKING }

/** A GPS fix the phone reported: where, and when ([atMillis], on the device's elapsed clock). */
data class ObservedFix(val point: LatLng, val atMillis: Long)

/** Fixes closer than this to the target count as ours; GPS rounding stays well under it. */
const val SAME_POINT_METERS = 1.0

/**
 * The problem stopping the fake location from arriving, or null when all is well.
 *
 * Setup comes first: without it, Android silently drops every push, so nothing else matters.
 * [lastFix] is the phone's latest GPS fix. It only counts as another app's when it is newer than
 * our own last push ([ourLastPushMillis], same clock) and somewhere else than [target].
 */
fun mockProblem(
    isDeveloperOptionsOn: Boolean,
    isSelectedMockApp: Boolean,
    lastFix: ObservedFix?,
    ourLastPushMillis: Long,
    target: LatLng,
): MockProblem? = when {
    !isSelectedMockApp ->
        if (isDeveloperOptionsOn) MockProblem.NOT_MOCK_LOCATION_APP else MockProblem.DEVELOPER_OPTIONS_OFF

    lastFix != null &&
        lastFix.atMillis > ourLastPushMillis &&
        lastFix.point.distanceMetersTo(target) > SAME_POINT_METERS -> MockProblem.OTHER_APP_MOCKING

    else -> null
}

/** A short sentence saying what is wrong, to follow "Location isn't being faked". */
fun MockProblem.reason(): String = when (this) {
    MockProblem.NOT_MOCK_LOCATION_APP -> "MockGps isn't the mock location app any more."
    MockProblem.DEVELOPER_OPTIONS_OFF -> "Developer options are off."
    MockProblem.OTHER_APP_MOCKING -> "Another app is faking a different location."
}

/** The setup step that fixes this problem, or null when the user can't fix it from here. */
fun MockProblem.setupStep(): MockSetupStep? = when (this) {
    MockProblem.NOT_MOCK_LOCATION_APP -> MockSetupStep.SELECT_MOCK_LOCATION_APP
    MockProblem.DEVELOPER_OPTIONS_OFF -> MockSetupStep.ENABLE_DEVELOPER_OPTIONS
    MockProblem.OTHER_APP_MOCKING -> null
}
