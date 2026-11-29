package com.example.system.max.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log

/**
 * BroadcastReceiver listening for TelephonyManager state transitions
 * (RINGING, OFFHOOK, IDLE) and forwarding them to MaxCallStateDetector.
 */
class MaxPhoneStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "MaxPhoneStateReceiver"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        if (intent.action == TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
            val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

            Log.d(TAG, "Telephony state broadcast received: $stateStr (Number: $incomingNumber)")

            val stateInt = when (stateStr) {
                TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
                TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
                TelephonyManager.EXTRA_STATE_IDLE -> TelephonyManager.CALL_STATE_IDLE
                else -> TelephonyManager.CALL_STATE_IDLE
            }

            MaxCallStateDetector.onCallStateChanged(context, stateInt, incomingNumber)
        }
    }
}
