package com.lilstiffy.mockgps.mocking.domain

import com.lilstiffy.mockgps.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MockProblemTest {
    private val target = LatLng(-6.175308, 106.827111)
    private val farAway = LatLng(-6.2, 106.9)

    private fun problem(
        developerOptions: Boolean = true,
        selected: Boolean = true,
        fix: ObservedFix? = null,
        lastPush: Long = 1_000,
    ) = mockProblem(developerOptions, selected, fix, lastPush, target)

    @Test
    fun healthyWhenSetUpAndNoOtherFix() {
        assertNull(problem())
    }

    @Test
    fun notBeingTheMockAppIsReported() {
        assertEquals(MockProblem.NOT_MOCK_LOCATION_APP, problem(selected = false))
    }

    @Test
    fun developerOptionsOffIsReportedWhenNotSelected() {
        assertEquals(
            MockProblem.DEVELOPER_OPTIONS_OFF,
            problem(developerOptions = false, selected = false)
        )
    }

    @Test
    fun aNewerFixElsewhereMeansAnotherAppIsMocking() {
        assertEquals(
            MockProblem.OTHER_APP_MOCKING,
            problem(fix = ObservedFix(farAway, atMillis = 1_500))
        )
    }

    @Test
    fun ourOwnPushIsNotFlagged() {
        // Same moment and same place as our push.
        assertNull(problem(fix = ObservedFix(target, atMillis = 1_000)))
        // Even if it carries a slightly newer stamp, it is at our point.
        assertNull(problem(fix = ObservedFix(target, atMillis = 1_200)))
    }

    @Test
    fun aFixOlderThanOurLastPushIsIgnored() {
        assertNull(problem(fix = ObservedFix(farAway, atMillis = 900)))
        assertNull(problem(fix = ObservedFix(farAway, atMillis = 1_000)))
    }

    @Test
    fun aFixWithinAMetreIsNotFlagged() {
        // About 0.3 m north of the target.
        val near = LatLng(target.latitude + 0.0000027, target.longitude)
        assertNull(problem(fix = ObservedFix(near, atMillis = 2_000)))
    }

    @Test
    fun aFixJustOverAMetreAwayIsFlagged() {
        // About 2.2 m north of the target.
        val near = LatLng(target.latitude + 0.00002, target.longitude)
        assertEquals(
            MockProblem.OTHER_APP_MOCKING,
            problem(fix = ObservedFix(near, atMillis = 2_000))
        )
    }

    @Test
    fun setupProblemsWinOverAnotherAppsFix() {
        assertEquals(
            MockProblem.NOT_MOCK_LOCATION_APP,
            problem(selected = false, fix = ObservedFix(farAway, atMillis = 2_000))
        )
    }

    @Test
    fun onlySetupProblemsHaveAFixStep() {
        assertEquals(MockSetupStep.SELECT_MOCK_LOCATION_APP, MockProblem.NOT_MOCK_LOCATION_APP.setupStep())
        assertEquals(MockSetupStep.ENABLE_DEVELOPER_OPTIONS, MockProblem.DEVELOPER_OPTIONS_OFF.setupStep())
        assertNull(MockProblem.OTHER_APP_MOCKING.setupStep())
        MockProblem.values().forEach { assertNotNull(it.reason()) }
    }
}
