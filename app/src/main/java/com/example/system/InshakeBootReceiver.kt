package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * InshakeBootReceiver: Restarts INSHAKE always-on copilot service upon device boot
 * or app update unless explicitly turned off by the user.
 */
class InshakeBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        val action = intent.action
        Log.d("InshakeBootReceiver", "Received broadcast action: $action")

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "com.example.inshake.RESTART_COPILOT"
        ) {
            val isUserDisabled = InshakeForegroundService.isUserDisabled(context)
            if (!isUserDisabled) {
                Log.d("InshakeBootReceiver", "Auto-starting InshakeForegroundService for Keep Alive ($action)...")
                try {
                    InshakeForegroundService.startService(context)
                } catch (e: Exception) {
                    Log.w("InshakeBootReceiver", "Foreground service auto-start blocked by OS policy ($action): ${e.message}")
                }
            } else {
                Log.d("InshakeBootReceiver", "User explicitly disabled service. Skipping auto-start.")
            }
        }
    }
}
