package com.example.system.max.security

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.system.InshakeAccessibilityService
import com.example.system.social.ScreenAutomationTracker

/**
 * Global Hardware & Voice Kill Switch for MAX.
 * Immediately and unconditionally aborts:
 * - Running AccessibilityService automation loops
 * - Text-To-Speech (TTS) vocalization
 * - Active SpeechRecognizer & microphone audio capture
 * - Pending tool confirmation requests
 * - Resets all context taint flags
 * - Forces Android return to Home launcher
 */
object MaxEmergencyKillSwitch {

    private const val TAG = "MaxEmergencyKillSwitch"

    // Callback invoked when emergency kill switch fires
    var onEmergencyStopTriggered: (() -> Unit)? = null

    fun executeKillSwitch(context: Context, source: String = "HARDWARE_KEY") {
        Log.w(TAG, "🚨 EMERGENCY KILL SWITCH TRIGGERED via: $source")

        try {
            // 1. Terminate all Screen Automations immediately
            ScreenAutomationTracker.cancelAllAutomations("Emergency Kill Switch: $source")

            // 2. Perform Home Action to escape any automated app view
            InshakeAccessibilityService.performGlobalHome()

            // 3. Issue strong physical vibration pattern (Warning pulse)
            vibrateKillSwitchPulse(context)

            // 4. Fire external registered engine callbacks (TTS, Mic, Coroutines)
            onEmergencyStopTriggered?.invoke()

            // 5. Record in security audit log
            MaxActionAuditManager.recordAction(
                context = context,
                toolName = "emergency_kill_switch",
                argumentsJson = "{\"source\":\"$source\"}",
                resultOutput = "Emergency kill switch executed: all automations, TTS, and mic sessions terminated.",
                isSuccess = true,
                isConfirmed = true,
                riskLevel = "HIGH",
                isTainted = false,
                undoActionTag = null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error during kill switch execution: ${e.message}", e)
        }
    }

    private fun vibrateKillSwitchPulse(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 150, 80, 150, 80, 300), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                v?.vibrate(longArrayOf(0, 150, 80, 150, 80, 300), -1)
            }
        } catch (_: Exception) {}
    }
}
