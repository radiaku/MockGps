package com.lilstiffy.mockgps.mocking.domain

/**
 * Keeps an eye on a mock session the user never stopped, so it comes back by itself when the
 * system kills the app and doesn't restart it.
 */
interface MockWatchdog {
    /** Starts (or keeps) checking on the saved session every so often. */
    fun watch()

    /** The user stopped mocking: no more checks. */
    fun stopWatching()
}

/** What a watchdog check should do next. */
enum class WatchdogAction {
    /** No saved session: nothing to keep alive. */
    StopWatching,

    /** The service is mocking: only schedule the next check. */
    KeepWatching,

    /** A saved session but no service mocking: start the service, and keep watching. */
    Resume,
}

fun watchdogAction(hasSavedSession: Boolean, serviceIsMocking: Boolean): WatchdogAction = when {
    !hasSavedSession -> WatchdogAction.StopWatching
    serviceIsMocking -> WatchdogAction.KeepWatching
    else -> WatchdogAction.Resume
}
