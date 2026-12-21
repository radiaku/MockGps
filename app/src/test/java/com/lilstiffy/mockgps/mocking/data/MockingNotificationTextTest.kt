package com.lilstiffy.mockgps.mocking.data

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.MockProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MockingNotificationTextTest {

    @Test
    fun aLeadingPlusCodeIsDropped() {
        assertEquals(
            "Mekar Jaya, Sukmajaya, Depok City",
            placeTitle("HRXR+5F5, Mekar Jaya, Sukmajaya, Depok City")
        )
    }

    @Test
    fun aStreetAddressIsKeptAsItIs() {
        assertEquals(
            "Jl. Margonda Raya No.1, Depok",
            placeTitle("Jl. Margonda Raya No.1, Depok")
        )
    }

    @Test
    fun noAddressMeansNoTitle() {
        assertNull(placeTitle(null))
        assertNull(placeTitle("  "))
        assertNull(placeTitle("HRXR+5F5, "))
    }

    @Test
    fun coordinatesHaveFiveDecimalsWhateverTheLocale() {
        assertEquals("-6.40015, 106.84111", coordinatesText(LatLng(-6.4001524, 106.8411112)))
    }

    @Test
    fun aSetupProblemTellsTheUserToTap() {
        assertEquals(
            "MockGps isn't the mock location app any more. Tap to fix.",
            problemNotificationText(MockProblem.NOT_MOCK_LOCATION_APP)
        )
        assertEquals(
            "Developer options are off. Tap to fix.",
            problemNotificationText(MockProblem.DEVELOPER_OPTIONS_OFF)
        )
    }

    @Test
    fun anotherAppsFakeHasNothingToTap() {
        assertEquals(
            "Another app is faking a different location.",
            problemNotificationText(MockProblem.OTHER_APP_MOCKING)
        )
    }

    @Test
    fun thePausedNoticeTellsTheUserToTapToCarryOn() {
        assertEquals("Mocking paused", PAUSED_TITLE)
        assertEquals("Tap to carry on.", PAUSED_TEXT)
    }
}
