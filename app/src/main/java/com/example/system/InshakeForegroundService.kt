package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * InshakeForegroundService: Always-on background AI copilot service.
 * Stays alive until explicit user "Turn Off", handles notification triaging,
 * wake-word/voice commands, and background system actions.
 */
class InshakeForegroundService : Service() {

    companion object {
        const val NOTIFICATION_ID = 2001
        const val CHANNEL_ID = "inshake_foreground_copilot_channel"
        const val ACTION_START_SERVICE = "com.example.inshake.START_FOREGROUND"
        const val ACTION_STOP_SERVICE = "com.example.inshake.STOP_FOREGROUND"
        const val PREFS_NAME = "inshake_service_prefs"
        const val KEY_USER_DISABLED = "is_user_disabled"

        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

        private val _serviceStatusText = MutableStateFlow("Idle • Ready")
        val serviceStatusText: StateFlow<String> = _serviceStatusText.asStateFlow()

        fun isUserDisabled(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_USER_DISABLED, false)
        }

        fun setUserDisabled(context: Context, disabled: Boolean) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_USER_DISABLED, disabled).apply()
        }

        fun startService(context: Context) {
            setUserDisabled(context, false)
            val intent = Intent(context, InshakeForegroundService::class.java).apply {
                action = ACTION_START_SERVICE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            setUserDisabled(context, true)
            val intent = Intent(context, InshakeForegroundService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            try {
                if (_isServiceRunning.value) {
                    context.startService(intent)
                } else {
                    context.stopService(Intent(context, InshakeForegroundService::class.java))
                }
            } catch (e: Exception) {
                Log.w("InshakeFGS", "Fallback stopService due to background restriction: ${e.message}")
                try {
                    context.stopService(Intent(context, InshakeForegroundService::class.java))
                } catch (_: Exception) {}
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        safeStartForeground("Active • Listening & Ready")
        _isServiceRunning.value = true
        _serviceStatusText.value = "Active • Ready"
        Log.d("InshakeFGS", "InshakeForegroundService started in foreground.")

        // Acquire WakeLock to keep copilot alive even when device is locked
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            wakeLock = powerManager?.newWakeLock(
                android.os.PowerManager.PARTIAL_WAKE_LOCK,
                "inshake:copilot_keepalive"
            )?.apply {
                setReferenceCounted(false)
                acquire(24 * 60 * 60 * 1000L) // 24 hours max
            }
            Log.d("InshakeFGS", "Partial WakeLock acquired for Keep Alive.")
        } catch (e: Exception) {
            Log.e("InshakeFGS", "WakeLock acquisition exception: ${e.message}")
        }

        BackgroundActivityLogManager.initialize(applicationContext)
        BackgroundActivityLogManager.logActivity(
            title = "🛡️ Background Copilot Started",
            description = "Always-on AI service active and monitoring",
            category = "SYSTEM",
            appSource = "Service"
        )
    }

    private fun safeStartForeground(status: String) {
        try {
            val notification = buildForegroundNotification(status)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e("InshakeFGS", "Safe startForeground failed: ${e.message}, trying fallback")
            try {
                startForeground(NOTIFICATION_ID, buildForegroundNotification(status))
            } catch (e2: Exception) {
                Log.e("InshakeFGS", "Fallback startForeground failed: ${e2.message}")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        if (action == ACTION_STOP_SERVICE) {
            Log.d("InshakeFGS", "Stopping foreground service via user command.")
            setUserDisabled(applicationContext, true)
            _isServiceRunning.value = false
            _serviceStatusText.value = "Stopped"
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock?.release()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        // Ensure foreground notification is live within 5s
        safeStartForeground("Active • Listening & Ready")
        _isServiceRunning.value = true

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Log.d("InshakeFGS", "App swiped from recents. Checking if user explicitly disabled service...")
        if (!isUserDisabled(applicationContext)) {
            Log.d("InshakeFGS", "Restarting InshakeForegroundService to stay alive...")
            val restartServiceIntent = Intent(applicationContext, InshakeForegroundService::class.java).apply {
                action = ACTION_START_SERVICE
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    applicationContext.startForegroundService(restartServiceIntent)
                } else {
                    applicationContext.startService(restartServiceIntent)
                }
            } catch (e: Exception) {
                Log.e("InshakeFGS", "Direct restart failed: ${e.message}")
            }

            // Also schedule AlarmManager restart fallback
            try {
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
                val restartReceiverIntent = Intent(applicationContext, InshakeBootReceiver::class.java).apply {
                    action = "com.example.inshake.RESTART_COPILOT"
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    applicationContext,
                    777,
                    restartReceiverIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager?.set(
                    android.app.AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis() + 1500L,
                    pendingIntent
                )
            } catch (e: Exception) {
                Log.e("InshakeFGS", "Alarm restart scheduling failed: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _isServiceRunning.value = false
        _serviceStatusText.value = "Offline"
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        serviceScope.cancel()
        Log.d("InshakeFGS", "InshakeForegroundService destroyed.")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "INSHAKE Background Copilot",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent notification for always-on background AI assistant & notification reader"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(status: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, InshakeForegroundService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("⚡ INSHAKE Copilot Active")
            .setContentText(status)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Turn Off", stopPendingIntent)
            .build()
    }
}
