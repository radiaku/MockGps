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
import androidx.core.os.bundleOf
import com.lilstiffy.mockgps.mocking.domain.MockSetupStep

/** Tells the user which setting is still off and offers a shortcut to the right screen. */
@Composable
fun MockSetupDialog(step: MockSetupStep, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val (title, message, settings) = when (step) {
        MockSetupStep.ENABLE_DEVELOPER_OPTIONS -> Triple(
            "Turn on Developer options",
            "MockGps needs Android's Developer options. Open About phone and tap Build number " +
                "7 times. Then, in Developer options, choose MockGps under " +
                "\"Select mock location app\".",
            SettingsRow(Settings.ACTION_DEVICE_INFO_SETTINGS, highlightKey = "build_number")
        )

        MockSetupStep.SELECT_MOCK_LOCATION_APP -> Triple(
            "Select MockGps for mock locations",
            "In Developer options, tap \"Select mock location app\" and choose MockGps. " +
                "Then press Start again.",
            SettingsRow(
                Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
                highlightKey = "mock_location_app"
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = {
                openSettings(context, settings)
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

/** A system settings screen, and the key of the row on it the user needs. */
private data class SettingsRow(val action: String, val highlightKey: String)

// What Android's Settings app reads to scroll to a row and highlight it, as its own search
// results do. It looks for the key inside the fragment arguments, so it goes in both places.
// A Settings app that doesn't know them simply opens the screen at the top.
private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
private const val EXTRA_SHOW_FRAGMENT_ARGUMENTS = ":settings:show_fragment_args"

private fun openSettings(context: Context, settings: SettingsRow) {
    val intent = Intent(settings.action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .putExtra(EXTRA_FRAGMENT_ARG_KEY, settings.highlightKey)
        .putExtra(
            EXTRA_SHOW_FRAGMENT_ARGUMENTS,
            bundleOf(EXTRA_FRAGMENT_ARG_KEY to settings.highlightKey)
        )
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
