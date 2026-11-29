package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.ui.components.OrbVisualState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground Service for managing the INSHAKE Siri Glow screen edge effect
 * continuously in lock-screen and background standby states.
 */
class InshakeSiriGlowOverlayService : Service() {

    companion object {
        const val ACTION_START_GLOW = "com.example.action.START_SIRI_GLOW"
        const val ACTION_STOP_GLOW = "com.example.action.STOP_SIRI_GLOW"
        const val ACTION_PREVIEW_GLOW = "com.example.action.PREVIEW_SIRI_GLOW"
        private const val NOTIF_CHANNEL_ID = "inshake_siri_glow_channel"
        private const val NOTIF_ID = 2199

        fun start(context: Context) {
            val intent = Intent(context, InshakeSiriGlowOverlayService::class.java).apply {
                action = ACTION_START_GLOW
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, InshakeSiriGlowOverlayService::class.java).apply {
                action = ACTION_STOP_GLOW
            }
            context.startService(intent)
        }

        fun preview(context: Context, state: OrbVisualState = OrbVisualState.LISTENING) {
            val intent = Intent(context, InshakeSiriGlowOverlayService::class.java).apply {
                action = ACTION_PREVIEW_GLOW
                putExtra("preview_state", state.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundServiceSafely()
        observeStateStreams()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_GLOW -> {
                InshakeSiriGlowOverlayManager.setGlowEnabled(false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PREVIEW_GLOW -> {
                val stateName = intent.getStringExtra("preview_state") ?: OrbVisualState.LISTENING.name
                val state = try { OrbVisualState.valueOf(stateName) } catch (e: Exception) { OrbVisualState.LISTENING }
                InshakeSiriGlowOverlayManager.triggerDebugPreview(this, 5000L, state)
            }
            else -> {
                InshakeSiriGlowOverlayManager.setGlowEnabled(true)
            }
        }
        return START_STICKY
    }

    private fun observeStateStreams() {
        // Sync with FloatingOverlayController
        serviceScope.launch {
            FloatingOverlayController.visualState.collectLatest { state ->
                InshakeSiriGlowOverlayManager.updateState(this@InshakeSiriGlowOverlayService, state)
            }
        }

        // Sync with FloatModeManager
        serviceScope.launch {
            FloatModeManager.currentState.collectLatest { floatState ->
                val visualState = when (floatState) {
                    FloatModeManager.FloatState.CAPTURING_COMMAND, FloatModeManager.FloatState.WAKE_DETECTED -> OrbVisualState.LISTENING
                    FloatModeManager.FloatState.PROCESSING_AI -> OrbVisualState.PROCESSING
                    FloatModeManager.FloatState.SPEAKING_REPLY -> OrbVisualState.SPEAKING
                    FloatModeManager.FloatState.SESSION_CLOSING -> OrbVisualState.CLOSING
                    FloatModeManager.FloatState.IDLE_WAKE_WORD, FloatModeManager.FloatState.PAUSED_BATTERY -> OrbVisualState.IDLE
                }
                InshakeSiriGlowOverlayManager.updateState(this@InshakeSiriGlowOverlayService, visualState)
            }
        }
    }

    private fun startForegroundServiceSafely() {
        val notification = NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setContentTitle("INSHAKE Glow Edge Indicator")
            .setContentText("Active ambient assistant edge lighting")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIF_CHANNEL_ID,
                "INSHAKE Glow Edge Overlay",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Active voice and lock screen border glow indicator"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        InshakeSiriGlowOverlayManager.stopDebugPreview()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
