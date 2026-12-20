package com.lilstiffy.mockgps.mocking.data

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.lilstiffy.mockgps.mocking.domain.MockLocationSetup

/** Reads the device's Developer options state and the selected mock location app. */
class AndroidMockLocationSetup(private val context: Context) : MockLocationSetup {

    override fun isDeveloperOptionsEnabled(): Boolean =
        Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
            0
        ) == 1

    override fun isSelectedMockLocationApp(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val uid = Process.myUid()
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION, uid, context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION, uid, context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
