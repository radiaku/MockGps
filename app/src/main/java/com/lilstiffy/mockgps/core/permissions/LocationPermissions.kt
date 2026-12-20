package com.lilstiffy.mockgps.core.permissions

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat

object LocationPermissions {
    private const val REQUEST_CODE = 69

    fun requestPermissions(activity: ComponentActivity) {
        activity.requestPermissions(
            arrayOf(
                ACCESS_FINE_LOCATION,
                ACCESS_COARSE_LOCATION
            ), REQUEST_CODE
        )
    }

    fun hasPermission(activity: ComponentActivity): Boolean {
        return ContextCompat.checkSelfPermission(
            activity,
            ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
}
