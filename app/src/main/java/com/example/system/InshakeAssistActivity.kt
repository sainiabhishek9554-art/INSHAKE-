package com.example.system

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log

/**
 * InshakeAssistActivity:
 * Handles the Android ACTION_ASSIST and ACTION_VOICE_COMMAND intents.
 *
 * When the user activates the phone's Assistant shortcut (holding Home button,
 * gesture navigation corner swipe, or dedicated Assistant key), Android fires ACTION_ASSIST.
 *
 * This activity launches INSHAKE's Floating Assistant Overlay with active voice listening
 * and immediately closes itself without any UI disruption.
 */
class InshakeAssistActivity : Activity() {

    companion object {
        private const val TAG = "InshakeAssistActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "INSHAKE Assist Activity triggered by system assist intent: ${intent?.action}")

        try {
            // 1. Start the Floating AI Overlay
            FloatingOverlayController.startFloatingService(this)

            // 2. Open continuous voice conversation session immediately
            FloatModeManager.openConversationSession()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch float assistant from assist intent: ${e.message}", e)
        }

        // Close immediately without animation so user stays on their foreground app
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        try {
            FloatingOverlayController.startFloatingService(this)
            FloatModeManager.openConversationSession()
        } catch (_: Exception) {}
        finish()
        overridePendingTransition(0, 0)
    }
}
