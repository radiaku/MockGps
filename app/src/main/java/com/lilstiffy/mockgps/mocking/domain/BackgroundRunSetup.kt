package com.lilstiffy.mockgps.mocking.domain

/** Whether to ask the user to exempt the app from battery optimisation, so mocking isn't cut off. */
interface BackgroundRunSetup {
    /** True when the app isn't exempt yet and the user hasn't been asked before. */
    fun shouldAsk(): Boolean

    /** Records that the user was asked, so it happens only once. */
    fun markAsked()
}
