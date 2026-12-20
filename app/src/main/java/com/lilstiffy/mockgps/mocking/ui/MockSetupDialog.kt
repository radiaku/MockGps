package com.lilstiffy.mockgps.mocking.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.lilstiffy.mockgps.mocking.domain.MockSetupStep

/** Tells the user which setting is still off and offers a shortcut to the right screen. */
@Composable
fun MockSetupDialog(step: MockSetupStep, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val (title, message, settingsAction) = when (step) {
        MockSetupStep.ENABLE_DEVELOPER_OPTIONS -> Triple(
            "Turn on Developer options",
            "MockGps needs Android's Developer options. Open About phone and tap Build number " +
                "7 times. Then, in Developer options, choose MockGps under " +
                "\"Select mock location app\".",
            Settings.ACTION_DEVICE_INFO_SETTINGS
        )

        MockSetupStep.SELECT_MOCK_LOCATION_APP -> Triple(
            "Select MockGps for mock locations",
            "In Developer options, tap \"Select mock location app\" and choose MockGps. " +
                "Then press Start again.",
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = {
                openSettings(context, settingsAction)
                onDismiss()
            }) {
                Text("Open settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun openSettings(context: Context, action: String) {
    try {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
