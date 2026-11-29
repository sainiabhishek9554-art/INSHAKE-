package com.example.system.max.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.system.InshakeAccessibilityService
import com.example.system.InshakeForegroundService

/**
 * Service Lifecycle Monitor & Auto-Restart Dispatcher.
 * Detects when MAX foreground service or accessibility service was killed by OEM background limits or memory pressure,
 * logs death events, restarts services, and alerts user via high-priority notification.
 */
object MaxServiceMonitor {

    private const val TAG = "MaxServiceMonitor"
    private const val CHANNEL_ID = "max_service_recovery_channel"
    private const val NOTIFICATION_ID = 9982

    /**
     * Checks health of MAX background services.
     */
    fun auditServiceHealth(context: Context): MaxServiceHealthReport {
        val isForegroundServiceRunning = InshakeForegroundService.isServiceRunning.value
        val isAccessibilityActive = InshakeAccessibilityService.instance != null

        val isHealthy = isForegroundServiceRunning && isAccessibilityActive

        Log.i(TAG, "Service Audit - Foreground: $isForegroundServiceRunning, Accessibility: $isAccessibilityActive")

        if (!isHealthy) {
            handleServiceDisruption(context, isForegroundServiceRunning, isAccessibilityActive)
        }

        return MaxServiceHealthReport(
            isForegroundServiceRunning = isForegroundServiceRunning,
            isAccessibilityActive = isAccessibilityActive,
            isHealthy = isHealthy
        )
    }

    /**
     * Attempts automatic service restoration and notifies user if accessibility was killed.
     */
    private fun handleServiceDisruption(
        context: Context,
        isForegroundRunning: Boolean,
        isAccessibilityRunning: Boolean
    ) {
        // 1. Attempt foreground service restart
        if (!isForegroundRunning) {
            try {
                val serviceIntent = Intent(context, InshakeForegroundService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
                Log.i(TAG, "Successfully re-dispatched InshakeForegroundService restart")
            } catch (e: Exception) {
                Log.e(TAG, "Foreground service restart prevented by OS background limits: ${e.message}")
            }
        }

        // 2. Notify user if accessibility service was killed by OS
        if (!isAccessibilityRunning) {
            sendServiceKilledNotification(context)
        }
    }

    /**
     * Sends high-priority notification alerting user of service disruption.
     */
    private fun sendServiceKilledNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MAX Copilot Protection",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when MAX background processes or accessibility service are killed."
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("MAX Voice Assistant Stopped!")
            .setContentText("OEM background killer or system memory pressure stopped MAX. Tap to restore.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "MAX background voice loop or accessibility service was interrupted by system limits. Tap here to restore background voice commands and screen automation."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}

data class MaxServiceHealthReport(
    val isForegroundServiceRunning: Boolean,
    val isAccessibilityActive: Boolean,
    val isHealthy: Boolean
)
