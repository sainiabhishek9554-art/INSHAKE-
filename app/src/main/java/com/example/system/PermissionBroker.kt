package com.example.system

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Type of permission or special access requirement.
 */
enum class PermissionType {
    RUNTIME,
    NOTIFICATION_LISTENER,
    ACCESSIBILITY_SERVICE,
    BATTERY_OPTIMIZATION,
    SYSTEM_ALERT_WINDOW
}

/**
 * Audit log entry for tracking permission status checks & decisions.
 */
data class PermissionAuditEntry(
    val id: String = System.currentTimeMillis().toString(),
    val permission: String,
    val type: PermissionType,
    val isGranted: Boolean,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
}

/**
 * State for requesting user permission interactively via Compose Dialog.
 */
data class PermissionRequestPrompt(
    val permission: String,
    val type: PermissionType,
    val title: String,
    val reason: String,
    val isRequired: Boolean = false,
    val onGranted: () -> Unit = {},
    val onDenied: () -> Unit = {}
)

/**
 * PermissionBroker: Centralized system broker for checking, requesting, logging,
 * and routing runtime and special system permissions across the INSHAKE copilot.
 */
object PermissionBroker {

    private val _auditLogs = MutableStateFlow<List<PermissionAuditEntry>>(emptyList())
    val auditLogs: StateFlow<List<PermissionAuditEntry>> = _auditLogs.asStateFlow()

    private val _activePrompt = MutableStateFlow<PermissionRequestPrompt?>(null)
    val activePrompt: StateFlow<PermissionRequestPrompt?> = _activePrompt.asStateFlow()

    // 1. Runtime Permission Checks
    fun hasPermission(context: Context, permission: String): Boolean {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        logAudit(permission, PermissionType.RUNTIME, granted, "Standard check")
        return granted
    }

    fun hasContactsPermission(context: Context): Boolean =
        hasPermission(context, Manifest.permission.READ_CONTACTS)

    fun hasCallPhonePermission(context: Context): Boolean =
        hasPermission(context, Manifest.permission.CALL_PHONE)

    fun hasAudioRecordPermission(context: Context): Boolean =
        hasPermission(context, Manifest.permission.RECORD_AUDIO)

    fun hasCameraPermission(context: Context): Boolean =
        hasPermission(context, Manifest.permission.CAMERA)

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
    }

    // 2. Special Access Checks
    fun isNotificationListenerEnabled(context: Context): Boolean {
        val packageName = context.packageName
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        val isEnabled = flat?.contains(packageName) == true
        logAudit("NOTIFICATION_LISTENER", PermissionType.NOTIFICATION_LISTENER, isEnabled, "Notification Access Check")
        return isEnabled
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponentName = ComponentName(context, InshakeAccessibilityService::class.java).flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val accessibilityEnabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED, 0
        ) == 1

        val isEnabled = accessibilityEnabled && enabledServices.contains(expectedComponentName)
        logAudit("ACCESSIBILITY_SERVICE", PermissionType.ACCESSIBILITY_SERVICE, isEnabled, "Accessibility Service Check")
        return isEnabled
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isIgnoring = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        logAudit("BATTERY_OPTIMIZATION", PermissionType.BATTERY_OPTIMIZATION, isIgnoring, "Battery Optimization Whitelist Check")
        return isIgnoring
    }

    fun canDrawOverlays(context: Context): Boolean {
        val canDraw = Settings.canDrawOverlays(context)
        logAudit("SYSTEM_ALERT_WINDOW", PermissionType.SYSTEM_ALERT_WINDOW, canDraw, "Overlay Window Check")
        return canDraw
    }

    // 3. Request Dialog / Routing
    fun promptPermission(
        permission: String,
        type: PermissionType,
        title: String,
        reason: String,
        onGranted: () -> Unit = {},
        onDenied: () -> Unit = {}
    ) {
        _activePrompt.value = PermissionRequestPrompt(
            permission = permission,
            type = type,
            title = title,
            reason = reason,
            onGranted = {
                _activePrompt.value = null
                onGranted()
            },
            onDenied = {
                _activePrompt.value = null
                onDenied()
            }
        )
    }

    fun dismissPrompt() {
        _activePrompt.value?.onDenied?.invoke()
        _activePrompt.value = null
    }

    // 4. Intent Launchers for Special Access Settings
    fun openNotificationListenerSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            openAppSettings(context)
        }
    }

    fun openAccessibilitySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            openAppSettings(context)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true) {
            android.widget.Toast.makeText(
                context,
                "⚡ Keep Alive Active: INSHAKE battery is already unrestricted!",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e2: Exception) {
                openAppSettings(context)
            }
        }
    }

    fun openAppSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Attempts to open OEM-specific Autostart & Background Protection Settings
     * for Xiaomi, Oppo, Vivo, Samsung, Huawei, OnePlus.
     */
    fun openOemAutostartSettings(context: Context): Boolean {
        val manufacturer = Build.MANUFACTURER.lowercase()
        val intentsToTry = mutableListOf<Intent>()

        when {
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") -> {
                intentsToTry.add(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")))
                intentsToTry.add(Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")))
            }
            manufacturer.contains("samsung") -> {
                intentsToTry.add(Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")))
                intentsToTry.add(Intent().setComponent(ComponentName("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity")))
            }
            manufacturer.contains("oppo") || manufacturer.contains("realme") -> {
                intentsToTry.add(Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")))
                intentsToTry.add(Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")))
                intentsToTry.add(Intent().setComponent(ComponentName("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelga设置.PowerUsageModelActivity")))
            }
            manufacturer.contains("vivo") || manufacturer.contains("iqoo") -> {
                intentsToTry.add(Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")))
                intentsToTry.add(Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")))
            }
            manufacturer.contains("huawei") || manufacturer.contains("honor") -> {
                intentsToTry.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")))
                intentsToTry.add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")))
            }
        }

        for (intent in intentsToTry) {
            try {
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                return true
            } catch (e: Exception) {
                // Continue trying fallbacks
            }
        }

        openBatteryOptimizationSettings(context)
        return false
    }

    private fun logAudit(permission: String, type: PermissionType, isGranted: Boolean, reason: String) {
        val entry = PermissionAuditEntry(
            permission = permission,
            type = type,
            isGranted = isGranted,
            reason = reason
        )
        val current = _auditLogs.value.toMutableList()
        current.add(0, entry)
        if (current.size > 50) {
            _auditLogs.value = current.take(50)
        } else {
            _auditLogs.value = current
        }
    }
}
