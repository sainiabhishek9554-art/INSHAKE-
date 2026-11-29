package com.example.system.max.proactive

import android.content.Context
import android.util.Log
import com.example.system.max.memory.MaxPersonalMemoryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Proactive Trigger Category.
 * MAX may speak first ONLY for allowed high-value events.
 */
enum class ProactiveTriggerType {
    UPCOMING_EVENT,       // Event starting within 15 minutes
    VIP_UNREAD_MESSAGE,   // Unread message from VIP contact (alias/memory)
    MISSED_CALL_FOLLOWUP  // Recent missed call requiring callback suggestion
}

data class ProactiveEvent(
    val type: ProactiveTriggerType,
    val title: String,
    val messageText: String,
    val senderOrContact: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class ProactiveCheckResult(
    val shouldSpeak: Boolean,
    val reason: String,
    val promptText: String? = null
)

class MaxProactiveAssistantEngine(private val context: Context) {

    companion object {
        private const val TAG = "MaxProactiveEngine"
        const val DEFAULT_DAILY_PROACTIVE_CAP = 3
        @Volatile private var instance: MaxProactiveAssistantEngine? = null

        fun getInstance(context: Context): MaxProactiveAssistantEngine {
            return instance ?: synchronized(this) {
                instance ?: MaxProactiveAssistantEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private val memoryManager = MaxPersonalMemoryManager.getInstance(context)
    val patternEngine = MaxPatternSuggestionEngine.getInstance(context)

    private val _dailyCount = MutableStateFlow(0)
    val dailyCount: StateFlow<Int> = _dailyCount.asStateFlow()

    private var lastCapResetDay: String = getTodayDateString()

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun checkResetDailyCap() {
        val today = getTodayDateString()
        if (today != lastCapResetDay) {
            _dailyCount.value = 0
            lastCapResetDay = today
            Log.d(TAG, "Reset daily proactive count cap for new day: $today")
        }
    }

    /**
     * Evaluates whether MAX is allowed to speak first for a given event.
     */
    fun evaluateProactiveEvent(event: ProactiveEvent): ProactiveCheckResult {
        checkResetDailyCap()

        // 1. Enforce Quiet Hours
        if (memoryManager.isInQuietHours()) {
            return ProactiveCheckResult(
                shouldSpeak = false,
                reason = "Suppressed: Device is currently in Quiet Hours (${memoryManager.preferences.value.quietHoursStart}:00 to ${memoryManager.preferences.value.quietHoursEnd}:00)."
            )
        }

        val effectiveCap = patternEngine.dailyCap.value

        // 2. Enforce Daily Cap
        if (_dailyCount.value >= effectiveCap) {
            return ProactiveCheckResult(
                shouldSpeak = false,
                reason = "Suppressed: Daily proactive speech cap ($effectiveCap/day) reached."
            )
        }

        // 3. Category Validation & Specific Conditions
        return when (event.type) {
            ProactiveTriggerType.UPCOMING_EVENT -> {
                _dailyCount.value += 1
                ProactiveCheckResult(
                    shouldSpeak = true,
                    reason = "Upcoming event alert permitted.",
                    promptText = "MAX Alert: You have '${event.title}' coming up shortly."
                )
            }
            ProactiveTriggerType.VIP_UNREAD_MESSAGE -> {
                val contact = event.senderOrContact ?: ""
                val isVip = memoryManager.isVipContact(contact)
                if (isVip) {
                    _dailyCount.value += 1
                    val resolvedName = memoryManager.resolveAlias(contact)
                    ProactiveCheckResult(
                        shouldSpeak = true,
                        reason = "VIP contact message alert permitted.",
                        promptText = "MAX Alert: Important message from VIP contact $resolvedName: '${event.messageText}'"
                    )
                } else {
                    ProactiveCheckResult(
                        shouldSpeak = false,
                        reason = "Suppressed: Sender '$contact' is not marked as VIP in personal memory."
                    )
                }
            }
            ProactiveTriggerType.MISSED_CALL_FOLLOWUP -> {
                _dailyCount.value += 1
                val contact = event.senderOrContact ?: "Unknown"
                val resolvedName = memoryManager.resolveAlias(contact)
                ProactiveCheckResult(
                    shouldSpeak = true,
                    reason = "Missed call follow-up permitted.",
                    promptText = "MAX Alert: You missed a call from $resolvedName. Would you like me to call back?"
                )
            }
        }
    }

    fun getDailyCapRemaining(): Int {
        checkResetDailyCap()
        return (patternEngine.dailyCap.value - _dailyCount.value).coerceAtLeast(0)
    }
}
