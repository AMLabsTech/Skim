package com.amlabstech.skim

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberNotificationPermissionRequester(): (onResult: (granted: Boolean) -> Unit) -> Unit {
    var showSettingsDialog by remember { mutableStateOf(false) }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Notifications disabled") },
            text = {
                Text("Notifications are turned off for Skim. Open app settings to enable them.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSettingsDialog = false
                        NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { url ->
                            UIApplication.sharedApplication.openURL(
                                url = url,
                                options = emptyMap<Any?, Any>(),
                                completionHandler = null,
                            )
                        }
                    },
                ) {
                    Text("Open settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    return remember {
        { onResult ->
            val center = UNUserNotificationCenter.currentNotificationCenter()
            center.getNotificationSettingsWithCompletionHandler { settings ->
                when (settings?.authorizationStatus) {
                    UNAuthorizationStatusAuthorized,
                    UNAuthorizationStatusProvisional,
                    UNAuthorizationStatusEphemeral,
                        -> dispatch_async(dispatch_get_main_queue()) {
                        onResult(true)
                    }

                    UNAuthorizationStatusDenied -> dispatch_async(dispatch_get_main_queue()) {
                        showSettingsDialog = true
                        onResult(false)
                    }

                    UNAuthorizationStatusNotDetermined,
                    null,
                        -> center.requestAuthorizationWithOptions(
                        options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
                    ) { granted, _ ->
                        dispatch_async(dispatch_get_main_queue()) {
                            onResult(granted)
                        }
                    }

                    else -> dispatch_async(dispatch_get_main_queue()) {
                        onResult(false)
                    }
                }
            }
        }
    }
}