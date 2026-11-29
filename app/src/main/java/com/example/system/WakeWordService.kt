package com.example.system

import android.Manifest
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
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
 * WakeWordService: High-performance, crash-proof foreground service for silent wake-word listening.
 *
 * Runs WakeWordDetector continuously on raw mic input (AudioRecord / Porcupine) in background and lock screen.
 * - Always initializes foreground notification immediately to prevent Android 8+ startForeground timeouts.
 * - Keeps CPU active via a partial WakeLock so wake commands trigger reliably in sleep/background.
 * - Turns screen on immediately when wake word ("Hey INSHAKE" / "Hii Inu") is detected on the lock screen.
 * - Never loops SpeechRecognizer; cleanly relinquishes mic to SpeechRecognizer for voice command input.
 */
class WakeWordService : Service() {

    companion object {
        private const val TAG = "WakeWordService"
        const val ACTION_START = "com.example.action.START_WAKE_WORD_SERVICE"
        const val ACTION_STOP = "com.example.action.STOP_WAKE_WORD_SERVICE"
        const val ACTION_PAUSE = "com.example.action.PAUSE_WAKE_WORD_SERVICE"
        const val ACTION_RESUME = "com.example.action.RESUME_WAKE_WORD_SERVICE"

        private const val NOTIFICATION_CHANNEL_ID = "inshake_wake_word_channel"
        private const val NOTIFICATION_ID = 3100

        private val _isServiceActive = MutableStateFlow(false)
        val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

        private val _isPausedForBattery = MutableStateFlow(false)
        val isPausedForBattery: StateFlow<Boolean> = _isPausedForBattery.asStateFlow()

        var instance: WakeWordService? = null
            private set

        fun startServiceSafely(context: Context) {
            try {
                val intent = Intent(context, WakeWordService::class.java).apply {
                    action = ACTION_START
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                Log.i(TAG, "WakeWordService start request sent safely")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting WakeWordService: ${e.message}")
            }
        }

        fun stopServiceSafely(context: Context) {
            try {
                val intent = Intent(context, WakeWordService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
                instance?.stopWakeWordService()
                Log.i(TAG, "WakeWordService stop request sent safely")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping WakeWordService: ${e.message}")
            }
        }

        fun pauseService(context: Context) {
            try {
                if (instance != null) {
                    instance?.pauseListening(manual = true)
                } else {
                    val intent = Intent(context, WakeWordService::class.java).apply {
                        action = ACTION_PAUSE
                    }
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error pausing WakeWordService: ${e.message}")
            }
        }

        fun resumeService(context: Context) {
            try {
                if (instance != null) {
                    instance?.resumeListening(manual = true)
                } else {
                    val intent = Intent(context, WakeWordService::class.java).apply {
                        action = ACTION_RESUME
                    }
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error resuming WakeWordService: ${e.message}")
            }
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): WakeWordService = this@WakeWordService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var wakeLock: PowerManager.WakeLock? = null
    var detector: WakeWordDetector? = null
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.i(TAG, "WakeWordService created")

        createNotificationChannel()
        startForegroundSafely()

        acquireCpuWakeLock()

        detector = WakeWordDetector(this).apply {
            onWakeWordDetected = { keyword ->
                Log.i(TAG, "Wake word detected via detector: \"$keyword\"")
                wakeScreenIfLocked()
                serviceScope.launch(Dispatchers.Main) {
                    FloatModeManager.onWakeWordDetected(keyword)
                }
            }
            onError = { errMsg ->
                Log.w(TAG, "WakeWordDetector notice: $errMsg")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // ALWAYS ensure foreground status right away to satisfy Android 8+ 5-second guarantee
        startForegroundSafely()

        when (intent?.action) {
            ACTION_STOP -> {
                stopWakeWordService()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                pauseListening(manual = true)
                return START_STICKY
            }
            ACTION_RESUME -> {
                resumeListening(manual = true)
                return START_STICKY
            }
            ACTION_START, null -> {
                if (!_isPausedForBattery.value) {
                    startListeningInternal()
                }
            }
        }
        return START_STICKY
    }

    private fun startListeningInternal() {
        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPermission) {
            Log.w(TAG, "RECORD_AUDIO permission not granted yet. Wake-word detection standby.")
            _isServiceActive.value = false
            updateNotification()
            return
        }

        try {
            acquireCpuWakeLock()
            detector?.startListening()
            _isServiceActive.value = true
            updateNotification()
            Log.i(TAG, "WakeWordService: wake word listening active")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting wake word detector: ${e.message}")
        }
    }

    fun pauseListening(manual: Boolean = false) {
        if (manual) {
            _isPausedForBattery.value = true
        }
        detector?.stopListening()
        updateNotification()
        Log.i(TAG, "WakeWordService paused (manual=$manual)")
    }

    fun resumeListening(manual: Boolean = false) {
        if (manual) {
            _isPausedForBattery.value = false
        }
        if (!_isPausedForBattery.value) {
            startListeningInternal()
        }
        updateNotification()
        Log.i(TAG, "WakeWordService resumed")
    }

    fun stopWakeWordService() {
        _isServiceActive.value = false
        detector?.stopListening()
        releaseCpuWakeLock()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        stopSelf()
        Log.i(TAG, "WakeWordService stopped cleanly")
    }

    private fun acquireCpuWakeLock() {
        if (wakeLock?.isHeld == true) return
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "inshake:wake_word_cpu_lock")?.apply {
                setReferenceCounted(false)
                acquire(2 * 60 * 60 * 1000L) // Safe 2-hour timeout
            }
            Log.i(TAG, "Acquired partial CPU wake lock for background listening")
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire CPU wake lock: ${e.message}")
        }
    }

    private fun releaseCpuWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
                Log.i(TAG, "Released CPU wake lock")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        wakeLock = null
    }

    private fun wakeScreenIfLocked() {
        try {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (km?.isKeyguardLocked == true || pm?.isInteractive == false) {
                val screenLock = pm?.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                    "inshake:screen_wake_on_wakeword"
                )
                screenLock?.acquire(25000L) // Keep awake for full interaction
                Log.i(TAG, "Screen woken up for voice command session on lock screen")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to wake screen: ${e.message}")
        }
    }

    private fun startForegroundSafely() {
        val notification = buildNotification(isPaused = _isPausedForBattery.value)
        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val serviceType = if (hasMicPermission) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                }
                startForeground(NOTIFICATION_ID, notification, serviceType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val serviceType = if (hasMicPermission) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
                if (serviceType != 0) {
                    startForeground(NOTIFICATION_ID, notification, serviceType)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary startForeground attempt warning (${e.message}), attempting fallback...")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (fallback: Exception) {
                Log.e(TAG, "Failed to startForeground fallback: ${fallback.message}")
            }
        }
    }

    private fun updateNotification() {
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, buildNotification(_isPausedForBattery.value))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleActionIntent = Intent(this, WakeWordService::class.java).apply {
            action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        }
        val togglePending = PendingIntent.getService(
            this,
            1,
            toggleActionIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isPaused) "INSHAKE Wake-Word (Paused)" else "INSHAKE Voice Assistant"
        val contentText = if (isPaused) {
            "Paused for battery saving. Tap to resume listening."
        } else {
            "Listening for \"Hey INSHAKE\" or \"Hii Inu\" • Background & Lock Screen Active"
        }

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openAppIntent)
            .setOngoing(!isPaused)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (isPaused) "Resume" else "Pause",
                togglePending
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "INSHAKE Wake-Word Listener",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent background wake-word listener for 'Hey INSHAKE' and 'Hii Inu'"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        if (instance == this) {
            instance = null
        }
        detector?.stopListening()
        releaseCpuWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}
