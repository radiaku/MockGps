package com.lilstiffy.mockgps.mocking.domain

/** Whether the device currently lets this app mock its location. */
interface MockLocationSetup {
    fun isDeveloperOptionsEnabled(): Boolean
    fun isSelectedMockLocationApp(): Boolean
}

/** What the user still has to turn on before mocking can start. */
enum class MockSetupStep { ENABLE_DEVELOPER_OPTIONS, SELECT_MOCK_LOCATION_APP }

/** The missing step, or null when mocking can start. */
fun MockLocationSetup.missingStep(): MockSetupStep? = when {
    isSelectedMockLocationApp() -> null
    !isDeveloperOptionsEnabled() -> MockSetupStep.ENABLE_DEVELOPER_OPTIONS
    else -> MockSetupStep.SELECT_MOCK_LOCATION_APP
}
