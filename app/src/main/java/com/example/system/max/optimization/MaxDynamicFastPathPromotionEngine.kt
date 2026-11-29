package com.example.system.max.optimization

import android.content.Context
import android.util.Log
import com.example.system.max.matcher.MaxFastIntentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

/**
 * Self-Learning Dynamic Fast-Path Promotion Engine for MAX.
 * Tracks user phrasing frequency and automatically promotes repeated free-form commands
 * (e.g. "light jalao" -> TORCH_ON) into the zero-latency on-device fast-path dictionary
 * after 3 consistent resolutions, permanently bypassing the LLM API for those phrases.
 */
class MaxDynamicFastPathPromotionEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxDynamicFastPath"
        private const val PROMOTED_RULES_FILE = "max_promoted_fast_path.json"
        private const val PROMOTION_THRESHOLD = 3 // 3 occurrences promote to fast path

        @Volatile
        private var instance: MaxDynamicFastPathPromotionEngine? = null

        fun getInstance(context: Context): MaxDynamicFastPathPromotionEngine {
            return instance ?: synchronized(this) {
                instance ?: MaxDynamicFastPathPromotionEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    // In-memory frequency tracker: Normalized Phrase -> (IntentType -> Count)
    private val phraseFrequencyMap = mutableMapOf<String, MutableMap<String, Int>>()

    // Persisted Promoted Fast-Path Rules: Normalized Phrase -> IntentType
    private val _promotedRules = MutableStateFlow<Map<String, String>>(emptyMap())
    val promotedRules: StateFlow<Map<String, String>> = _promotedRules.asStateFlow()

    init {
        loadPromotedRules()
    }

    /**
     * Checks if a user command matches a dynamically learned fast-path rule.
     */
    fun matchPromotedRule(command: String): MaxFastIntentType? {
        val normalized = normalizePhrase(command)
        val intentName = _promotedRules.value[normalized] ?: return null
        return try {
            MaxFastIntentType.valueOf(intentName)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Records a successful LLM tool resolution and checks if phrase should be promoted.
     */
    @Synchronized
    fun recordResolution(command: String, resolvedIntentType: MaxFastIntentType) {
        if (resolvedIntentType == MaxFastIntentType.NONE) return
        val normalized = normalizePhrase(command)
        if (normalized.length < 3) return

        // Already promoted
        if (_promotedRules.value.containsKey(normalized)) return

        val intentMap = phraseFrequencyMap.getOrPut(normalized) { mutableMapOf() }
        val count = intentMap.getOrDefault(resolvedIntentType.name, 0) + 1
        intentMap[resolvedIntentType.name] = count

        Log.d(TAG, "Recorded phrase '$normalized' -> ${resolvedIntentType.name} (Count: $count / $PROMOTION_THRESHOLD)")

        if (count >= PROMOTION_THRESHOLD) {
            promotePhrase(normalized, resolvedIntentType.name)
        }
    }

    /**
     * Records user feedback (thumbs up / down) on a command/response.
     * Positive feedback accelerates promotion or reinforces existing rules.
     * Negative feedback immediately removes/demotes the rule so the command falls back to full LLM processing.
     * NOTE: Safety risk policies and confirmation barriers remain strictly immutable.
     */
    @Synchronized
    fun recordFeedback(command: String, isPositive: Boolean) {
        val normalized = normalizePhrase(command)
        if (normalized.isBlank()) return

        if (!isPositive) {
            // Demote / remove phrase from promoted rules if it was promoted
            if (_promotedRules.value.containsKey(normalized)) {
                val updated = _promotedRules.value.toMutableMap()
                updated.remove(normalized)
                _promotedRules.value = updated
                persistPromotedRules()
                Log.w(TAG, "Demoted/removed fast-path rule for '$normalized' due to negative user feedback.")
            }
            // Clear or reset frequency count
            phraseFrequencyMap.remove(normalized)
        } else {
            // Reinforce positive count
            val intentMap = phraseFrequencyMap.getOrPut(normalized) { mutableMapOf() }
            val highestIntent = intentMap.maxByOrNull { it.value }?.key
            if (highestIntent != null) {
                intentMap[highestIntent] = (intentMap[highestIntent] ?: 0) + 2
                if ((intentMap[highestIntent] ?: 0) >= PROMOTION_THRESHOLD && !_promotedRules.value.containsKey(normalized)) {
                    promotePhrase(normalized, highestIntent)
                }
            }
        }
    }

    private fun promotePhrase(phrase: String, intentName: String) {
        val updated = _promotedRules.value.toMutableMap()
        updated[phrase] = intentName
        _promotedRules.value = updated
        persistPromotedRules()
        Log.i(TAG, "🚀 PROMOTED PHRASE TO ZERO-LATENCY FAST-PATH: '$phrase' -> $intentName")
    }

    private fun normalizePhrase(phrase: String): String {
        return phrase.lowercase()
            .replace(Regex("""[^a-zA-Z0-9\u0900-\u097F\s]"""), "")
            .trim()
    }

    private fun persistPromotedRules() {
        try {
            val root = JSONObject()
            _promotedRules.value.forEach { (phrase, intent) ->
                root.put(phrase, intent)
            }
            File(context.filesDir, PROMOTED_RULES_FILE).writeText(root.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save promoted fast-path rules: ${e.message}")
        }
    }

    private fun loadPromotedRules() {
        try {
            val file = File(context.filesDir, PROMOTED_RULES_FILE)
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val loaded = mutableMapOf<String, String>()
            root.keys().forEach { phrase ->
                loaded[phrase] = root.getString(phrase)
            }
            _promotedRules.value = loaded
            Log.i(TAG, "Loaded ${loaded.size} dynamically promoted fast-path rules.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load promoted fast-path rules: ${e.message}")
        }
    }
}
