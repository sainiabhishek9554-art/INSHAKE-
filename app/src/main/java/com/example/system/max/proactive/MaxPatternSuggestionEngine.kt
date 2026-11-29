package com.example.system.max.proactive

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.system.max.memory.MaxPersonalMemoryManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * State of a proactive pattern suggestion.
 */
enum class SuggestionStatus {
    PENDING,
    ACCEPTED,
    DECLINED
}

/**
 * A Proactive Pattern Suggestion generated from repeated user behavior.
 */
data class PatternSuggestion(
    val id: String,
    val patternType: String,
    val title: String,
    val suggestionPrompt: String,
    val detectedFrequency: Int,
    val actionPayloadJson: String,
    val status: SuggestionStatus = SuggestionStatus.PENDING,
    val createdTimestamp: Long = System.currentTimeMillis()
)

/**
 * Behavioral Event Logged for Pattern Mining.
 */
data class BehavioralEvent(
    val eventType: String,
    val hourOfDay: Int,
    val target: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Pattern-based Proactive Suggestion Engine for MAX.
 * 1. Analyzes repeated user behavior (e.g., silencing calls between 2-4pm daily, turning on battery saver at low battery).
 * 2. Surfaces automation suggestions ONCE.
 * 3. Permanently remembers and NEVER repeats declined suggestions.
 * 4. Strictly respects daily proactive suggestion caps (configurable, default: 3).
 */
class MaxPatternSuggestionEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxPatternEngine"
        private const val PREFS_NAME = "max_pattern_suggestions_prefs"
        private const val KEY_DECLINED_PATTERNS = "declined_pattern_ids"
        private const val KEY_ACCEPTED_PATTERNS = "accepted_pattern_ids"
        private const val KEY_DAILY_SUGGESTION_CAP = "daily_suggestion_cap"
        private const val KEY_DAILY_SUGGESTIONS_TODAY = "daily_suggestions_count"
        private const val KEY_LAST_DATE = "last_suggestion_date"
        private const val KEY_BEHAVIOR_HISTORY = "behavior_event_history"

        const val DEFAULT_DAILY_CAP = 3
        private const val REPEATED_BEHAVIOR_THRESHOLD = 3

        @Volatile
        private var instance: MaxPatternSuggestionEngine? = null

        fun getInstance(context: Context): MaxPatternSuggestionEngine {
            return instance ?: synchronized(this) {
                instance ?: MaxPatternSuggestionEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _pendingSuggestions = MutableStateFlow<List<PatternSuggestion>>(emptyList())
    val pendingSuggestions: StateFlow<List<PatternSuggestion>> = _pendingSuggestions.asStateFlow()

    private val _dailyCap = MutableStateFlow(prefs.getInt(KEY_DAILY_SUGGESTION_CAP, DEFAULT_DAILY_CAP))
    val dailyCap: StateFlow<Int> = _dailyCap.asStateFlow()

    private val _suggestionsShownToday = MutableStateFlow(0)
    val suggestionsShownToday: StateFlow<Int> = _suggestionsShownToday.asStateFlow()

    private val declinedPatternIds = mutableSetOf<String>()
    private val acceptedPatternIds = mutableSetOf<String>()
    private val recentBehaviorHistory = mutableListOf<BehavioralEvent>()

    init {
        loadPersistedState()
    }

    private fun loadPersistedState() {
        declinedPatternIds.addAll(prefs.getStringSet(KEY_DECLINED_PATTERNS, emptySet()) ?: emptySet())
        acceptedPatternIds.addAll(prefs.getStringSet(KEY_ACCEPTED_PATTERNS, emptySet()) ?: emptySet())

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastDate = prefs.getString(KEY_LAST_DATE, "")
        if (lastDate == today) {
            _suggestionsShownToday.value = prefs.getInt(KEY_DAILY_SUGGESTIONS_TODAY, 0)
        } else {
            _suggestionsShownToday.value = 0
            prefs.edit().putString(KEY_LAST_DATE, today).putInt(KEY_DAILY_SUGGESTIONS_TODAY, 0).apply()
        }

        // Load historical behavior events
        try {
            val jsonArrayStr = prefs.getString(KEY_BEHAVIOR_HISTORY, "[]") ?: "[]"
            val array = JSONArray(jsonArrayStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                recentBehaviorHistory.add(
                    BehavioralEvent(
                        eventType = obj.getString("eventType"),
                        hourOfDay = obj.getInt("hourOfDay"),
                        target = if (obj.has("target")) obj.getString("target") else null,
                        timestamp = obj.getLong("timestamp")
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load behavior history: ${e.message}")
        }
    }

    fun setDailyCap(newCap: Int) {
        val validCap = newCap.coerceIn(1, 10)
        _dailyCap.value = validCap
        prefs.edit().putInt(KEY_DAILY_SUGGESTION_CAP, validCap).apply()
    }

    /**
     * Records an action or user behavior event (e.g. manual silencing during 2-4 PM, turning on flashlight at night).
     */
    fun recordBehaviorEvent(eventType: String, target: String? = null) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val event = BehavioralEvent(eventType = eventType, hourOfDay = hour, target = target)

        synchronized(recentBehaviorHistory) {
            recentBehaviorHistory.add(event)
            // Keep last 100 events
            if (recentBehaviorHistory.size > 100) {
                recentBehaviorHistory.removeAt(0)
            }
            saveBehaviorHistory()
        }

        // Run pattern detection
        detectPatterns()
    }

    /**
     * Pattern mining algorithm over recorded user behavioral telemetry.
     */
    private fun detectPatterns() {
        scope.launch {
            if (_suggestionsShownToday.value >= _dailyCap.value) {
                Log.d(TAG, "Daily proactive suggestion cap reached (${_suggestionsShownToday.value}/${_dailyCap.value}).")
                return@launch
            }

            val newSuggestions = mutableListOf<PatternSuggestion>()

            // Pattern 1: Silence calls during specific afternoon / evening window (e.g. 14:00 - 16:00 / 2-4 PM)
            val silenceAfternoonCount = synchronized(recentBehaviorHistory) {
                recentBehaviorHistory.count { it.eventType == "SILENCE_UNKNOWN_CALL" && it.hourOfDay in 14..16 }
            }
            val pattern1Id = "pattern_auto_silence_2_4pm"
            if (silenceAfternoonCount >= REPEATED_BEHAVIOR_THRESHOLD &&
                !declinedPatternIds.contains(pattern1Id) &&
                !acceptedPatternIds.contains(pattern1Id)
            ) {
                newSuggestions.add(
                    PatternSuggestion(
                        id = pattern1Id,
                        patternType = "CALL_AUTOMATION",
                        title = "Auto-Silence Unknown Calls (2-4 PM)",
                        suggestionPrompt = "Want me to auto-silence unknown numbers between 2:00 PM and 4:00 PM daily?",
                        detectedFrequency = silenceAfternoonCount,
                        actionPayloadJson = """{"action":"SET_QUIET_HOURS","startHour":14,"endHour":16,"target":"UNKNOWN_CALLS"}"""
                    )
                )
            }

            // Pattern 2: Flashlight at night (22:00 - 05:00)
            val nightFlashlightCount = synchronized(recentBehaviorHistory) {
                recentBehaviorHistory.count { it.eventType == "TORCH_ON" && (it.hourOfDay >= 22 || it.hourOfDay <= 5) }
            }
            val pattern2Id = "pattern_night_flashlight_shortcut"
            if (nightFlashlightCount >= REPEATED_BEHAVIOR_THRESHOLD &&
                !declinedPatternIds.contains(pattern2Id) &&
                !acceptedPatternIds.contains(pattern2Id)
            ) {
                newSuggestions.add(
                    PatternSuggestion(
                        id = pattern2Id,
                        patternType = "QUICK_SHORTCUT",
                        title = "Night Flashlight Auto-Prompt",
                        suggestionPrompt = "You often turn on the flashlight at night. Want me to offer a one-tap quick torch widget after 10 PM?",
                        detectedFrequency = nightFlashlightCount,
                        actionPayloadJson = """{"action":"ENABLE_NIGHT_TORCH_SHORTCUT"}"""
                    )
                )
            }

            // Pattern 3: Battery Saver on Low Battery
            val batterySaverCount = synchronized(recentBehaviorHistory) {
                recentBehaviorHistory.count { it.eventType == "ENABLE_BATTERY_SAVER" }
            }
            val pattern3Id = "pattern_auto_battery_saver"
            if (batterySaverCount >= REPEATED_BEHAVIOR_THRESHOLD &&
                !declinedPatternIds.contains(pattern3Id) &&
                !acceptedPatternIds.contains(pattern3Id)
            ) {
                newSuggestions.add(
                    PatternSuggestion(
                        id = pattern3Id,
                        patternType = "ENERGY_OPTIMIZATION",
                        title = "Auto Battery Saver",
                        suggestionPrompt = "Want MAX to automatically trigger Battery Saver when your battery drops below 20%?",
                        detectedFrequency = batterySaverCount,
                        actionPayloadJson = """{"action":"AUTO_BATTERY_SAVER","threshold":20}"""
                    )
                )
            }

            if (newSuggestions.isNotEmpty()) {
                _pendingSuggestions.value = newSuggestions
            }
        }
    }

    /**
     * User accepts a suggestion:
     * - Records as accepted.
     * - Increments today's suggestions shown counter.
     * - Creates corresponding automation rule in MaxPersonalMemoryManager.
     */
    fun acceptSuggestion(suggestionId: String) {
        val suggestion = _pendingSuggestions.value.find { it.id == suggestionId } ?: return
        acceptedPatternIds.add(suggestionId)
        prefs.edit().putStringSet(KEY_ACCEPTED_PATTERNS, acceptedPatternIds).apply()

        incrementDailyCount()

        // Create persistent automation / memory rule
        scope.launch {
            val memoryManager = com.example.system.max.memory.MaxEncryptedMemoryManager.getInstance(context)
            memoryManager.saveMemory(
                category = "SYSTEM_RULE",
                title = "Automation: ${suggestion.title}",
                detail = "User accepted proactive automation: ${suggestion.suggestionPrompt}",
                source = "CONFIRMED_DECISION"
            )
        }

        _pendingSuggestions.value = _pendingSuggestions.value.filter { it.id != suggestionId }
        Log.i(TAG, "Accepted proactive suggestion '$suggestionId'. Automation rule persisted.")
    }

    /**
     * User declines a suggestion:
     * - Records as permanently declined.
     * - NEVER suggests this pattern again.
     * - Increments today's suggestions counter.
     */
    fun declineSuggestion(suggestionId: String) {
        declinedPatternIds.add(suggestionId)
        prefs.edit().putStringSet(KEY_DECLINED_PATTERNS, declinedPatternIds).apply()

        incrementDailyCount()

        _pendingSuggestions.value = _pendingSuggestions.value.filter { it.id != suggestionId }
        Log.i(TAG, "Declined proactive suggestion '$suggestionId'. Permanently suppressed.")
    }

    private fun incrementDailyCount() {
        val count = _suggestionsShownToday.value + 1
        _suggestionsShownToday.value = count
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs.edit().putString(KEY_LAST_DATE, today).putInt(KEY_DAILY_SUGGESTIONS_TODAY, count).apply()
    }

    private fun saveBehaviorHistory() {
        try {
            val array = JSONArray()
            synchronized(recentBehaviorHistory) {
                recentBehaviorHistory.forEach { event ->
                    val obj = JSONObject().apply {
                        put("eventType", event.eventType)
                        put("hourOfDay", event.hourOfDay)
                        put("timestamp", event.timestamp)
                        event.target?.let { put("target", it) }
                    }
                    array.put(obj)
                }
            }
            prefs.edit().putString(KEY_BEHAVIOR_HISTORY, array.toString()).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save behavior history: ${e.message}")
        }
    }
}
