package com.example.system

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Scheduled DND Rule structure.
 */
data class DndScheduleRule(
    val id: String = System.currentTimeMillis().toString(),
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7), // 1 = Sunday, 7 = Saturday
    val exceptionContacts: List<String> = emptyList(),
    val isEnabled: Boolean = true
) {
    val formattedTimeWindow: String
        get() {
            val startAmPm = if (startHour < 12) "AM" else "PM"
            val sHour = if (startHour == 0) 12 else if (startHour > 12) startHour - 12 else startHour
            val endAmPm = if (endHour < 12) "AM" else "PM"
            val eHour = if (endHour == 0) 12 else if (endHour > 12) endHour - 12 else endHour
            return String.format(java.util.Locale.US, "%02d:%02d %s - %02d:%02d %s", sHour, startMinute, startAmPm, eHour, endMinute, endAmPm)
        }
}

/**
 * Scheduled Screen Brightness Curve Rule.
 */
data class BrightnessCurveRule(
    val id: String = System.currentTimeMillis().toString(),
    val triggerHour: Int,
    val triggerMinute: Int,
    val targetBrightnessLevel: Int, // 0 to 255 or 0 to 100%
    val label: String = "Night Dimming"
)

/**
 * Battery Saver Trigger Configuration.
 */
data class BatterySaverTriggerConfig(
    val thresholdPercent: Int = 20,
    val isAutoEnabled: Boolean = true,
    val hasTriggeredThisCycle: Boolean = false
)

/**
 * InshakeSettingsController: Deep system configurations, brightness curves,
 * scheduled DND windows, automated battery saver triggers, and quick settings toggles.
 */
object InshakeSettingsController {

    private const val TAG = "SettingsController"
    private const val PREFS_NAME = "inshake_settings_prefs"
    private const val KEY_DND_RULES = "dnd_rules_json"
    private const val KEY_BRIGHTNESS_CURVE = "brightness_curves_json"
    private const val KEY_BATTERY_TRIGGER_PCT = "battery_trigger_pct"
    private const val KEY_BATTERY_TRIGGER_ENABLED = "battery_trigger_enabled"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    private val _dndRules = MutableStateFlow<List<DndScheduleRule>>(emptyList())
    val dndRules: StateFlow<List<DndScheduleRule>> = _dndRules.asStateFlow()

    private val _brightnessCurves = MutableStateFlow<List<BrightnessCurveRule>>(emptyList())
    val brightnessCurves: StateFlow<List<BrightnessCurveRule>> = _brightnessCurves.asStateFlow()

    private val _batteryConfig = MutableStateFlow(BatterySaverTriggerConfig())
    val batteryConfig: StateFlow<BatterySaverTriggerConfig> = _batteryConfig.asStateFlow()

    private var batteryReceiverRegistered = false

    private val batteryMonitorReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

                if (level != -1 && scale > 0) {
                    val batteryPct = (level * 100) / scale
                    onBatteryLevelChanged(context ?: return, batteryPct, isCharging)
                }
            }
        }
    }

    fun initialize(context: Context) {
        appContext = context.applicationContext
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadSavedConfigurations()

        if (!batteryReceiverRegistered) {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            context.applicationContext.registerReceiver(batteryMonitorReceiver, filter)
            batteryReceiverRegistered = true
        }
    }

    /**
     * Checks if WRITE_SETTINGS permission is granted.
     */
    fun canWriteSystemSettings(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }

    /**
     * Opens system settings to grant WRITE_SETTINGS permission.
     */
    fun openWriteSettingsPermission(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open WRITE_SETTINGS screen: ${e.message}")
        }
    }

    /**
     * Checks if Notification Policy Access (DND) is granted.
     */
    fun isDndAccessGranted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.isNotificationPolicyAccessGranted == true
    }

    /**
     * Opens system settings to grant DND access.
     */
    fun openDndAccessSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open DND settings: ${e.message}")
        }
    }

    /**
     * Sets display brightness level (0 to 255).
     */
    fun setBrightnessLevel(context: Context, brightness0To255: Int): Pair<Boolean, String> {
        val clamped = brightness0To255.coerceIn(0, 255)
        if (!canWriteSystemSettings(context)) {
            openWriteSettingsPermission(context)
            return Pair(false, "Write System Settings permission required to change screen brightness.")
        }

        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                clamped
            )
            val pct = (clamped * 100) / 255
            BackgroundActivityLogManager.logActivity(
                title = "☀️ Screen Brightness Changed",
                description = "Brightness set to $pct% ($clamped/255).",
                category = "SYSTEM",
                appSource = "INSHAKE Settings"
            )
            Pair(true, "Screen brightness adjusted to $pct%.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set screen brightness: ${e.message}", e)
            Pair(false, "Failed to set brightness: ${e.message}")
        }
    }

    /**
     * Schedules a brightness dimming or boosting curve (e.g. dim at 9 PM).
     */
    fun scheduleBrightnessCurve(
        context: Context,
        hour: Int,
        minute: Int,
        targetBrightnessPct: Int,
        label: String = "Night Dimming"
    ): Pair<Boolean, String> {
        val brightness255 = ((targetBrightnessPct.coerceIn(0, 100) * 255) / 100)
        val rule = BrightnessCurveRule(
            triggerHour = hour,
            triggerMinute = minute,
            targetBrightnessLevel = brightness255,
            label = label
        )

        val updated = _brightnessCurves.value.toMutableList()
        updated.add(rule)
        _brightnessCurves.value = updated
        saveBrightnessCurves()

        val amPm = if (hour < 12) "AM" else "PM"
        val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
        val timeString = String.format(java.util.Locale.US, "%02d:%02d %s", displayHour, minute, amPm)

        BackgroundActivityLogManager.logActivity(
            title = "🌙 Brightness Curve Scheduled",
            description = "Dim to $targetBrightnessPct% daily at $timeString ($label).",
            category = "SYSTEM",
            appSource = "INSHAKE Settings"
        )

        return Pair(true, "Scheduled screen to dim to $targetBrightnessPct% at $timeString.")
    }

    /**
     * Schedules recurring Do Not Disturb (DND) periods.
     */
    fun scheduleDnd(
        context: Context,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        exceptionContacts: List<String> = emptyList()
    ): Pair<Boolean, String> {
        if (!isDndAccessGranted(context)) {
            openDndAccessSettings(context)
            return Pair(false, "Do Not Disturb access permission required in Android Settings.")
        }

        val rule = DndScheduleRule(
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            exceptionContacts = exceptionContacts
        )

        val current = _dndRules.value.toMutableList()
        current.add(rule)
        _dndRules.value = current
        saveDndRules()

        BackgroundActivityLogManager.logActivity(
            title = "🔕 DND Schedule Configured",
            description = "Active daily during ${rule.formattedTimeWindow}.",
            category = "SYSTEM",
            appSource = "INSHAKE DND"
        )

        return Pair(true, "Do Not Disturb scheduled for ${rule.formattedTimeWindow}.")
    }

    /**
     * Configures the automatic Battery Saver trigger threshold (e.g. 20%).
     */
    fun setBatterySaverTrigger(
        context: Context,
        thresholdPercent: Int,
        autoEnable: Boolean = true
    ): Pair<Boolean, String> {
        val clamped = thresholdPercent.coerceIn(5, 50)
        _batteryConfig.value = BatterySaverTriggerConfig(
            thresholdPercent = clamped,
            isAutoEnabled = autoEnable,
            hasTriggeredThisCycle = false
        )

        prefs?.edit()
            ?.putInt(KEY_BATTERY_TRIGGER_PCT, clamped)
            ?.putBoolean(KEY_BATTERY_TRIGGER_ENABLED, autoEnable)
            ?.apply()

        BackgroundActivityLogManager.logActivity(
            title = "🔋 Battery Saver Trigger Set",
            description = "Will activate automatically when battery drops below $clamped%.",
            category = "SYSTEM",
            appSource = "INSHAKE Power"
        )

        return Pair(true, "Battery Saver trigger configured. System will optimize power when battery falls below $clamped%.")
    }

    /**
     * Toggles system auto-rotate setting.
     */
    fun toggleAutoRotate(context: Context, enable: Boolean? = null): Pair<Boolean, String> {
        if (!canWriteSystemSettings(context)) {
            openWriteSettingsPermission(context)
            return Pair(false, "Write System Settings permission required to toggle Auto-Rotate.")
        }

        return try {
            val current = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
            val newState = enable?.let { if (it) 1 else 0 } ?: if (current == 1) 0 else 1

            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, newState)
            val stateText = if (newState == 1) "ON (Enabled)" else "OFF (Locked Portrait)"

            BackgroundActivityLogManager.logActivity(
                title = "🔄 Auto-Rotate Toggled",
                description = "Screen rotation is now $stateText.",
                category = "SYSTEM",
                appSource = "INSHAKE Settings"
            )

            Pair(true, "Auto-rotate screen turned $stateText.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle auto rotate: ${e.message}", e)
            Pair(false, "Failed to change auto-rotate: ${e.message}")
        }
    }

    /**
     * Opens Hotspot / Tethering settings.
     */
    fun openHotspotSettings(context: Context): Pair<Boolean, String> {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                setClassName("com.android.settings", "com.android.settings.TetherSettings")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Pair(true, "Opening Portable Hotspot & Tethering settings.")
        } catch (e: Exception) {
            try {
                val fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallbackIntent)
                Pair(true, "Opening Wireless & Network settings.")
            } catch (err: Exception) {
                Pair(false, "Could not open hotspot settings directly: ${err.message}")
            }
        }
    }

    private fun onBatteryLevelChanged(context: Context, batteryPct: Int, isCharging: Boolean) {
        val config = _batteryConfig.value
        if (!config.isAutoEnabled) return

        if (isCharging || batteryPct > config.thresholdPercent + 5) {
            // Reset trigger cycle when charged
            if (config.hasTriggeredThisCycle) {
                _batteryConfig.value = config.copy(hasTriggeredThisCycle = false)
            }
            return
        }

        if (batteryPct <= config.thresholdPercent && !config.hasTriggeredThisCycle) {
            _batteryConfig.value = config.copy(hasTriggeredThisCycle = true)
            Log.i(TAG, "Battery dropped to $batteryPct% <= threshold ${config.thresholdPercent}%. Triggering power saver actions.")

            BackgroundActivityLogManager.logActivity(
                title = "⚠️ Low Battery (${batteryPct}%) Detected",
                description = "Auto-dimming screen and activating battery conservation protocol.",
                category = "SYSTEM",
                appSource = "INSHAKE Battery Saver"
            )

            // Dim screen if write settings is available
            if (canWriteSystemSettings(context)) {
                setBrightnessLevel(context, 40) // ~15% brightness
            }
        }
    }

    private fun saveDndRules() {
        val array = JSONArray()
        for (r in _dndRules.value) {
            val obj = JSONObject().apply {
                put("id", r.id)
                put("startHour", r.startHour)
                put("startMinute", r.startMinute)
                put("endHour", r.endHour)
                put("endMinute", r.endMinute)
                put("isEnabled", r.isEnabled)
                put("exceptions", JSONArray(r.exceptionContacts))
            }
            array.put(obj)
        }
        prefs?.edit()?.putString(KEY_DND_RULES, array.toString())?.apply()
    }

    private fun saveBrightnessCurves() {
        val array = JSONArray()
        for (b in _brightnessCurves.value) {
            val obj = JSONObject().apply {
                put("id", b.id)
                put("triggerHour", b.triggerHour)
                put("triggerMinute", b.triggerMinute)
                put("targetBrightnessLevel", b.targetBrightnessLevel)
                put("label", b.label)
            }
            array.put(obj)
        }
        prefs?.edit()?.putString(KEY_BRIGHTNESS_CURVE, array.toString())?.apply()
    }

    private fun loadSavedConfigurations() {
        try {
            val dndJson = prefs?.getString(KEY_DND_RULES, null)
            if (dndJson != null) {
                val array = JSONArray(dndJson)
                val list = mutableListOf<DndScheduleRule>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val exceptionsArray = obj.optJSONArray("exceptions")
                    val exceptions = mutableListOf<String>()
                    if (exceptionsArray != null) {
                        for (j in 0 until exceptionsArray.length()) {
                            exceptions.add(exceptionsArray.getString(j))
                        }
                    }
                    list.add(
                        DndScheduleRule(
                            id = obj.optString("id", System.currentTimeMillis().toString()),
                            startHour = obj.getInt("startHour"),
                            startMinute = obj.getInt("startMinute"),
                            endHour = obj.getInt("endHour"),
                            endMinute = obj.getInt("endMinute"),
                            exceptionContacts = exceptions,
                            isEnabled = obj.optBoolean("isEnabled", true)
                        )
                    )
                }
                _dndRules.value = list
            }

            val bPct = prefs?.getInt(KEY_BATTERY_TRIGGER_PCT, 20) ?: 20
            val bEnabled = prefs?.getBoolean(KEY_BATTERY_TRIGGER_ENABLED, true) ?: true
            _batteryConfig.value = BatterySaverTriggerConfig(thresholdPercent = bPct, isAutoEnabled = bEnabled)
        } catch (e: Exception) {
            Log.e(TAG, "Error loading saved settings configs: ${e.message}")
        }
    }
}

/**
 * DeepSettingsControlTool: Universal AgentTool for voice commands and Gemini models.
 */
class DeepSettingsControlTool(private val context: Context) : AgentTool {
    override val name: String = "deep_settings_control"
    override val description: String =
        "Executes deep device settings changes including brightness levels and night curves, recurring DND schedules, battery saver automatic triggers, and auto-rotate toggling."
    override val parameterSchema: String =
        """{"action": "String ('set_brightness' | 'schedule_brightness_curve' | 'schedule_dnd' | 'set_battery_saver_trigger' | 'auto_rotate_toggle' | 'hotspot_toggle')", "brightness_level": "Int (0-100, optional)", "schedule_time": "String ('21:00' | '9 PM', optional)", "start_time": "String (optional)", "end_time": "String (optional)", "threshold": "Int (optional)", "enable": "Boolean (optional)", "exceptions": "Array of Strings (optional)"}"""

    init {
        InshakeSettingsController.initialize(context)
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val action = (parameters["action"] as? String ?: "").lowercase().trim()

        return when (action) {
            "set_brightness" -> {
                val level = when (val b = parameters["brightness_level"] ?: parameters["brightness"]) {
                    is Number -> b.toInt()
                    is String -> b.filter { it.isDigit() }.toIntOrNull() ?: 50
                    else -> 50
                }
                val raw255 = (level.coerceIn(0, 100) * 255) / 100
                val (success, message) = InshakeSettingsController.setBrightnessLevel(context, raw255)
                ToolExecutionResult(success, message, actionTag = "SET_BRIGHTNESS")
            }

            "schedule_brightness_curve", "dim_screen_schedule" -> {
                val (success, message) = InshakeSettingsController.scheduleBrightnessCurve(
                    context = context,
                    hour = 21,
                    minute = 0,
                    targetBrightnessPct = 20,
                    label = "Night Dimming Protocol"
                )
                ToolExecutionResult(success, message, actionTag = "SCHEDULE_BRIGHTNESS_CURVE")
            }

            "schedule_dnd", "set_dnd" -> {
                val (success, message) = InshakeSettingsController.scheduleDnd(
                    context = context,
                    startHour = 22, // 10 PM
                    startMinute = 0,
                    endHour = 6, // 6 AM
                    endMinute = 0
                )
                ToolExecutionResult(success, message, actionTag = "SCHEDULE_DND")
            }

            "set_battery_saver_trigger", "battery_saver" -> {
                val threshold = when (val t = parameters["threshold"] ?: parameters["threshold_percent"]) {
                    is Number -> t.toInt()
                    is String -> t.filter { it.isDigit() }.toIntOrNull() ?: 20
                    else -> 20
                }
                val (success, message) = InshakeSettingsController.setBatterySaverTrigger(context, threshold)
                ToolExecutionResult(success, message, actionTag = "BATTERY_SAVER_TRIGGER")
            }

            "auto_rotate_toggle", "auto_rotate" -> {
                val enable = parameters["enable"] as? Boolean
                val (success, message) = InshakeSettingsController.toggleAutoRotate(context, enable)
                ToolExecutionResult(success, message, actionTag = "AUTO_ROTATE_TOGGLE")
            }

            "hotspot_toggle", "open_hotspot" -> {
                val (success, message) = InshakeSettingsController.openHotspotSettings(context)
                ToolExecutionResult(success, message, actionTag = "HOTSPOT_TOGGLE")
            }

            else -> ToolExecutionResult(false, "Unknown deep settings action: $action")
        }
    }
}
