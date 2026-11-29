package com.example.system.max.core

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Self-Correction & Feedback Loop Engine for Claude Tool Calling.
 * When a tool invocation fails (accessibility target missing, telecom error, SMS failure),
 * packages the structured error context to feed back to Claude within the same turn
 * so it can dynamically choose an alternative tool strategy or politely prompt the user.
 */
object MaxToolSelfCorrectionEngine {

    private const val TAG = "MaxSelfCorrection"
    const val MAX_RETRY_ATTEMPTS = 2

    data class ToolExecutionFeedback(
        val toolUseId: String,
        val toolName: String,
        val isError: Boolean,
        val resultMessage: String,
        val suggestedAlternative: String? = null
    )

    /**
     * Builds a tool_result JSON block formatted according to Anthropic Messages API.
     */
    fun createToolResultBlock(feedback: ToolExecutionFeedback): JSONObject {
        return JSONObject().apply {
            put("type", "tool_result")
            put("tool_use_id", feedback.toolUseId)
            put("is_error", feedback.isError)
            put("content", if (feedback.isError) {
                """
                {"status": "ERROR", "message": "${feedback.resultMessage}", "self_correction_guidance": "${feedback.suggestedAlternative ?: "Consider using an alternative tool or ask the user for clarification."}"}
                """.trimIndent()
            } else {
                """
                {"status": "SUCCESS", "message": "${feedback.resultMessage}"}
                """.trimIndent()
            })
        }
    }

    /**
     * Inspects tool failure reasons and provides intelligent fallback advice.
     */
    fun analyzeFailureAndSuggestAlternative(toolName: String, errorMessage: String): String {
        Log.w(TAG, "Analyzing tool failure: tool=$toolName, error=$errorMessage")
        val lower = errorMessage.lowercase()
        return when {
            toolName == "accessibility" || lower.contains("node not found") || lower.contains("click failed") ->
                "The target accessibility UI element was not visible on screen. Try opening the target app first via launch_app, or ask the user if the screen is locked."

            toolName == "send_sms" || lower.contains("sms") ->
                "Direct SMS transmission failed. Check if phone number is valid or prompt the user for permission / messaging app fallback."

            toolName == "calendar" && (lower.contains("permission") || lower.contains("security")) ->
                "CalendarContract permission denied. Offer to create a local in-app reminder instead."

            toolName == "call_contact" ->
                "Call dispatch failed. Verify if number exists in contacts or ask the user for the exact phone number."

            else ->
                "Execution error: $errorMessage. Try an alternative parameter combination or ask the user for clarification."
        }
    }
}
