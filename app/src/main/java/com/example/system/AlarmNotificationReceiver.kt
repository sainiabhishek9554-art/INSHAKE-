package com.example.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class AlarmNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val alarmId = intent?.getLongExtra("ALARM_ID", 0L) ?: 0L
        val title = intent?.getStringExtra("ALARM_TITLE") ?: "INSHAKE Reminder"
        val isAlarm = intent?.getBooleanExtra("IS_ALARM", true) ?: true
        val notes = intent?.getStringExtra("ALARM_NOTES") ?: "Scheduled task for Master Abhishek Saini"
        val timeDisplay = intent?.getStringExtra("TIME_DISPLAY") ?: "Now"

        // 1. Wake up the device screen immediately
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            @Suppress("DEPRECATION")
            val wakeLock = powerManager?.newWakeLock(
                PowerManager.FULL_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE,
                "inshake:routine_alarm_wakelock"
            )
            wakeLock?.acquire(60_000L) // Keep awake for 60 seconds
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Setup Notification Channel
        val channelId = if (isAlarm) "inshake_alarm_channel" else "inshake_reminder_channel"
        val channelName = if (isAlarm) "INSHAKE Alarms" else "INSHAKE Reminders"

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (notificationManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelId, channelName, importance).apply {
                description = "Master Abhishek's INSHAKE Personal Assistant Alarms & Reminders"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 3. Prepare ReminderAlertActivity popup Intent
        val alertIntent = Intent(context, ReminderAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra("ALARM_ID", alarmId)
            putExtra("ALARM_TITLE", title)
            putExtra("ALARM_NOTES", notes)
            putExtra("TIME_DISPLAY", timeDisplay)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            (alarmId.toInt().takeIf { it != 0 } ?: (System.currentTimeMillis() % 100000).toInt()),
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 4. Tap action falls back to MainActivity
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("FROM_ALARM", true)
            putExtra("ALARM_NOTES", notes)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            (System.currentTimeMillis().toInt() + 1),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(if (isAlarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏰ $title")
            .setContentText(notes)
            .setStyle(NotificationCompat.BigTextStyle().bigText("Master Abhishek Saini: $title\n$notes\nTime: $timeDisplay"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setContentIntent(appPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        val notificationId = (alarmId.toInt().takeIf { it != 0 } ?: (System.currentTimeMillis() % 100000).toInt())
        notificationManager?.notify(notificationId, notification)

        // 5. Directly launch the full-screen Popup Activity
        try {
            context.startActivity(alertIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 6. Trigger vibration
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 600), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 400, 200, 400, 200, 600), -1)
            }
        } catch (_: Exception) {}
    }
}
