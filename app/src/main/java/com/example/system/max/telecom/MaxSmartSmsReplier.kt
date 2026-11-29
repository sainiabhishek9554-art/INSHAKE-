package com.example.system.max.telecom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Smart Contextual SMS Replier for MAX Call Management.
 * Sends Claude-drafted or preset smart text replies when rejecting calls.
 */
class MaxSmartSmsReplier(private val context: Context) {

    companion object {
        private const val TAG = "MaxSmartSmsReplier"
    }

    /**
     * Sends a smart SMS to the caller after rejecting or screening their call.
     */
    fun sendSmartSms(
        phoneNumber: String,
        message: String
    ): Boolean {
        if (phoneNumber.isBlank() || message.isBlank()) {
            Log.w(TAG, "Cannot send smart SMS: Empty phone number or message")
            return false
        }

        val hasSmsPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasSmsPerm) {
            Log.w(TAG, "SEND_SMS permission not granted. Cannot send SMS to $phoneNumber")
            return false
        }

        return try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager.divideMessage(message)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            }

            Log.i(TAG, "Smart SMS successfully dispatched to $phoneNumber: \"$message\"")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send smart SMS to $phoneNumber: ${e.message}", e)
            false
        }
    }

    /**
     * Generates a context-aware smart reply text.
     */
    fun draftSmartReply(callerName: String, contextReason: String = "busy"): String {
        return when (contextReason.lowercase()) {
            "meeting" -> "Hi $callerName, I am in an important meeting right now. I will call you back as soon as I am free."
            "driving" -> "Hi $callerName, I am currently driving and cannot pick up. Will call you back shortly."
            "busy" -> "Hi $callerName, I am unable to answer right now. I'll get back to you soon."
            else -> "Hi $callerName, unable to take your call at the moment. Please send a message on WhatsApp or SMS."
        }
    }
}
