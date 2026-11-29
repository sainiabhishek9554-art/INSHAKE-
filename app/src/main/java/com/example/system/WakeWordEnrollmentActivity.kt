package com.example.system

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.screens.WakeWordEnrollmentScreen
import com.example.ui.theme.InshakeTheme

/**
 * WakeWordEnrollmentActivity: Dedicated activity for Phrase & Biometric Voice-Lock enrollment.
 * Configured with lock-screen support so users can calibrate and test voice verification.
 */
class WakeWordEnrollmentActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Allow display over lock screen for voice biometric test calibration if invoked from HUD
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        setContent {
            InshakeTheme {
                WakeWordEnrollmentScreen(
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}
