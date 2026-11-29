package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.model.ReminderAlarmItem
import java.util.Calendar

class AlarmReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleAlarm(alarmItem: ReminderAlarmItem) {
        if (alarmManager == null) return

        val intent = Intent(context, AlarmNotificationReceiver::class.java).apply {
            action = "com.example.inshake.ALARM_TRIGGER"
            putExtra("ALARM_ID", alarmItem.id)
            putExtra("ALARM_TITLE", alarmItem.title)
            putExtra("IS_ALARM", alarmItem.isAlarm)
            putExtra("ALARM_NOTES", alarmItem.notes)
            putExtra("TIME_DISPLAY", alarmItem.timeDisplay)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmItem.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        var triggerAt = alarmItem.triggerTimestamp
        // If triggerAt is in the past, push by 24h if it's a daily alarm
        if (triggerAt <= System.currentTimeMillis()) {
            triggerAt = System.currentTimeMillis() + 60_000L // 1 minute fallback if past
        }

        try {
            val showIntent = Intent(context, com.example.MainActivity::class.java)
            val showPendingIntent = PendingIntent.getActivity(
                context,
                alarmItem.id.toInt(),
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAt, showPendingIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        } catch (e: Exception) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            } catch (e2: Exception) {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    fun cancelAlarm(alarmId: Long) {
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
    }

    companion object {
        fun calculateTriggerMillis(hourOfDay: Int, minute: Int): Long {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hourOfDay)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (calendar.timeInMillis <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 1)
            }
            return calendar.timeInMillis
        }

        fun parseTimeToMillis(timeStr: String): Pair<Long, String> {
            val lower = timeStr.lowercase().trim()
            val cal = Calendar.getInstance()

            // Check "in X minutes" or "X min"
            val minMatch = Regex("(\\d+)\\s*(?:min|minute)").find(lower)
            if (minMatch != null) {
                val mins = minMatch.groupValues[1].toIntOrNull() ?: 15
                val target = System.currentTimeMillis() + (mins * 60_000L)
                val display = "In $mins mins"
                return Pair(target, display)
            }

            // Check "7:30 am", "07:00", "8 pm", "6 baje"
            var hour = 7
            var minute = 0
            var isPm = lower.contains("pm") || lower.contains("shaam") || lower.contains("raat")

            val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(lower)
            if (timeMatch != null) {
                hour = timeMatch.groupValues[1].toIntOrNull() ?: 7
                minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
                val ampm = timeMatch.groupValues[3]
                if (ampm == "pm" && hour < 12) hour += 12
                if (ampm == "am" && hour == 12) hour = 0
            } else {
                val numOnly = Regex("(\\d{1,2})\\s*baje").find(lower)
                if (numOnly != null) {
                    hour = numOnly.groupValues[1].toIntOrNull() ?: 7
                    if (isPm && hour < 12) hour += 12
                }
            }

            val targetMillis = calculateTriggerMillis(hour, minute)
            val displayAmPm = if (hour >= 12) "PM" else "AM"
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val display = String.format("%02d:%02d %s", displayHour, minute, displayAmPm)
            return Pair(targetMillis, display)
        }
    }
}
