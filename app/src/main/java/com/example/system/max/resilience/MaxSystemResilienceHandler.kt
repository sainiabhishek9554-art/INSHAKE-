package com.example.system.max.resilience

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.util.Log

/**
 * System Resilience Handler for MAX.
 * Listens for Doze Mode changes, Power Save mode toggles, Low Memory signals,
 * and handles process state restoration cleanly.
 */
object MaxSystemResilienceHandler {

    private const val TAG = "MaxResilience"
    private var isRegistered = false

    private val resilienceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED -> {
                    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    val isIdle = powerManager.isDeviceIdleMode
                    Log.i(TAG, "Doze Mode State Changed: isDeviceIdleMode = $isIdle")
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    val isPowerSave = powerManager.isPowerSaveMode
                    Log.i(TAG, "Battery Saver State Changed: isPowerSaveMode = $isPowerSave")
                }
            }
        }
    }

    fun register(context: Context) {
        if (isRegistered) return
        val filter = IntentFilter().apply {
            addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        context.registerReceiver(resilienceReceiver, filter)
        isRegistered = true
        Log.i(TAG, "MaxSystemResilienceHandler registered broadcast receivers.")
    }

    fun unregister(context: Context) {
        if (!isRegistered) return
        try {
            context.unregisterReceiver(resilienceReceiver)
            isRegistered = false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister receiver: ${e.message}")
        }
    }

    /**
     * Handles low memory warnings from system (`ComponentCallbacks2.onTrimMemory`).
     */
    fun onLowMemoryTrim(level: Int) {
        Log.w(TAG, "System Low Memory Alert (Trim Level: $level). Clearing transient caches...")
        // Free ephemeral caches
        System.gc()
    }
}
