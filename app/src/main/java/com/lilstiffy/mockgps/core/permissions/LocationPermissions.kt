package com.lilstiffy.mockgps.core.permissions

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat

object LocationPermissions {
    fun hasPermission(activity: ComponentActivity): Boolean {
        return ContextCompat.checkSelfPermission(
            activity,
            ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
}
