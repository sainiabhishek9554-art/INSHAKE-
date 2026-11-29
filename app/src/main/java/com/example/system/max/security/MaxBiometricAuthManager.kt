package com.example.system.max.security

import android.content.Context
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Biometric Re-Authentication Manager for Highest-Risk Actions.
 * Enforces hardware-backed Fingerprint / Face ID before executing destructive or financial actions:
 * - Payments & money transfers
 * - Deleting data / purging memories
 * - Sharing files & exporting credentials
 * - Changing security policies or voice-lock thresholds
 *
 * Prevents voice replay attacks from executing destructive operations.
 */
object MaxBiometricAuthManager {

    private const val TAG = "MaxBiometricAuth"

    enum class HighRiskActionCategory(val displayName: String, val subtitle: String) {
        PAYMENT("Financial Transfer / Payment", "Confirm payment authorization via Fingerprint or Face ID"),
        DATA_PURGE("Purge Stored Memories & Data", "Confirm permanent deletion of local encrypted data"),
        FILE_SHARE("Export Sensitive Files", "Confirm authorization to share device files externally"),
        SECURITY_POLICY_CHANGE("Modify Security Settings", "Confirm changes to master security & voice-lock settings")
    }

    /**
     * Checks if hardware biometrics (Fingerprint/Face) are enrolled and available.
     */
    fun canAuthenticate(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Suspends and launches the system BiometricPrompt dialog on the UI thread.
     * Returns true if biometrically authenticated; false if cancelled/failed.
     */
    suspend fun authenticateForHighRiskAction(
        activity: FragmentActivity,
        actionCategory: HighRiskActionCategory,
        actionDetail: String = ""
    ): Boolean = withContext(Dispatchers.Main) {
        val deferred = CompletableDeferred<Boolean>()
        val executor = ContextCompat.getMainExecutor(activity)

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Confirm ${actionCategory.displayName}")
            .setSubtitle(actionCategory.subtitle)
            .setDescription(if (actionDetail.isNotBlank()) actionDetail else "Biometric confirmation required for high-risk action.")
            .setNegativeButtonText("Cancel")
            .build()

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                Log.i(TAG, "Biometric authentication SUCCEEDED for ${actionCategory.name}")
                deferred.complete(true)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Log.w(TAG, "Biometric authentication ERROR ($errorCode): $errString")
                deferred.complete(false)
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Log.w(TAG, "Biometric authentication FAILED (mismatch)")
            }
        }

        try {
            val biometricPrompt = BiometricPrompt(activity, executor, callback)
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch BiometricPrompt: ${e.message}")
            deferred.complete(false)
        }

        return@withContext deferred.await()
    }
}
