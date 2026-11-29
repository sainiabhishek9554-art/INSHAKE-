package com.example.system.max.memory

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.system.AppUsageManager
import com.example.system.CalendarTool
import com.example.system.NotificationTriageManager
import com.example.system.max.telecom.MaxCallStateDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Real-Time Situational Context Fusion Engine for MAX.
 * Fuses:
 * 1. Calendar events for today/upcoming (if READ_CALENDAR permission granted)
 * 2. Time of day & Quiet hours status
 * 3. Recent unread priority notifications (SMS, WhatsApp, Calls)
 * 4. Currently focused foreground app
 * 5. Active call state (if any)
 *
 * Emits a high-density, compact `<SITUATIONAL_CONTEXT>` block for prompt injection.
 */
class MaxContextFusionEngine(private val context: Context) {

    companion object {
        private const val TAG = "MaxContextFusion"
    }

    private val personalMemory = MaxPersonalMemoryManager.getInstance(context)

    /**
     * Synthesizes all real-time on-device context dimensions into a compact context block.
     */
    suspend fun getFusedContextPromptBlock(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.append("\n<SITUATIONAL_CONTEXT>\n")

        // 1. Time of Day & Quiet Hours
        val now = Calendar.getInstance()
        val timeFormat = SimpleDateFormat("EEEE, dd MMM yyyy, HH:mm", Locale.getDefault())
        val isQuiet = personalMemory.isInQuietHours()
        sb.append("Time: ${timeFormat.format(now.time)} | Quiet Hours: ${if (isQuiet) "ACTIVE (Silence non-VIP)" else "INACTIVE"}\n")

        // 2. Active Call Status
        val activeCall = MaxCallStateDetector.activeCallInfo.value
        if (activeCall != null && activeCall.state != "IDLE") {
            sb.append("Telecom: Active ${activeCall.state} call with ${activeCall.callerName} (${activeCall.phoneNumber})\n")
        }

        // 3. Current In-Use Foreground App
        try {
            if (AppUsageManager.hasUsageStatsPermission(context)) {
                val currentRules = AppUsageManager.activeBlockedRules.value
                val focusActive = AppUsageManager.isFocusModeActive.value
                if (focusActive) {
                    sb.append("Focus Mode: ACTIVE (Digital Wellbeing Restrictions On)\n")
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Foreground app check skipped: ${e.message}")
        }

        // 4. Upcoming Calendar Schedule
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            try {
                val calendarTool = CalendarTool.getInstance(context)
                val events = calendarTool.getUpcomingEventsList(limit = 3)
                if (events.isNotEmpty()) {
                    sb.append("Calendar: ${events.joinToString("; ") { "${it.title} (${it.timeSpan})" }}\n")
                } else {
                    sb.append("Calendar: No scheduled events for next 6 hours.\n")
                }
            } catch (e: Exception) {
                Log.d(TAG, "Calendar fetch skipped: ${e.message}")
            }
        }

        // 5. Recent Triage Notifications
        try {
            val urgentItems = NotificationTriageManager.incomingNotifications.value.filter { it.isUrgent && !it.isDismissed }
            if (urgentItems.isNotEmpty()) {
                sb.append("Notifications: ${urgentItems.size} urgent alert(s) pending from ${urgentItems.take(2).joinToString { it.sender }}.\n")
            }
        } catch (_: Exception) {}

        sb.append("</SITUATIONAL_CONTEXT>\n")
        return@withContext sb.toString()
    }
}
