package com.example.system.max.permissions

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.system.InshakeAccessibilityService
import com.example.system.InshakeNotificationListenerService

enum class MaxPermissionCategory(
    val title: String,
    val description: String,
    val isCritical: Boolean
) {
    TELECOM_CALLS(
        "Phone Calls & Telecom",
        "Detect incoming calls, announce caller names, voice answer/reject, speaker control.",
        true
    ),
    CONTACTS_SMS(
        "Contacts & Smart SMS",
        "Read contact names for caller identification and send Claude smart rejection replies.",
        true
    ),
    ACCESSIBILITY(
        "Accessibility Screen Automation",
        "Universal hands-free UI automation across Instagram, WhatsApp, and other apps.",
        true
    ),
    NOTIFICATION_LISTENER(
        "Notification Listener Access",
        "Read incoming messages and reply directly via RemoteInput actions without opening apps.",
        true
    ),
    MICROPHONE(
        "Microphone & Audio Pipeline",
        "Always-ready hands-free voice recognition, wake phrase detection, and barge-in.",
        true
    ),
    OVERLAY(
        "Floating Orb System Overlay",
        "Display floating AI orb over all apps for hands-free control anywhere on device.",
        false
    ),
    BATTERY_SAVER(
        "Background Battery Exemption",
        "Prevents OEM task killers from terminating MAX background assistant.",
        false
    ),
    DND_POLICY(
        "Do Not Disturb Policy",
        "Adjust volume, silence spam calls, and manage smart notification triage.",
        false
    )
}

data class MaxPermissionItem(
    val category: MaxPermissionCategory,
    val isGranted: Boolean,
    val requiredApiLevel: Int = Build.VERSION_CODES.Q,
    val settingsActionName: String,
    val permissions: List<String> = emptyList()
)

data class MaxPermissionsSnapshot(
    val items: List<MaxPermissionItem>,
    val totalRequired: Int,
    val grantedCount: Int,
    val isFullyConfigured: Boolean
)

object MaxPermissionManager {

    fun getSnapshot(context: Context): MaxPermissionsSnapshot {
        val items = mutableListOf<MaxPermissionItem>()

        // 1. Telecom & Calls
        val telecomPermissions = mutableListOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            telecomPermissions.add(Manifest.permission.ANSWER_PHONE_CALLS)
        }
        telecomPermissions.add(Manifest.permission.READ_CALL_LOG)

        val telecomGranted = telecomPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.TELECOM_CALLS,
                isGranted = telecomGranted,
                settingsActionName = Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                permissions = telecomPermissions
            )
        )

        // 2. Contacts & SMS
        val contactSmsPermissions = listOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS
        )
        val contactsGranted = contactSmsPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.CONTACTS_SMS,
                isGranted = contactsGranted,
                settingsActionName = Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                permissions = contactSmsPermissions
            )
        )

        // 3. Accessibility Service
        val isAccessibilityActive = InshakeAccessibilityService.isServiceActive.value
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.ACCESSIBILITY,
                isGranted = isAccessibilityActive,
                settingsActionName = Settings.ACTION_ACCESSIBILITY_SETTINGS
            )
        )

        // 4. Notification Listener
        val enabledListeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
        val isNotificationListenerActive = enabledListeners.contains(context.packageName) || InshakeNotificationListenerService.instance != null
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.NOTIFICATION_LISTENER,
                isGranted = isNotificationListenerActive,
                settingsActionName = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            )
        )

        // 5. Microphone
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.MICROPHONE,
                isGranted = micGranted,
                settingsActionName = Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                permissions = listOf(Manifest.permission.RECORD_AUDIO)
            )
        )

        // 6. System Overlay (Draw over apps)
        val overlayGranted = Settings.canDrawOverlays(context)
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.OVERLAY,
                isGranted = overlayGranted,
                settingsActionName = Settings.ACTION_MANAGE_OVERLAY_PERMISSION
            )
        )

        // 7. Battery Optimization Exemption
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isIgnoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.BATTERY_SAVER,
                isGranted = isIgnoringBattery,
                settingsActionName = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
            )
        )

        // 8. DND Policy Access
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dndGranted = notificationManager?.isNotificationPolicyAccessGranted ?: false
        items.add(
            MaxPermissionItem(
                category = MaxPermissionCategory.DND_POLICY,
                isGranted = dndGranted,
                settingsActionName = Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            )
        )

        val grantedCount = items.count { it.isGranted }
        val total = items.size
        return MaxPermissionsSnapshot(
            items = items,
            totalRequired = total,
            grantedCount = grantedCount,
            isFullyConfigured = items.filter { it.category.isCritical }.all { it.isGranted }
        )
    }

    /**
     * Launches the exact settings page corresponding to the permission category.
     */
    fun openExactSettings(context: Context, item: MaxPermissionItem) {
        try {
            when (item.settingsActionName) {
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS -> {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION -> {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS -> {
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
                else -> {
                    val intent = Intent(item.settingsActionName).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
            }
        } catch (e: Exception) {
            // Fallback to app details
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
        }
    }
}
