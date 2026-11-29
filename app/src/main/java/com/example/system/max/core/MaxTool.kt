package com.example.system.max.core

import android.content.Context
import org.json.JSONObject

/**
 * Risk level of an operation performed by MAX.
 * - READ_ONLY: Screen reading, status checks, notifications querying. (No confirmation needed)
 * - LOW: Launching apps, switching hardware toggles (torch, wifi, volume). (No confirmation needed)
 * - MEDIUM: Answering calls, drafting messages, liking posts. (Spoken confirmation optional/per setting)
 * - HIGH: Calling new numbers, sending messages/comments, rejecting calls with SMS. (Requires spoken confirmation)
 * - DESTRUCTIVE: Deleting files, factory resets, unauthorized payments. (Strict confirmation + allowlist)
 */
enum class MaxRiskLevel(val levelName: String, val requiresSpokenConfirmation: Boolean) {
    READ_ONLY("Read Only", false),
    LOW("Low Risk", false),
    MEDIUM("Medium Risk", false),
    HIGH("High Risk", true),
    DESTRUCTIVE("Destructive", true)
}

/**
 * Execution context provided to MAX tools at runtime.
 */
data class MaxExecutionContext(
    val context: Context,
    val callerVoiceVerified: Boolean = true,
    val isEmergencyBargeIn: Boolean = false,
    val languageCode: String = "en", // "en", "hi", "hinglish"
    val metadata: Map<String, Any?> = emptyMap()
)

/**
 * Universal result returned by any MAX tool execution.
 */
data class MaxToolResult(
    val success: Boolean,
    val output: String,
    val speechResponse: String = output,
    val actionTag: String = "MAX_ACTION",
    val requiresFollowUp: Boolean = false,
    val latencyMs: Long = 0L,
    val error: String? = null,
    val data: Map<String, Any?> = emptyMap()
)

/**
 * Standard interface for all tools executed by the MAX engine.
 * Every tool implements: name, description, riskLevel, JSON schema, and execute().
 */
interface MaxTool {
    val name: String
    val description: String
    val riskLevel: MaxRiskLevel get() = MaxRiskLevel.LOW
    val requiresConfirmation: Boolean get() = riskLevel.requiresSpokenConfirmation

    /**
     * Returns standard Claude API tool schema definition in JSON.
     */
    fun getJsonSchema(): JSONObject

    /**
     * Executes the tool with given parameters and execution context.
     */
    suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult
}
