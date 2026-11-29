package com.example.system

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log

/**
 * DefaultAssistantManager:
 * Manages checking and setting INSHAKE as the phone's Default Digital Assistant App
 * (replacing Google Assistant / Gemini).
 */
object DefaultAssistantManager {

    private const val TAG = "DefaultAssistantMgr"
    const val GOOGLE_ASSISTANT_PACKAGE = "com.google.android.googlequicksearchbox"

    /**
     * Checks if INSHAKE is currently the phone's Default Digital Assistant.
     */
    fun isDefaultAssistant(context: Context): Boolean {
        // Method 1: Android 10+ (API 29+) RoleManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                    if (roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
                        return true
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "RoleManager check failed: ${e.message}")
            }
        }

        // Method 2: Check secure settings for voice interaction service
        try {
            val voiceService = Settings.Secure.getString(
                context.contentResolver,
                "voice_interaction_service"
            ) ?: ""
            if (voiceService.contains(context.packageName, ignoreCase = true)) {
                return true
            }

            val assistantSetting = Settings.Secure.getString(
                context.contentResolver,
                "assistant"
            ) ?: ""
            if (assistantSetting.contains(context.packageName, ignoreCase = true)) {
                return true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Settings.Secure check failed: ${e.message}")
        }

        return false
    }

    /**
     * Returns the name/label of the current default assistant app on the device.
     */
    fun getCurrentAssistantLabel(context: Context): String {
        if (isDefaultAssistant(context)) {
            return "INSHAKE AI (Active Default)"
        }

        try {
            val voiceService = Settings.Secure.getString(
                context.contentResolver,
                "voice_interaction_service"
            ) ?: Settings.Secure.getString(context.contentResolver, "assistant") ?: ""

            if (voiceService.contains("google", ignoreCase = true)) {
                return "Google Assistant"
            }
            if (voiceService.isNotBlank()) {
                val pkg = voiceService.substringBefore('/')
                return try {
                    val pm = context.packageManager
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                } catch (_: Exception) {
                    pkg
                }
            }
        } catch (_: Exception) {}

        return "Google Assistant"
    }

    /**
     * Requests the user to set INSHAKE as the Default Digital Assistant.
     * Uses Android's native RoleManager system dialog on Android 10+,
     * or directs to Android's "Voice Input & Assist" settings page.
     */
    fun requestSetAsDefaultAssistant(context: Context) {
        // Attempt 1: Android 10+ RoleManager prompt (shows official system dialog)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && context is Activity) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
                    context.startActivity(intent)
                    return
                }
            } catch (e: Exception) {
                Log.w(TAG, "RoleManager request failed, using settings fallback: ${e.message}")
            }
        }

        // Attempt 2: Direct to Android Voice & Assistant settings
        openAssistantSettings(context)
    }

    /**
     * Opens Android's system settings screen to select the Default Digital Assistant app.
     */
    fun openAssistantSettings(context: Context) {
        val intents = listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS)
        )

        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {}
        }
    }
}
