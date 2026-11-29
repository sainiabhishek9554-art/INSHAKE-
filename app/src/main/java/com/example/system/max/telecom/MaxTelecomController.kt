package com.example.system.max.telecom

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.telecom.TelecomManager
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat

/**
 * Low-level Android Telecom and Audio Controller for MAX.
 * Controls call answering, rejection, ringer silencing, speakerphone, and microphone mute
 * using official Android TelecomManager and AudioManager APIs.
 */
class MaxTelecomController(private val context: Context) {

    companion object {
        private const val TAG = "MaxTelecomController"
    }

    private val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /**
     * Answers an active ringing incoming call using TelecomManager.acceptRingingCall() (Android 8.0+)
     * or fallback media button intent hook.
     */
    fun answerIncomingCall(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hasAnswerPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ANSWER_PHONE_CALLS
            ) == PackageManager.PERMISSION_GRANTED

            if (hasAnswerPerm && telecomManager != null) {
                return try {
                    telecomManager.acceptRingingCall()
                    Log.i(TAG, "Successfully answered call via TelecomManager.acceptRingingCall()")
                    true
                } catch (e: SecurityException) {
                    Log.w(TAG, "SecurityException answering call via TelecomManager: ${e.message}")
                    fallbackAnswerCall()
                } catch (e: Exception) {
                    Log.e(TAG, "Exception answering call via TelecomManager: ${e.message}")
                    fallbackAnswerCall()
                }
            }
        }
        return fallbackAnswerCall()
    }

    /**
     * Rejects or ends the current ringing or active call using TelecomManager.endCall() (Android 9.0+).
     */
    fun rejectOrEndCall(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val hasAnswerPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ANSWER_PHONE_CALLS
            ) == PackageManager.PERMISSION_GRANTED

            if (hasAnswerPerm && telecomManager != null) {
                return try {
                    val ended = telecomManager.endCall()
                    Log.i(TAG, "Call ended via TelecomManager.endCall(): $ended")
                    ended
                } catch (e: SecurityException) {
                    Log.w(TAG, "SecurityException ending call: ${e.message}")
                    fallbackEndCall()
                } catch (e: Exception) {
                    Log.e(TAG, "Exception ending call: ${e.message}")
                    fallbackEndCall()
                }
            }
        }
        return fallbackEndCall()
    }

    /**
     * Silences the ringer for the active incoming call.
     */
    fun silenceRinger(): Boolean {
        return try {
            if (telecomManager != null && ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                telecomManager.silenceRinger()
                Log.i(TAG, "Ringer silenced via TelecomManager.silenceRinger()")
                true
            } else {
                audioManager?.ringerMode = AudioManager.RINGER_MODE_SILENT
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to silence ringer: ${e.message}")
            try {
                audioManager?.ringerMode = AudioManager.RINGER_MODE_SILENT
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Controls speakerphone state during calls.
     */
    fun setSpeakerphone(enabled: Boolean): Boolean {
        return try {
            audioManager?.let { am ->
                am.mode = AudioManager.MODE_IN_CALL
                am.isSpeakerphoneOn = enabled
                Log.i(TAG, "Speakerphone set to: $enabled")
                true
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Error setting speakerphone: ${e.message}")
            false
        }
    }

    /**
     * Controls microphone mute state during calls.
     */
    fun setMicrophoneMute(muted: Boolean): Boolean {
        return try {
            audioManager?.let { am ->
                am.isMicrophoneMute = muted
                Log.i(TAG, "Microphone mute set to: $muted")
                true
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Error setting microphone mute: ${e.message}")
            false
        }
    }

    private fun fallbackAnswerCall(): Boolean {
        return try {
            val downEvent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HEADSETHOOK))
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.sendOrderedBroadcast(downEvent, null)

            val upEvent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_HEADSETHOOK))
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.sendOrderedBroadcast(upEvent, null)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Fallback media button answer failed: ${e.message}")
            false
        }
    }

    private fun fallbackEndCall(): Boolean {
        return try {
            val downEvent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HEADSETHOOK))
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.sendOrderedBroadcast(downEvent, null)
            true
        } catch (e: Exception) {
            false
        }
    }
}
