package com.example.system.max.telecom

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import android.util.Log
import com.example.data.local.MaxCallLogDao
import com.example.data.model.MaxCallLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MaxActiveCallInfo(
    val phoneNumber: String,
    val callerName: String,
    val state: String, // "RINGING", "OFFHOOK", "IDLE"
    val isIncoming: Boolean = true,
    val ringingStartedAt: Long = System.currentTimeMillis(),
    val callConnectedAt: Long? = null
)

/**
 * Real-time Call State Coordinator for MAX.
 * Detects ringing calls, resolves contact names, triggers spoken announcements,
 * tracks call duration, and logs call records.
 */
object MaxCallStateDetector {
    private const val TAG = "MaxCallStateDetector"

    private val _activeCallInfo = MutableStateFlow<MaxActiveCallInfo?>(null)
    val activeCallInfo: StateFlow<MaxActiveCallInfo?> = _activeCallInfo.asStateFlow()

    private var callLogDao: MaxCallLogDao? = null
    private var speechAnnouncer: ((String, String) -> Unit)? = null
    private var receptionistController: MaxAiReceptionistController? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun initialize(dao: MaxCallLogDao, announcer: (String, String) -> Unit) {
        callLogDao = dao
        speechAnnouncer = announcer
    }

    fun setReceptionistController(controller: MaxAiReceptionistController) {
        receptionistController = controller
    }

    private fun ensureReceptionistController(context: Context): MaxAiReceptionistController {
        val existing = receptionistController
        if (existing != null) return existing

        val db = com.example.data.local.AppDatabase.getDatabase(context.applicationContext)
        val telecom = MaxTelecomController(context.applicationContext)
        val newController = MaxAiReceptionistController(
            context = context.applicationContext,
            telecomController = telecom,
            callLogDao = db.maxCallLogDao(),
            speechNarrator = { text, lang ->
                speechAnnouncer?.invoke(text, lang)
            }
        )
        receptionistController = newController
        return newController
    }

    /**
     * Called by MaxPhoneStateReceiver when telephony state changes.
     */
    fun onCallStateChanged(
        context: Context,
        state: Int,
        incomingNumber: String?
    ) {
        val number = incomingNumber ?: _activeCallInfo.value?.phoneNumber ?: ""
        Log.d(TAG, "onCallStateChanged: state=$state, number=$number")

        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                val callerName = resolveContactName(context, number)
                val callInfo = MaxActiveCallInfo(
                    phoneNumber = number,
                    callerName = callerName,
                    state = "RINGING",
                    ringingStartedAt = System.currentTimeMillis()
                )
                _activeCallInfo.value = callInfo

                // Spoken Caller Announcement
                val announcementText = if (callerName.isNotBlank() && callerName != number) {
                    "$callerName is calling. AI Receptionist active."
                } else if (number.isNotBlank()) {
                    "Incoming call from $number. AI Receptionist active."
                } else {
                    "Incoming call from unknown number. AI Receptionist active."
                }

                scope.launch(Dispatchers.Main) {
                    speechAnnouncer?.invoke(announcementText, "en-IN")
                }

                // 🚀 Trigger AI Receptionist Call Handling Workflow
                scope.launch(Dispatchers.IO) {
                    try {
                        ensureReceptionistController(context).onIncomingCallReceived(number, callerName)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error triggering AI Receptionist workflow: ${e.message}")
                    }
                }
            }

            TelephonyManager.CALL_STATE_OFFHOOK -> {
                val current = _activeCallInfo.value
                if (current != null) {
                    _activeCallInfo.value = current.copy(
                        state = "OFFHOOK",
                        callConnectedAt = System.currentTimeMillis()
                    )
                } else {
                    val callerName = resolveContactName(context, number)
                    _activeCallInfo.value = MaxActiveCallInfo(
                        phoneNumber = number,
                        callerName = callerName,
                        state = "OFFHOOK",
                        isIncoming = false,
                        callConnectedAt = System.currentTimeMillis()
                    )
                }
            }

            TelephonyManager.CALL_STATE_IDLE -> {
                val current = _activeCallInfo.value
                if (current != null) {
                    val durationSeconds = if (current.callConnectedAt != null) {
                        ((System.currentTimeMillis() - current.callConnectedAt) / 1000).toInt()
                    } else {
                        0
                    }

                    val callType = when {
                        current.callConnectedAt != null -> "ANSWERED"
                        current.isIncoming -> "MISSED"
                        else -> "OUTGOING"
                    }

                    // Save Call Log Record to Room database
                    scope.launch {
                        try {
                            callLogDao?.insertCallLog(
                                MaxCallLogEntity(
                                    callerName = current.callerName,
                                    phoneNumber = current.phoneNumber,
                                    callType = callType,
                                    timestamp = System.currentTimeMillis(),
                                    durationSeconds = durationSeconds,
                                    summaryOutcome = "$callType call with ${current.callerName} (${durationSeconds}s duration)"
                                )
                            )
                        } catch (e: Exception) {
                            Log.w(TAG, "Error saving call log record: ${e.message}")
                        }
                    }
                }
                _activeCallInfo.value = null
            }
        }
    }

    /**
     * Called by MaxCallScreeningService when a call is screened.
     */
    fun onCallScreened(
        context: Context,
        phoneNumber: String,
        displayName: String
    ) {
        Log.d(TAG, "onCallScreened: number=$phoneNumber, displayName=$displayName")
        val callInfo = MaxActiveCallInfo(
            phoneNumber = phoneNumber,
            callerName = displayName,
            state = "RINGING",
            ringingStartedAt = System.currentTimeMillis()
        )
        _activeCallInfo.value = callInfo

        scope.launch(Dispatchers.IO) {
            try {
                ensureReceptionistController(context).onIncomingCallReceived(phoneNumber, displayName)
            } catch (e: Exception) {
                Log.e(TAG, "Error triggering AI Receptionist on call screened: ${e.message}")
            }
        }
    }

    /**
     * Resolves contact display name from Android Contacts Provider.
     */
    fun resolveContactName(context: Context, phoneNumber: String): String {
        if (phoneNumber.isBlank()) return "Unknown Caller"
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            val projection = arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME)
            val cursor = context.contentResolver.query(uri, projection, null, null, null)
            val name = cursor?.use {
                if (it.moveToFirst()) {
                    it.getString(it.getColumnIndexOrThrow(ContactsContract.PhoneLookup.DISPLAY_NAME))
                } else {
                    null
                }
            }
            name ?: phoneNumber
        } catch (e: Exception) {
            Log.w(TAG, "Error resolving contact name for $phoneNumber: ${e.message}")
            phoneNumber
        }
    }
}
