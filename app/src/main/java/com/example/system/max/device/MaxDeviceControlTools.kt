package com.example.system.max.device

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.example.system.AppUsageManager
import com.example.system.FileCategory
import com.example.system.InshakeFileManager
import com.example.system.InshakeSettingsController
import com.example.system.PhoneSystemController
import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: focus_mode
 * Activates temporary app blocking and generates daily screen-time reports.
 */
class MaxFocusModeTool : MaxTool {
    override val name: String = "focus_mode"
    override val description: String =
        "Manages Digital Wellbeing focus mode: blocks distracting apps for a specified duration, or generates daily screen-time and app usage reports."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.MEDIUM

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("start", "stop", "report", "status")))
                    put("description", "Action: 'start' (block apps), 'stop' (end focus mode), or 'report' (screen-time stats).")
                })
                put("duration_minutes", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Duration in minutes for focus mode block (default: 30).")
                })
                put("apps", JSONObject().apply {
                    put("type", "array")
                    put("items", JSONObject().apply { put("type", "string") })
                    put("description", "Optional list of package names or app names to block (defaults to common social/entertainment apps).")
                })
            })
            put("required", JSONArray(listOf("action")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val action = (parameters["action"] as? String ?: "report").lowercase().trim()
        val durationMinutes = (parameters["duration_minutes"] as? Number)?.toLong() ?: 30L
        val appsParam = parameters["apps"] as? List<*>
        val ctx = context.context

        when (action) {
            "start" -> {
                val defaultDistractions = listOf(
                    "com.instagram.android",
                    "com.google.android.youtube",
                    "com.twitter.android",
                    "com.facebook.katana",
                    "com.snapchat.android"
                )
                val targetApps = appsParam?.mapNotNull { it?.toString() }?.ifEmpty { defaultDistractions } ?: defaultDistractions
                AppUsageManager.startFocusMode(ctx, durationMinutes, targetApps)

                val speech = if (context.languageCode.startsWith("hi")) {
                    "Focus mode $durationMinutes minute ke liye shuru kar diya gaya hai. Distracting apps block rahenge."
                } else {
                    "Focus mode activated for $durationMinutes minutes. Social and entertainment apps are temporarily blocked."
                }

                MaxToolResult(
                    success = true,
                    output = "🎯 **Focus Mode Active**: Blocking ${targetApps.size} apps for $durationMinutes minutes.",
                    speechResponse = speech,
                    actionTag = "FOCUS_MODE_STARTED"
                )
            }
            "stop" -> {
                AppUsageManager.stopFocusMode()
                MaxToolResult(
                    success = true,
                    output = "🔓 **Focus Mode Ended**: All app restrictions lifted.",
                    speechResponse = "Focus mode ended. All apps unblocked.",
                    actionTag = "FOCUS_MODE_STOPPED"
                )
            }
            "report" -> {
                val report = AppUsageManager.getScreenTimeReport(ctx)
                val speech = if (context.languageCode.startsWith("hi")) report.speechSummaryHi else report.speechSummaryEn

                val topAppsText = report.topApps.take(4).joinToString("\n") {
                    "• ${it.appName}: ${it.formattedDuration}"
                }

                MaxToolResult(
                    success = true,
                    output = "📊 **Screen Time Report (${report.period})**:\nTotal Screen Time: **${report.formattedTotalTime}**\n$topAppsText",
                    speechResponse = speech,
                    actionTag = "SCREEN_TIME_REPORT"
                )
            }
            else -> {
                val active = AppUsageManager.isFocusModeActive.value
                MaxToolResult(
                    success = true,
                    output = "Focus mode is currently ${if (active) "ACTIVE" else "INACTIVE"}.",
                    speechResponse = "Focus mode is ${if (active) "active" else "off"}."
                )
            }
        }
    }
}

/**
 * Tool: voice_file_manager
 * Finds, previews, deletes, and shares files via natural voice ("send my last screenshot on WhatsApp").
 */
class MaxVoiceFileManagerTool : MaxTool {
    override val name: String = "voice_file_manager"
    override val description: String =
        "Voice-driven file manager: finds files, screenshots, downloads, documents, and shares them directly on WhatsApp or other apps."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("find", "send_last_screenshot", "share_file", "delete")))
                    put("description", "Action to perform on files.")
                })
                put("category", JSONObject().apply {
                    put("type", "string")
                    put("description", "'screenshot', 'download', 'document', 'image', or 'video'.")
                })
                put("share_target", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target contact or app (e.g., 'whatsapp', contact name).")
                })
                put("query", JSONObject().apply {
                    put("type", "string")
                    put("description", "Search query or file name.")
                })
            })
            put("required", JSONArray(listOf("action")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val action = (parameters["action"] as? String ?: "find").lowercase().trim()
        val shareTarget = parameters["share_target"] as? String
        val ctx = context.context

        when (action) {
            "send_last_screenshot", "share_screenshot" -> {
                val screenshots = InshakeFileManager.findFiles(ctx, category = FileCategory.SCREENSHOT, recency = "RECENT", limit = 1)
                val lastScreenshot = screenshots.firstOrNull()
                if (lastScreenshot != null) {
                    val (shareSuccess, shareMsg) = InshakeFileManager.sendFile(
                        context = ctx,
                        fileItem = lastScreenshot,
                        targetApp = if (shareTarget?.contains("whatsapp", ignoreCase = true) == true) "com.whatsapp" else ""
                    )
                    MaxToolResult(
                        success = shareSuccess,
                        output = "📸 **Latest Screenshot**: ${lastScreenshot.displayName} (${lastScreenshot.formattedSize})\nOpened in WhatsApp/Share drawer.",
                        speechResponse = "Sharing your latest screenshot on ${shareTarget ?: "WhatsApp"}.",
                        actionTag = "SHARE_SCREENSHOT"
                    )
                } else {
                    MaxToolResult(
                        success = false,
                        output = "⚠️ No recent screenshot found in MediaStore.",
                        speechResponse = "I could not find any recent screenshots."
                    )
                }
            }
            "find" -> {
                val query = parameters["query"] as? String ?: ""
                val files = InshakeFileManager.findFiles(ctx, query = query, limit = 5)
                val summary = if (files.isNotEmpty()) {
                    "📂 **Discovered Files**:\n" + files.joinToString("\n") { "• ${it.displayName} (${it.formattedSize})" }
                } else {
                    "No files found matching \"$query\"."
                }
                MaxToolResult(
                    success = files.isNotEmpty(),
                    output = summary,
                    speechResponse = "Found ${files.size} files matching your request."
                )
            }
            else -> {
                MaxToolResult(
                    success = false,
                    output = "Unsupported file action: $action",
                    speechResponse = "Unsupported file action."
                )
            }
        }
    }
}

/**
 * Tool: device_settings_control
 * Controls brightness, DND scheduling, battery saver, auto-rotate, hotspot, Wi-Fi, Bluetooth, and volume.
 * Where direct OS change is blocked on modern Android, opens the exact settings page and provides spoken guidance.
 */
class MaxDeviceSettingsControlTool(
    private val phoneController: PhoneSystemController
) : MaxTool {
    override val name: String = "device_settings_control"
    override val description: String =
        "Controls Android system settings: brightness, DND scheduling, battery saver, auto-rotate, hotspot, Wi-Fi, Bluetooth, torch, and volume."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("setting", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf(
                        "brightness", "dnd", "battery_saver", "auto_rotate",
                        "hotspot", "wifi", "bluetooth", "torch", "volume"
                    )))
                    put("description", "Setting parameter to inspect or modify.")
                })
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "Action to perform: 'set', 'toggle', 'increase', 'decrease', 'open_settings'.")
                })
                put("value", JSONObject().apply {
                    put("type", "string")
                    put("description", "Value (e.g. '80%', 'on', 'off', 'silent').")
                })
            })
            put("required", JSONArray(listOf("setting")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val setting = (parameters["setting"] as? String ?: "brightness").lowercase().trim()
        val action = (parameters["action"] as? String ?: "toggle").lowercase().trim()
        val valueStr = parameters["value"] as? String
        val ctx = context.context

        when (setting) {
            "brightness" -> {
                val hasWriteSettings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.System.canWrite(ctx)
                } else true

                if (hasWriteSettings) {
                    val percent = valueStr?.replace("%", "")?.toIntOrNull() ?: 70
                    val brightnessValue = ((percent.coerceIn(0, 100) / 100f) * 255).toInt()
                    try {
                        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, brightnessValue)
                        MaxToolResult(
                            success = true,
                            output = "☀️ Screen brightness set to $percent%.",
                            speechResponse = "Brightness set to $percent percent.",
                            actionTag = "BRIGHTNESS_CHANGED"
                        )
                    } catch (e: Exception) {
                        openSettingPage(ctx, Settings.ACTION_DISPLAY_SETTINGS)
                        MaxToolResult(
                            success = true,
                            output = "Opened Display Settings. Adjust brightness slider to your preference.",
                            speechResponse = "Opened display settings. You can adjust the brightness here.",
                            actionTag = "OPEN_SETTINGS"
                        )
                    }
                } else {
                    openSettingPage(ctx, Settings.ACTION_DISPLAY_SETTINGS)
                    MaxToolResult(
                        success = true,
                        output = "Opened Display Settings. Adjust brightness to desired level.",
                        speechResponse = "I have opened display settings for you.",
                        actionTag = "OPEN_SETTINGS"
                    )
                }
            }

            "dnd", "do_not_disturb" -> {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val hasDndAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    nm?.isNotificationPolicyAccessGranted == true
                } else true

                if (hasDndAccess && nm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val enable = action.contains("on") || action.contains("enable") || valueStr?.contains("on") == true
                    nm.setInterruptionFilter(if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
                    MaxToolResult(
                        success = true,
                        output = "🔕 Do Not Disturb mode ${if (enable) "ENABLED" else "DISABLED"}.",
                        speechResponse = "Do Not Disturb turned ${if (enable) "on" else "off"}.",
                        actionTag = "DND_TOGGLED"
                    )
                } else {
                    openSettingPage(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    MaxToolResult(
                        success = true,
                        output = "Opened Do Not Disturb Settings.",
                        speechResponse = "Opened Do Not Disturb settings.",
                        actionTag = "OPEN_SETTINGS"
                    )
                }
            }

            "battery_saver" -> {
                val (pct, charging) = phoneController.getBatteryInfo()
                openSettingPage(ctx, Settings.ACTION_BATTERY_SAVER_SETTINGS)
                MaxToolResult(
                    success = true,
                    output = "🔋 Battery is at $pct% (${if (charging) "Charging" else "On battery"}). Opened Battery Saver settings.",
                    speechResponse = "Battery is at $pct percent. I have opened battery saver settings.",
                    actionTag = "OPEN_BATTERY_SAVER"
                )
            }

            "auto_rotate" -> {
                val hasWrite = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.System.canWrite(ctx) else true
                if (hasWrite) {
                    val current = Settings.System.getInt(ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
                    val newTarget = if (current == 1) 0 else 1
                    Settings.System.putInt(ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, newTarget)
                    val state = if (newTarget == 1) "ON" else "OFF"
                    MaxToolResult(
                        success = true,
                        output = "🔄 Auto-rotate turned $state.",
                        speechResponse = "Auto rotate turned $state.",
                        actionTag = "AUTO_ROTATE_TOGGLED"
                    )
                } else {
                    openSettingPage(ctx, Settings.ACTION_DISPLAY_SETTINGS)
                    MaxToolResult(
                        success = true,
                        output = "Opened Display Settings to toggle auto-rotation.",
                        speechResponse = "Opened display settings for auto-rotate.",
                        actionTag = "OPEN_SETTINGS"
                    )
                }
            }

            "hotspot" -> {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    setClassName("com.android.settings", "com.android.settings.TetherSettings")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    ctx.startActivity(intent)
                } catch (e: Exception) {
                    openSettingPage(ctx, Settings.ACTION_WIRELESS_SETTINGS)
                }
                MaxToolResult(
                    success = true,
                    output = "📶 Direct hotspot activation is restricted by Android OS for third-party apps. Opened Portable Hotspot settings.",
                    speechResponse = "Android requires manual confirmation for hotspot. I have opened hotspot settings for you.",
                    actionTag = "OPEN_HOTSPOT"
                )
            }

            "torch" -> {
                val enable = action.contains("on") || valueStr?.contains("on") == true
                phoneController.toggleFlashlight(enable)
                MaxToolResult(
                    success = true,
                    output = "🔦 Flashlight turned ${if (enable) "ON" else "OFF"}.",
                    speechResponse = "Flashlight turned ${if (enable) "on" else "off"}."
                )
            }

            "volume" -> {
                val pct = valueStr?.replace("%", "")?.toIntOrNull() ?: 60
                phoneController.setVolumeLevel(pct)
                MaxToolResult(
                    success = true,
                    output = "🔊 Volume set to $pct%.",
                    speechResponse = "Volume adjusted to $pct percent."
                )
            }

            else -> {
                openSettingPage(ctx, Settings.ACTION_SETTINGS)
                MaxToolResult(
                    success = true,
                    output = "Opened Android System Settings.",
                    speechResponse = "Opened phone settings."
                )
            }
        }
    }

    private fun openSettingPage(context: Context, action: String) {
        try {
            val intent = Intent(action).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
        }
    }
}
