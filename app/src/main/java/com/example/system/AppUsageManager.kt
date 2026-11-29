package com.example.system

import android.app.AppOpsManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Data structure representing an active App Block or Focus Mode rule.
 */
data class BlockedAppRule(
    val appName: String,
    val packageName: String,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long,
    val durationMinutes: Long,
    val isFocusMode: Boolean = false,
    val reason: String = "Digital Wellbeing Focus"
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() >= endTime

    val remainingMinutes: Long
        get() = ((endTime - System.currentTimeMillis()).coerceAtLeast(0) / (60 * 1000L)) + 1
}

/**
 * Per-app screen time usage statistics.
 */
data class AppUsageStatItem(
    val packageName: String,
    val appName: String,
    val totalTimeInForegroundMs: Long,
    val lastTimeUsed: Long
) {
    val formattedDuration: String
        get() {
            val totalMinutes = totalTimeInForegroundMs / (1000 * 60)
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            return if (hours > 0) {
                "${hours}h ${minutes}m"
            } else {
                "${minutes}m"
            }
        }
}

/**
 * Aggregated screen time report.
 */
data class ScreenTimeReport(
    val period: String,
    val totalTimeMs: Long,
    val formattedTotalTime: String,
    val topApps: List<AppUsageStatItem>,
    val speechSummaryEn: String,
    val speechSummaryHi: String
)

/**
 * AppUsageManager: Handles UsageStats aggregation, screen time analytics,
 * app blocking timers, focus mode allowlists, and deep interstitials.
 */
object AppUsageManager {

    private const val TAG = "AppUsageManager"
    private const val PREFS_NAME = "inshake_app_usage_prefs"
    private const val KEY_BLOCKED_RULES = "blocked_app_rules_json"
    private const val KEY_FOCUS_MODE_ACTIVE = "focus_mode_active"
    private const val KEY_FOCUS_MODE_END = "focus_mode_end"
    private const val KEY_FOCUS_ALLOWED_APPS = "focus_mode_allowed_apps"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    private val _activeBlockedRules = MutableStateFlow<List<BlockedAppRule>>(emptyList())
    val activeBlockedRules: StateFlow<List<BlockedAppRule>> = _activeBlockedRules.asStateFlow()

    private val _isFocusModeActive = MutableStateFlow(false)
    val isFocusModeActive: StateFlow<Boolean> = _isFocusModeActive.asStateFlow()

    private val _allowedFocusApps = MutableStateFlow<Set<String>>(emptySet())
    val allowedFocusApps: StateFlow<Set<String>> = _allowedFocusApps.asStateFlow()

    fun initialize(context: Context) {
        appContext = context.applicationContext
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadSavedRules()
    }

    /**
     * Checks if PACKAGE_USAGE_STATS permission has been granted via Settings.
     */
    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * Launches the system Usage Access Settings screen.
     */
    fun openUsageAccessSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open usage access settings: ${e.message}")
        }
    }

    /**
     * Blocks a specific application for a given duration in minutes.
     */
    fun blockApp(
        context: Context,
        appNameOrPkg: String,
        durationMinutes: Long
    ): Pair<Boolean, String> {
        val resolvedPkg = resolvePackageName(context, appNameOrPkg)
        val friendlyName = resolveFriendlyAppName(context, resolvedPkg, appNameOrPkg)

        val duration = if (durationMinutes <= 0) 60L else durationMinutes
        val now = System.currentTimeMillis()
        val endTime = now + (duration * 60 * 1000L)

        val newRule = BlockedAppRule(
            appName = friendlyName,
            packageName = resolvedPkg,
            startTime = now,
            endTime = endTime,
            durationMinutes = duration,
            isFocusMode = false
        )

        val currentList = _activeBlockedRules.value.filter { it.packageName != resolvedPkg && !it.isExpired }.toMutableList()
        currentList.add(newRule)
        _activeBlockedRules.value = currentList
        saveRules()

        val hours = duration / 60
        val mins = duration % 60
        val timeString = if (hours > 0 && mins > 0) "${hours}h ${mins}m" else if (hours > 0) "${hours}h" else "${mins}m"

        BackgroundActivityLogManager.logActivity(
            title = "🛑 App Blocked: $friendlyName",
            description = "Blocked for $timeString until ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(endTime))}",
            category = "SYSTEM",
            appSource = friendlyName
        )

        return Pair(true, "$friendlyName has been blocked for $timeString.")
    }

    /**
     * Unblocks a specific application immediately without friction.
     */
    fun unblockApp(
        context: Context,
        appNameOrPkg: String
    ): Pair<Boolean, String> {
        val resolvedPkg = resolvePackageName(context, appNameOrPkg)
        val friendlyName = resolveFriendlyAppName(context, resolvedPkg, appNameOrPkg)

        val currentList = _activeBlockedRules.value.filter {
            it.packageName != resolvedPkg &&
            !it.appName.equals(appNameOrPkg, ignoreCase = true)
        }
        _activeBlockedRules.value = currentList
        saveRules()

        BackgroundActivityLogManager.logActivity(
            title = "✅ App Unblocked: $friendlyName",
            description = "Restored full access on user command.",
            category = "SYSTEM",
            appSource = friendlyName
        )

        return Pair(true, "$friendlyName unblock kar diya gaya hai. You can now use it freely.")
    }

    /**
     * Starts full focus mode: blocks all non-essential apps except allowlist.
     */
    fun startFocusMode(
        context: Context,
        durationMinutes: Long,
        allowedApps: List<String> = emptyList()
    ): Pair<Boolean, String> {
        val duration = if (durationMinutes <= 0) 60L else durationMinutes
        val now = System.currentTimeMillis()
        val endTime = now + (duration * 60 * 1000L)

        // Standard default allowed apps: Phone, Messages, Settings, INSHAKE
        val essentialPackages = setOf(
            context.packageName,
            "com.google.android.dialer",
            "com.android.dialer",
            "com.samsung.android.dialer",
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.android.settings",
            "com.google.android.googlequicksearchbox"
        ).toMutableSet()

        // Resolve custom allowed apps
        allowedApps.forEach { app ->
            val pkg = resolvePackageName(context, app)
            if (pkg.isNotBlank()) essentialPackages.add(pkg)
        }

        _isFocusModeActive.value = true
        _allowedFocusApps.value = essentialPackages

        prefs?.edit()
            ?.putBoolean(KEY_FOCUS_MODE_ACTIVE, true)
            ?.putLong(KEY_FOCUS_MODE_END, endTime)
            ?.putStringSet(KEY_FOCUS_ALLOWED_APPS, essentialPackages)
            ?.apply()

        val hours = duration / 60
        val mins = duration % 60
        val timeString = if (hours > 0 && mins > 0) "${hours} hours and ${mins} minutes" else if (hours > 0) "$hours hours" else "$mins minutes"

        BackgroundActivityLogManager.logActivity(
            title = "🎯 Focus Mode Activated",
            description = "All distracting apps blocked for $timeString.",
            category = "SYSTEM",
            appSource = "INSHAKE Focus"
        )

        return Pair(true, "Focus mode activated for $timeString. All distracting apps are now paused.")
    }

    /**
     * Stops focus mode immediately.
     */
    fun stopFocusMode(): Pair<Boolean, String> {
        _isFocusModeActive.value = false
        _allowedFocusApps.value = emptySet()

        prefs?.edit()
            ?.putBoolean(KEY_FOCUS_MODE_ACTIVE, false)
            ?.remove(KEY_FOCUS_MODE_END)
            ?.remove(KEY_FOCUS_ALLOWED_APPS)
            ?.apply()

        BackgroundActivityLogManager.logActivity(
            title = "🎯 Focus Mode Deactivated",
            description = "Standard device operations restored.",
            category = "SYSTEM",
            appSource = "INSHAKE Focus"
        )

        return Pair(true, "Focus mode turned off. All apps are unblocked.")
    }

    /**
     * Checks whether an opened package is currently blocked or prevented under focus mode.
     */
    fun isAppBlocked(context: Context, packageName: String): Pair<Boolean, BlockedAppRule?> {
        if (packageName.isBlank() || packageName == context.packageName) return Pair(false, null)

        // 1. Check direct app block rule
        cleanExpiredRules()
        val directRule = _activeBlockedRules.value.firstOrNull { it.packageName == packageName && !it.isExpired }
        if (directRule != null) {
            return Pair(true, directRule)
        }

        // 2. Check focus mode
        if (_isFocusModeActive.value) {
            val endTime = prefs?.getLong(KEY_FOCUS_MODE_END, 0L) ?: 0L
            if (System.currentTimeMillis() >= endTime) {
                stopFocusMode()
                return Pair(false, null)
            }

            val allowed = _allowedFocusApps.value
            if (!allowed.contains(packageName)) {
                val appName = resolveFriendlyAppName(context, packageName, packageName)
                val remainingMins = ((endTime - System.currentTimeMillis()).coerceAtLeast(0) / 60000L) + 1
                val focusRule = BlockedAppRule(
                    appName = appName,
                    packageName = packageName,
                    endTime = endTime,
                    durationMinutes = remainingMins,
                    isFocusMode = true,
                    reason = "Focus Mode Active"
                )
                return Pair(true, focusRule)
            }
        }

        return Pair(false, null)
    }

    /**
     * Computes screen time report for today or specified period.
     */
    fun getScreenTimeReport(context: Context, period: String = "today"): ScreenTimeReport {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        if (usageStatsManager == null || !hasUsageStatsPermission(context)) {
            val noteEn = "Screen time access requires Usage Access permission in Android Settings."
            val noteHi = "Screen time dekhne ke liye Usage Access permission enable karein."
            return ScreenTimeReport(
                period = period,
                totalTimeMs = 0L,
                formattedTotalTime = "0m (Permission Required)",
                topApps = emptyList(),
                speechSummaryEn = noteEn,
                speechSummaryHi = noteHi
            )
        }

        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis

        val usageStatsList: List<UsageStats> = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        ) ?: emptyList()

        val packageManager = context.packageManager
        val aggregated = mutableMapOf<String, Long>()
        val lastUsedMap = mutableMapOf<String, Long>()

        for (stat in usageStatsList) {
            val current = aggregated.getOrDefault(stat.packageName, 0L)
            aggregated[stat.packageName] = current + stat.totalTimeInForeground
            val last = lastUsedMap.getOrDefault(stat.packageName, 0L)
            if (stat.lastTimeUsed > last) {
                lastUsedMap[stat.packageName] = stat.lastTimeUsed
            }
        }

        // Filter out system launchers and 0-minute usages
        val items = aggregated.filter { it.value > 60 * 1000L } // More than 1 minute
            .map { (pkg, timeMs) ->
                val appName = try {
                    val appInfo = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(appInfo).toString()
                } catch (e: Exception) {
                    pkg.substringAfterLast('.')
                }
                AppUsageStatItem(
                    packageName = pkg,
                    appName = appName,
                    totalTimeInForegroundMs = timeMs,
                    lastTimeUsed = lastUsedMap[pkg] ?: 0L
                )
            }
            .sortedByDescending { it.totalTimeInForegroundMs }

        val totalMs = items.sumOf { it.totalTimeInForegroundMs }
        val totalMinutes = totalMs / (1000 * 60)
        val totalHours = totalMinutes / 60
        val remMins = totalMinutes % 60

        val formattedTotal = if (totalHours > 0) "${totalHours}h ${remMins}m" else "${remMins}m"

        val top3 = items.take(3)
        val topAppsSummary = top3.joinToString(", ") { "${it.appName} (${it.formattedDuration})" }

        val speechEn = if (items.isEmpty()) {
            "You haven't used your phone much today, total screen time is under a few minutes."
        } else {
            "Today your total screen time is $formattedTotal. Top apps used: $topAppsSummary."
        }

        val speechHi = if (items.isEmpty()) {
            "Aaj aapka phone usage bahut kam raha hai."
        } else {
            "Aaj aapne total $formattedTotal phone use kiya hai. Sabse zyada $topAppsSummary par time spend kiya."
        }

        return ScreenTimeReport(
            period = period,
            totalTimeMs = totalMs,
            formattedTotalTime = formattedTotal,
            topApps = items.take(10),
            speechSummaryEn = speechEn,
            speechSummaryHi = speechHi
        )
    }

    // Helper functions for app and package resolution
    fun resolvePackageName(context: Context, appQuery: String): String {
        val q = appQuery.lowercase().trim()
        val knownMap = mapOf(
            "instagram" to "com.instagram.android",
            "insta" to "com.instagram.android",
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "yt" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "browser" to "com.android.chrome",
            "facebook" to "com.facebook.katana",
            "fb" to "com.facebook.katana",
            "snapchat" to "com.snapchat.android",
            "snap" to "com.snapchat.android",
            "telegram" to "org.telegram.messenger",
            "twitter" to "com.twitter.android",
            "x" to "com.twitter.android",
            "netflix" to "com.netflix.mediaclient",
            "spotify" to "com.spotify.music",
            "reddit" to "com.reddit.frontpage",
            "tiktok" to "com.zhiliaoapp.musically"
        )

        knownMap[q]?.let { return it }

        val pm = context.packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in installedApps) {
            val label = pm.getApplicationLabel(app).toString().lowercase()
            if (label == q || label.contains(q)) {
                return app.packageName
            }
        }

        return if (q.contains(".")) q else "com.$q.android"
    }

    private fun resolveFriendlyAppName(context: Context, packageName: String, fallback: String): String {
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            fallback.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
    }

    private fun cleanExpiredRules() {
        val now = System.currentTimeMillis()
        val cleaned = _activeBlockedRules.value.filter { it.endTime > now }
        if (cleaned.size != _activeBlockedRules.value.size) {
            _activeBlockedRules.value = cleaned
            saveRules()
        }
    }

    private fun saveRules() {
        val array = JSONArray()
        for (rule in _activeBlockedRules.value) {
            val obj = JSONObject().apply {
                put("appName", rule.appName)
                put("packageName", rule.packageName)
                put("startTime", rule.startTime)
                put("endTime", rule.endTime)
                put("durationMinutes", rule.durationMinutes)
                put("isFocusMode", rule.isFocusMode)
                put("reason", rule.reason)
            }
            array.put(obj)
        }
        prefs?.edit()?.putString(KEY_BLOCKED_RULES, array.toString())?.apply()
    }

    private fun loadSavedRules() {
        val jsonString = prefs?.getString(KEY_BLOCKED_RULES, null) ?: return
        try {
            val array = JSONArray(jsonString)
            val list = mutableListOf<BlockedAppRule>()
            val now = System.currentTimeMillis()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val endTime = obj.getLong("endTime")
                if (endTime > now) {
                    list.add(
                        BlockedAppRule(
                            appName = obj.getString("appName"),
                            packageName = obj.getString("packageName"),
                            startTime = obj.getLong("startTime"),
                            endTime = endTime,
                            durationMinutes = obj.getLong("durationMinutes"),
                            isFocusMode = obj.optBoolean("isFocusMode", false),
                            reason = obj.optString("reason", "Digital Wellbeing Focus")
                        )
                    )
                }
            }
            _activeBlockedRules.value = list

            val focusActive = prefs?.getBoolean(KEY_FOCUS_MODE_ACTIVE, false) ?: false
            val focusEnd = prefs?.getLong(KEY_FOCUS_MODE_END, 0L) ?: 0L
            if (focusActive && focusEnd > now) {
                _isFocusModeActive.value = true
                _allowedFocusApps.value = prefs?.getStringSet(KEY_FOCUS_ALLOWED_APPS, emptySet()) ?: emptySet()
            } else {
                _isFocusModeActive.value = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing saved blocked rules: ${e.message}")
        }
    }
}

/**
 * AppUsageControlTool: Universal AgentTool callable by Gemini and voice dispatch.
 */
class AppUsageControlTool(private val context: Context) : AgentTool {
    override val name: String = "app_usage_control"
    override val description: String =
        "Controls application usage, blocks distracting apps for specific durations, manages focus mode allowlists, and generates detailed screen time reports."
    override val parameterSchema: String =
        """{"action": "String ('block_app' | 'unblock_app' | 'start_focus_mode' | 'stop_focus_mode' | 'get_screen_time_report')", "app_name": "String (optional)", "duration_minutes": "Long (optional)", "allowed_apps": "Array of Strings (optional)", "period": "String ('today' | 'weekly')"}"""

    init {
        AppUsageManager.initialize(context)
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val action = (parameters["action"] as? String ?: "").lowercase().trim()
        val appName = (parameters["app_name"] as? String ?: parameters["appName"] as? String ?: "").trim()
        val durationMinutes = when (val d = parameters["duration_minutes"] ?: parameters["duration"]) {
            is Number -> d.toLong()
            is String -> d.filter { it.isDigit() }.toLongOrNull() ?: 60L
            else -> 60L
        }
        val period = (parameters["period"] as? String ?: "today").trim()

        return when (action) {
            "block_app" -> {
                if (appName.isBlank()) {
                    ToolExecutionResult(false, "Please specify the app you want to block (e.g., 'Instagram').")
                } else {
                    val (success, message) = AppUsageManager.blockApp(context, appName, durationMinutes)
                    ToolExecutionResult(success, message, actionTag = "BLOCK_APP", metadata = mapOf("app" to appName, "duration" to durationMinutes))
                }
            }

            "unblock_app" -> {
                if (appName.isBlank()) {
                    ToolExecutionResult(false, "Please specify which app to unblock.")
                } else {
                    val (success, message) = AppUsageManager.unblockApp(context, appName)
                    ToolExecutionResult(success, message, actionTag = "UNBLOCK_APP", metadata = mapOf("app" to appName))
                }
            }

            "start_focus_mode" -> {
                @Suppress("UNCHECKED_CAST")
                val allowed = (parameters["allowed_apps"] as? List<String>) ?: emptyList()
                val (success, message) = AppUsageManager.startFocusMode(context, durationMinutes, allowed)
                ToolExecutionResult(success, message, actionTag = "START_FOCUS_MODE", metadata = mapOf("duration" to durationMinutes))
            }

            "stop_focus_mode" -> {
                val (success, message) = AppUsageManager.stopFocusMode()
                ToolExecutionResult(success, message, actionTag = "STOP_FOCUS_MODE")
            }

            "get_screen_time_report", "screen_time" -> {
                val report = AppUsageManager.getScreenTimeReport(context, period)
                val output = "${report.speechSummaryEn}\n\n• Total Time: ${report.formattedTotalTime}\n" +
                        report.topApps.take(5).joinToString("\n") { "  - ${it.appName}: ${it.formattedDuration}" }
                ToolExecutionResult(
                    success = true,
                    output = output,
                    actionTag = "SCREEN_TIME_REPORT",
                    metadata = mapOf("totalTimeMs" to report.totalTimeMs, "speechEn" to report.speechSummaryEn, "speechHi" to report.speechSummaryHi)
                )
            }

            else -> ToolExecutionResult(false, "Unknown app usage action: $action")
        }
    }
}
