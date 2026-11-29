package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.util.Log
import com.example.data.local.ReminderAlarmDao
import com.example.data.model.ReminderAlarmItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.regex.Pattern

/**
 * Result data class returned by AlarmTool execution.
 */
data class AlarmToolResult(
    val success: Boolean,
    val message: String,
    val hour: Int? = null,
    val minute: Int? = null,
    val label: String? = null,
    val formattedTime: String? = null,
    val alarmId: Long? = null,
    val triggerTimestamp: Long? = null,
    val actionTag: String = "SET_ALARM"
)

/**
 * Universal interface for all AI Agent Tools.
 */
interface AgentTool {
    val name: String
    val description: String
    val parameterSchema: String
    fun getClaudeToolSchema(): org.json.JSONObject? = ClaudeToolSchemas.getToolByName(name)
    suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult
}

/**
 * Result returned by an AgentTool execution.
 */
data class ToolExecutionResult(
    val success: Boolean,
    val output: String,
    val actionTag: String? = null,
    val metadata: Map<String, Any?> = emptyMap()
)

/**
 * AgentToolRegistry: Central registry of available capabilities and tools for the AI Agent.
 */
object AgentToolRegistry {
    private val registeredTools = mutableMapOf<String, AgentTool>()

    fun registerTool(tool: AgentTool) {
        registeredTools[tool.name.lowercase()] = tool
        Log.d("AgentToolRegistry", "Registered agent tool: ${tool.name}")
    }

    fun getTool(name: String): AgentTool? = registeredTools[name.lowercase()]

    fun getAllTools(): List<AgentTool> = registeredTools.values.toList()

    fun getClaudeToolsJsonArray(): org.json.JSONArray = ClaudeToolSchemas.getAllClaudeTools()

    fun getClaudeToolsJsonString(): String = ClaudeToolSchemas.getToolsJsonString()

    suspend fun executeToolCall(toolName: String, parameters: Map<String, Any?>): ToolExecutionResult {
        val tool = getTool(toolName)
            ?: return ToolExecutionResult(false, "Tool '$toolName' is not registered in AgentToolRegistry.")
        return tool.execute(parameters)
    }

    fun getToolDescriptionsForPrompt(): String {
        return buildString {
            append("AVAILABLE AGENT TOOLS & HARDWARE CONTROLLERS:\n")
            registeredTools.values.forEach { tool ->
                append("• ${tool.name}: ${tool.description}\n  Schema: ${tool.parameterSchema}\n")
            }
            append("\nCLAUDE / FUNCTION CALLING TOOL SCHEMA (JSON):\n")
            append(ClaudeToolSchemas.getToolsJsonString(2))
        }
    }
}

/**
 * AlarmTool: Interfaces directly with Android AlarmManager & Clock Subsystem.
 * Capable of scheduling, updating, cancelling, and natural language parsing of alarms and timers.
 */
class AlarmTool(
    private val context: Context,
    private val alarmDao: ReminderAlarmDao? = null,
    private val scheduler: AlarmReminderScheduler? = null
) : AgentTool {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override val name: String = "schedule_alarm"
    override val description: String =
        "Interfaces with Android AlarmManager to schedule, arm, and register alarms or timers based on natural language or structured time input."
    override val parameterSchema: String =
        """{"hour": "Int (0-23)", "minute": "Int (0-59)", "label": "String", "isTomorrow": "Boolean", "naturalInput": "String (optional)"}"""

    init {
        // Automatically register AlarmTool as an active agent tool
        AgentToolRegistry.registerTool(this)
    }

    /**
     * Executes the tool via the generic AgentTool interface.
     */
    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val naturalInput = parameters["naturalInput"] as? String
        if (!naturalInput.isNullOrBlank()) {
            val res = scheduleAlarmFromNaturalLanguage(naturalInput)
            return ToolExecutionResult(
                success = res.success,
                output = res.message,
                actionTag = res.actionTag,
                metadata = mapOf("formattedTime" to res.formattedTime, "alarmId" to res.alarmId)
            )
        }

        val hour = (parameters["hour"] as? Number)?.toInt() ?: 7
        val minute = (parameters["minute"] as? Number)?.toInt() ?: 0
        val label = parameters["label"] as? String ?: "INSHAKE Alarm"
        val isTomorrow = parameters["isTomorrow"] as? Boolean ?: false

        val res = scheduleAlarm(hour, minute, label, isTomorrow = isTomorrow)
        return ToolExecutionResult(
            success = res.success,
            output = res.message,
            actionTag = res.actionTag,
            metadata = mapOf("formattedTime" to res.formattedTime, "alarmId" to res.alarmId)
        )
    }

    /**
     * Core function for AI to schedule alarms based on Natural Language input.
     * Handles Hindi, Hinglish, and English phrases like:
     * - "kl mujhe 5 bje subh uthna hai"
     * - "wake me up at 4:30 AM tomorrow for Delhi trip"
     * - "set alarm for 6:15 am"
     * - "kal subah 5:00 baje alarm laga do"
     * - "alarm 7 pm evening workout"
     */
    suspend fun scheduleAlarmFromNaturalLanguage(input: String): AlarmToolResult {
        val parsed = parseNaturalLanguageTime(input)
        return scheduleAlarm(
            hour = parsed.hour,
            minute = parsed.minute,
            label = parsed.label,
            isTomorrow = parsed.isTomorrow
        )
    }

    /**
     * Schedules an alarm directly using Android's AlarmManager and persists to Room.
     */
    suspend fun scheduleAlarm(
        hour: Int,
        minute: Int,
        label: String = "INSHAKE Alarm",
        isDaily: Boolean = false,
        isTomorrow: Boolean = false
    ): AlarmToolResult = withContext(Dispatchers.IO) {
        try {
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, safeHour)
                set(Calendar.MINUTE, safeMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (isTomorrow || cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }

            val triggerTimestamp = cal.timeInMillis
            val formattedTime = String.format(Locale.US, "%02d:%02d", safeHour, safeMinute)
            val amPm = if (safeHour < 12) "AM" else "PM"
            val displayHour = if (safeHour == 0) 12 else if (safeHour > 12) safeHour - 12 else safeHour
            val userFriendlyTime = String.format(Locale.US, "%02d:%02d %s", displayHour, safeMinute, amPm)

            // 1. Persist in Room Database
            var insertedId = 0L
            if (alarmDao != null) {
                val alarmItem = ReminderAlarmItem(
                    title = label,
                    timeDisplay = userFriendlyTime,
                    triggerTimestamp = triggerTimestamp,
                    isAlarm = true,
                    isEnabled = true,
                    repeatType = if (isDaily) "DAILY" else "ONCE",
                    notes = "Scheduled via INSHAKE AlarmTool"
                )
                insertedId = alarmDao.insertAlarm(alarmItem)
            }

            // 2. Schedule with Android AlarmManager via PendingIntent
            scheduleAlarmManagerInternal(
                alarmId = if (insertedId > 0) insertedId else System.currentTimeMillis() % 100000L,
                triggerAtMillis = triggerTimestamp,
                label = label
            )

            // 3. Dual redundancy: Trigger System Clock Intent
            try {
                val clockIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, safeHour)
                    putExtra(AlarmClock.EXTRA_MINUTES, safeMinute)
                    putExtra(AlarmClock.EXTRA_MESSAGE, label)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(clockIntent)
            } catch (e: Exception) {
                Log.w("AlarmTool", "Direct clock intent fallback: ${e.message}")
            }

            AlarmToolResult(
                success = true,
                message = "⏰ Alarm armed for $userFriendlyTime ($label).",
                hour = safeHour,
                minute = safeMinute,
                label = label,
                formattedTime = userFriendlyTime,
                alarmId = insertedId,
                triggerTimestamp = triggerTimestamp,
                actionTag = "[ACTION:SET_ALARM:$formattedTime:$label]"
            )
        } catch (e: Exception) {
            Log.e("AlarmTool", "Failed to schedule alarm", e)
            AlarmToolResult(
                success = false,
                message = "Failed to arm alarm: ${e.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    /**
     * Schedules a quick countdown timer.
     */
    fun scheduleTimer(seconds: Int, label: String = "INSHAKE Timer"): AlarmToolResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            AlarmToolResult(
                success = true,
                message = "⏳ Timer armed for ${seconds / 60}m ${seconds % 60}s ($label).",
                label = label,
                actionTag = "[ACTION:SET_TIMER:$seconds]"
            )
        } catch (e: Exception) {
            AlarmToolResult(
                success = false,
                message = "Timer initiation failed: ${e.localizedMessage}"
            )
        }
    }

    /**
     * Cancels an alarm by ID from both AlarmManager and Room database.
     */
    suspend fun cancelAlarm(alarmId: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            alarmDao?.deleteAlarm(alarmId)
            val intent = Intent(context, AlarmNotificationReceiver::class.java).apply {
                action = "com.example.inshake.ALARM_TRIGGER"
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager?.cancel(pendingIntent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun scheduleAlarmManagerInternal(alarmId: Long, triggerAtMillis: Long, label: String) {
        if (alarmManager == null) return

        val intent = Intent(context, AlarmNotificationReceiver::class.java).apply {
            action = "com.example.inshake.ALARM_TRIGGER"
            putExtra("ALARM_ID", alarmId)
            putExtra("ALARM_TITLE", label)
            putExtra("IS_ALARM", true)
            putExtra("ALARM_NOTES", "INSHAKE Autonomous Alarm Tool Trigger")
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    /**
     * Natural Language Time & Context Parser.
     * Extracts hour, minute, tomorrow flag, and descriptive label.
     */
    data class ParsedTimeResult(
        val hour: Int,
        val minute: Int,
        val isTomorrow: Boolean,
        val label: String
    )

    fun parseNaturalLanguageTime(text: String): ParsedTimeResult {
        val lower = text.lowercase()
        val isTomorrow = lower.contains("kl") || lower.contains("kal") || lower.contains("tomorrow") || lower.contains("subah")

        var hour = 7
        var minute = 0

        // Match HH:MM (e.g., 05:30, 5:30)
        val colonMatcher = Pattern.compile("""(\d{1,2}):(\d{2})""").matcher(lower)
        if (colonMatcher.find()) {
            hour = colonMatcher.group(1)?.toIntOrNull() ?: 7
            minute = colonMatcher.group(2)?.toIntOrNull() ?: 0
        } else {
            // Match phrases like "5 bje", "5 baje", "at 5", "5 am", "5 pm"
            val singleMatcher = Pattern.compile("""(\d{1,2})\s*(?:bje|baje|am|pm|o'?clock|\.00)?""").matcher(lower)
            if (singleMatcher.find()) {
                val matchedVal = singleMatcher.group(1)?.toIntOrNull()
                if (matchedVal != null && matchedVal in 1..24) {
                    hour = matchedVal
                }
            }
        }

        // Adjust for AM/PM
        val isEveningOrNight = lower.contains("pm") || lower.contains("sham") || lower.contains("shaam") || lower.contains("raat") || lower.contains("night") || lower.contains("evening")
        val isMorning = lower.contains("am") || lower.contains("subh") || lower.contains("subah") || lower.contains("morning") || lower.contains("early")

        if (isEveningOrNight && hour in 1..11) {
            hour += 12
        } else if (isMorning && hour == 12) {
            hour = 0
        }

        // Infer Label from destination/context
        var label = "INSHAKE Wakeup Alarm"
        when {
            lower.contains("delhi") -> label = "Delhi Trip Wakeup"
            lower.contains("mumbai") -> label = "Mumbai Journey Alarm"
            lower.contains("bangalore") || lower.contains("bengaluru") -> label = "Bangalore Trip Alarm"
            lower.contains("gym") || lower.contains("workout") -> label = "Morning Gym Session"
            lower.contains("flight") -> label = "Airport & Flight Departure"
            lower.contains("train") -> label = "Train Boarding Alarm"
            lower.contains("meeting") || lower.contains("office") -> label = "Important Meeting Prep"
            lower.contains("trip") || lower.contains("travel") -> label = "Travel Departure Alarm"
        }

        return ParsedTimeResult(
            hour = hour,
            minute = minute,
            isTomorrow = isTomorrow,
            label = label
        )
    }
}
