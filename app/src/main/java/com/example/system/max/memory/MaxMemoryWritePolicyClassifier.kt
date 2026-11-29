package com.example.system.max.memory

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.regex.Pattern

/**
 * Smart Write-Policy Classifier for MAX Long-Term Memory.
 * Evaluates user interactions to decide if durable facts or confirmed decisions occurred.
 * Strictly avoids storing ephemeral chatter, only saving high-value durable knowledge.
 */
class MaxMemoryWritePolicyClassifier(private val context: Context) {

    companion object {
        private const val TAG = "MaxMemoryWritePolicy"

        // Ephemeral phrases that MUST NOT be stored as memory
        private val EPHEMERAL_PATTERNS = listOf(
            Regex("""^(hi|hello|hey|namaste|good morning|good night|bye|thanks|thank you|ok|theek hai)$""", RegexOption.IGNORE_CASE),
            Regex("""^(what is the time|kya time hua|time batao|aaj ka weather|weather kaisa hai)$""", RegexOption.IGNORE_CASE),
            Regex("""^(volume up|volume down|brightness|flash on|flash off|screenshot)$""", RegexOption.IGNORE_CASE)
        )

        // Durable Fact Extraction Patterns
        private val ALIAS_PATTERNS = listOf(
            Pattern.compile("""(?:mera|meri)?\s*([a-zA-Z\u0900-\u097F]+)\s*(?:hai|ko|ka naam)\s*([a-zA-Z\u0900-\u097F]+)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""([a-zA-Z\u0900-\u097F]+)\s*=\s*([a-zA-Z\u0900-\u097F]+)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""call\s+([a-zA-Z\u0900-\u097F]+)\s+(?:means|is|means to call)\s+([a-zA-Z0-9\s]+)""", Pattern.CASE_INSENSITIVE)
        )

        private val PREFERENCE_PATTERNS = listOf(
            Pattern.compile("""(?:always|hamesha|mujhe pasand hai|i prefer|i like)\s+(.+)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""(?:after|baad me)\s*(\d{1,2}\s*(?:pm|am|bje|baje))\s*(?:always|hamesha)?\s*(.+)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""(?:never|kabhi nahi|don't|mat karna)\s+(.+)""", Pattern.CASE_INSENSITIVE)
        )
    }

    private val encryptedMemoryManager = MaxEncryptedMemoryManager.getInstance(context)
    private val scope = CoroutineScope(Dispatchers.IO)

    /**
     * Inspects a completed user-assistant interaction and decides if memory should be written.
     */
    fun evaluateAndStoreInteraction(
        userPrompt: String,
        assistantReply: String,
        toolActionName: String? = null,
        toolResultSummary: String? = null
    ) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank() || isEphemeral(cleanPrompt)) {
            return
        }

        scope.launch {
            // Check 1: Alias / Relationship Discovery
            val aliasMatch = detectAliasDefinition(cleanPrompt)
            if (aliasMatch != null) {
                encryptedMemoryManager.saveMemory(
                    category = "CONTACT_ALIAS",
                    title = "Alias: ${aliasMatch.first} = ${aliasMatch.second}",
                    detail = "User mapped '${aliasMatch.first}' to '${aliasMatch.second}'.",
                    source = "USER_INTERACTION",
                    tags = listOf("alias", "relationship", aliasMatch.first.lowercase())
                )
                return@launch
            }

            // Check 2: Behavioral / Preference Discovery
            val preferenceMatch = detectPreferenceDefinition(cleanPrompt)
            if (preferenceMatch != null) {
                encryptedMemoryManager.saveMemory(
                    category = "USER_PREFERENCE",
                    title = "Preference: ${preferenceMatch.take(30)}...",
                    detail = preferenceMatch,
                    source = "USER_INTERACTION",
                    tags = listOf("preference", "behavior")
                )
                return@launch
            }

            // Check 3: Confirmed Decision / Rule from Tool Action
            if (toolActionName != null && toolResultSummary != null && isDurableDecision(cleanPrompt, toolActionName)) {
                encryptedMemoryManager.saveMemory(
                    category = "PAST_DECISION",
                    title = "Action Decision: $toolActionName",
                    detail = "Executed '$toolActionName' based on: '$cleanPrompt'. Result: $toolResultSummary",
                    source = "CONFIRMED_DECISION",
                    tags = listOf("decision", toolActionName.lowercase())
                )
            }
        }
    }

    private fun isEphemeral(text: String): Boolean {
        return EPHEMERAL_PATTERNS.any { it.matches(text) }
    }

    private fun detectAliasDefinition(text: String): Pair<String, String>? {
        for (pattern in ALIAS_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val p1 = matcher.group(1)?.trim() ?: ""
                val p2 = matcher.group(2)?.trim() ?: ""
                if (p1.isNotBlank() && p2.isNotBlank() && p1 != p2) {
                    return Pair(p1, p2)
                }
            }
        }
        return null
    }

    private fun detectPreferenceDefinition(text: String): String? {
        for (pattern in PREFERENCE_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val pref = matcher.group(1)?.trim()
                if (!pref.isNullOrBlank() && pref.length > 5) {
                    return text
                }
            }
        }
        return null
    }

    private fun isDurableDecision(prompt: String, toolActionName: String): Boolean {
        val lower = prompt.lowercase()
        return lower.contains("always") || lower.contains("hamesha") ||
                lower.contains("remember") || lower.contains("yaad rakhna") ||
                toolActionName in listOf("set_quiet_hours", "add_vip_contact", "block_number", "auto_reply_rule")
    }
}
