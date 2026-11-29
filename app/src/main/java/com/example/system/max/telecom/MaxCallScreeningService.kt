package com.example.system.max.telecom

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * User-configurable rules for CallScreeningService.
 */
data class MaxCallScreeningRules(
    val isEnabled: Boolean = true,
    val contactsOnly: Boolean = false,
    val silenceUnknownNumbers: Boolean = false,
    val blockSpamNumbers: Boolean = true,
    val dndHoursActive: Boolean = false,
    val vipWhitelistNumbers: Set<String> = emptySet()
)

/**
 * Android official CallScreeningService for MAX AI Receptionist.
 * Performs intelligent call screening, spam filtering, unknown caller identification,
 * contact name resolution, and ringer silencing for MAX Call Receptionist Mode.
 */
@RequiresApi(Build.VERSION_CODES.N)
class MaxCallScreeningService : CallScreeningService() {

    companion object {
        private const val TAG = "MaxCallScreeningService"

        private val _screeningRules = MutableStateFlow(MaxCallScreeningRules())
        val screeningRules: StateFlow<MaxCallScreeningRules> = _screeningRules.asStateFlow()

        fun updateRules(newRules: MaxCallScreeningRules) {
            _screeningRules.value = newRules
            Log.d(TAG, "Updated screening rules: $newRules")
        }

        private val _screenedCallsCount = MutableStateFlow(0)
        val screenedCallsCount: StateFlow<Int> = _screenedCallsCount.asStateFlow()

        private val _lastScreenedCaller = MutableStateFlow<String?>(null)
        val lastScreenedCaller: StateFlow<String?> = _lastScreenedCaller.asStateFlow()

        /**
         * Checks if the app holds the system ROLE_CALL_SCREENING (Android 10+ / API 29+).
         */
        fun isCallScreeningRoleHeld(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
            } else {
                true
            }
        }

        /**
         * Creates an Intent to prompt the user to grant the Call Screening role (Android 10+ / API 29+).
         */
        fun createRequestRoleIntent(context: Context): Intent? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                if (roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                } else null
            } else null
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            return
        }

        val rawHandle = callDetails.handle
        val phoneNumber = rawHandle?.schemeSpecificPart ?: ""
        val receptionistSettings = MaxReceptionistSettings.getInstance(applicationContext)
        val receptionistConfig = receptionistSettings.config.value
        val rules = _screeningRules.value

        Log.d(TAG, "Screening incoming call from: $phoneNumber (Receptionist Enabled: ${receptionistConfig.isEnabled})")

        serviceScope.launch {
            val contactName = resolveContactName(applicationContext, phoneNumber, callDetails)
            val displayName = if (contactName.isNotBlank()) contactName else (callDetails.callerDisplayName ?: phoneNumber)
            val isContact = contactName.isNotBlank() && contactName != phoneNumber
            val isVip = receptionistSettings.isVipNumber(phoneNumber) || rules.vipWhitelistNumbers.contains(phoneNumber)
            val isPotentialSpam = isNumberSpam(callDetails, phoneNumber)

            _lastScreenedCaller.value = displayName

            val responseBuilder = CallResponse.Builder()
            var shouldReject = false
            var shouldSilence = false

            // Rule 1: Auto-Reject Spam Numbers
            if ((receptionistConfig.autoRejectSpam || rules.blockSpamNumbers) && isPotentialSpam && !isVip && !isContact) {
                Log.i(TAG, "Auto-rejecting spam call from: $phoneNumber ($displayName)")
                shouldReject = true
            }
            // Rule 2: VIP always allowed and prioritized
            else if (isVip) {
                Log.i(TAG, "Caller $phoneNumber ($displayName) is VIP. Allowing call.")
                if (receptionistConfig.isEnabled) {
                    // Silence call so MAX speech is clear to the boss
                    shouldSilence = true
                }
            }
            // Rule 3: Contacts Only Mode
            else if ((receptionistConfig.contactsOnlyMode || rules.contactsOnly) && !isContact) {
                Log.i(TAG, "Contacts Only mode active: Silencing/Rejecting non-contact $phoneNumber")
                shouldSilence = true
            }
            // Rule 4: Receptionist Mode is ACTIVE
            else if (receptionistConfig.isEnabled) {
                Log.i(TAG, "Call Receptionist Active: Silencing ringer so MAX can talk to Boss cleanly.")
                shouldSilence = true
            }

            if (shouldReject) {
                responseBuilder
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(true)

                _screenedCallsCount.value = _screenedCallsCount.value + 1
            } else if (shouldSilence) {
                responseBuilder
                    .setSilenceCall(true)
                    .setSkipNotification(false)
            }

            respondToCall(callDetails, responseBuilder.build())

            // Notify MAX Call State Coordinator of screened incoming call details
            if (!shouldReject) {
                MaxCallStateDetector.onCallScreened(applicationContext, phoneNumber, displayName)
            }
        }
    }

    /**
     * Resolves contact name from system contacts or Call.Details.
     */
    private fun resolveContactName(context: Context, phoneNumber: String, callDetails: Call.Details): String {
        if (phoneNumber.isBlank()) {
            return callDetails.callerDisplayName ?: ""
        }
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )
            val name = cursor?.use {
                if (it.moveToFirst()) {
                    val idx = it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    if (idx >= 0) it.getString(idx) else null
                } else null
            }
            name ?: (callDetails.callerDisplayName ?: phoneNumber)
        } catch (e: Exception) {
            Log.w(TAG, "Error looking up contact for screening: ${e.message}")
            callDetails.callerDisplayName ?: phoneNumber
        }
    }

    /**
     * Checks if the call is flagged as spam or telemarketer.
     */
    private fun isNumberSpam(callDetails: Call.Details, phoneNumber: String): Boolean {
        // Android 11+ (API 30+) caller number verification status & spam indication (2 = STATUS_FAILED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                if (callDetails.callerNumberVerificationStatus == 2) {
                    return true
                }
            } catch (_: Exception) {}
        }
        // Check for common spam number prefixes or invalid short patterns
        val clean = phoneNumber.replace(Regex("[^0-9+]"), "")
        if (clean.startsWith("+140") || clean.startsWith("+1800999") || clean.startsWith("140")) {
            return true
        }
        return false
    }
}

