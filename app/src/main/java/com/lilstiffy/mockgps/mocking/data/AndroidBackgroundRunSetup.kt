package com.lilstiffy.mockgps.mocking.data

import android.content.Context
import android.content.SharedPreferences
import android.os.PowerManager
import com.lilstiffy.mockgps.mocking.domain.BackgroundRunSetup

/** Reads the battery optimisation state from the system and remembers in prefs that we asked. */
class AndroidBackgroundRunSetup(
    private val context: Context,
    private val prefs: SharedPreferences,
) : BackgroundRunSetup {

    override fun shouldAsk(): Boolean {
        if (prefs.getBoolean(KEY_ASKED, false)) return false
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return false
        return !powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    override fun markAsked() {
        prefs.edit().putBoolean(KEY_ASKED, true).apply()
    }

    private companion object {
        const val KEY_ASKED = "asked_background_run"
    }
}
