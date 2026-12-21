package com.lilstiffy.mockgps.mocking.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MockWatchdogTest {

    @Test
    fun noSavedSessionStopsWatching() {
        assertEquals(WatchdogAction.StopWatching, watchdogAction(false, serviceIsMocking = false))
        assertEquals(WatchdogAction.StopWatching, watchdogAction(false, serviceIsMocking = true))
    }

    @Test
    fun aSavedSessionThatIsRunningJustKeepsWatching() {
        assertEquals(WatchdogAction.KeepWatching, watchdogAction(true, serviceIsMocking = true))
    }

    @Test
    fun aSavedSessionThatIsNotRunningIsResumed() {
        assertEquals(WatchdogAction.Resume, watchdogAction(true, serviceIsMocking = false))
    }
}
