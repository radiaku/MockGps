package com.lilstiffy.mockgps.mocking.data

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.MockProblem
import com.lilstiffy.mockgps.mocking.domain.reason
import com.lilstiffy.mockgps.mocking.domain.setupStep
import java.util.Locale

// A short Plus Code ("HRXR+5F5, ") that some geocoders put before the street or area name.
private val LEADING_PLUS_CODE = Regex("^[23456789CFGHJMPQRVWX]{2,8}\\+[23456789CFGHJMPQRVWX]*,\\s*")

/** The place name to lead the notification with, or null when there is none. */
internal fun placeTitle(addressLine: String?): String? =
    addressLine?.replace(LEADING_PLUS_CODE, "")?.trim()?.takeIf { it.isNotEmpty() }

/** The point as "lat, lng" with five decimals (about a metre), so it fits on one line. */
internal fun coordinatesText(target: LatLng): String =
    String.format(Locale.US, "%.5f, %.5f", target.latitude, target.longitude)

internal const val PROBLEM_TITLE = "Location isn't being faked"

/** The notification text for [problem]; the fixable ones end with a hint to tap. */
internal fun problemNotificationText(problem: MockProblem): String =
    if (problem.setupStep() != null) "${problem.reason()} Tap to fix." else problem.reason()

internal const val PAUSED_TITLE = "Mocking paused"

internal const val PAUSED_TEXT = "Tap to carry on."
