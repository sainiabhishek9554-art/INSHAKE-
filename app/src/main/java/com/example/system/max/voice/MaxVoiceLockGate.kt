package com.example.system.max.voice

import android.content.Context
import android.util.Log
import com.example.system.VoiceBiometricManager
import com.example.system.max.core.MaxRiskLevel

/**
 * Gatekeeper for Voice-Lock Speaker Verification.
 * Enforces speaker biometric identity checks for high-risk actions (Calls, Messages, Payments)
 * while letting read-only actions run friction-free.
 */
class MaxVoiceLockGate(private val context: Context) {

    companion object {
        private const val TAG = "MaxVoiceLockGate"
    }

    private val biometricManager: VoiceBiometricManager = VoiceBiometricManager.getInstance(context)

    /**
     * Checks if the current command is authorized given its risk level and speaker verification state.
     */
    fun checkAuthorization(
        riskLevel: MaxRiskLevel,
        callerVoiceVerified: Boolean,
        actionName: String = "this action"
    ): Pair<Boolean, String> {
        val isVoiceLockActive = biometricManager.isVoiceLockEnabled.value
        val hasEnrolledProfiles = biometricManager.enrolledProfiles.value.isNotEmpty()

        // If voice lock is disabled or no profiles are enrolled, allow execution
        if (!isVoiceLockActive || !hasEnrolledProfiles) {
            return Pair(true, "Authorized (Voice-lock inactive).")
        }

        // Read-only and low-risk actions run without gatekeeping
        if (riskLevel == MaxRiskLevel.READ_ONLY || riskLevel == MaxRiskLevel.LOW) {
            return Pair(true, "Authorized (Low risk operation).")
        }

        // High risk / destructive actions require verified voice biometric
        if (callerVoiceVerified) {
            return Pair(true, "Authorized (Speaker voice verified).")
        }

        val reason = "🔒 **Voice-Lock Security**: Speaker voice could not be verified for $actionName. Please speak using your enrolled voice or authenticate in INSHAKE."
        Log.w(TAG, "Blocked $actionName due to unverified voiceprint.")
        return Pair(false, reason)
    }

    /**
     * Returns whether Voice-Lock is currently enabled and enrolled.
     */
    fun isVoiceLockSecured(): Boolean {
        return biometricManager.isVoiceLockEnabled.value && biometricManager.enrolledProfiles.value.isNotEmpty()
    }

    /**
     * Returns the active enrolled profile name.
     */
    fun getEnrolledProfileName(): String {
        return biometricManager.enrolledProfiles.value.firstOrNull()?.name ?: "Owner"
    }
}
