package com.example.system.max.telecom

import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: toggle_ai_receptionist
 * Controls AI Receptionist mode for incoming phone calls.
 */
class MaxToggleReceptionistTool : MaxTool {
    override val name: String = "toggle_ai_receptionist"
    override val description: String =
        "Enables or disables AI Receptionist mode. When enabled, MAX answers unknown/busy calls, turns on speakerphone, greets callers via TTS, transcribes their message, and logs a summary."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.MEDIUM

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("enabled", JSONObject().apply {
                    put("type", "boolean")
                    put("description", "Whether AI Receptionist mode should be active or inactive.")
                })
            })
            put("required", JSONArray(listOf("enabled")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val enabled = parameters["enabled"] as? Boolean ?: true
        MaxAiReceptionistController.setReceptionistEnabled(enabled)

        val speech = if (enabled) {
            "AI Receptionist mode is now enabled. I will answer calls on speakerphone, greet callers, and record messages for you."
        } else {
            "AI Receptionist mode is turned off. Incoming calls will ring normally."
        }

        return MaxToolResult(
            success = true,
            output = "🎙️ **AI Receptionist**: ${if (enabled) "ACTIVE" else "DISABLED"}\n" +
                    "• Mode: Auto-Answer + Speakerphone\n" +
                    "• Greeting: Professional AI Receptionist TTS\n" +
                    "• Logging: Caller voice transcription + Summary card",
            speechResponse = speech,
            actionTag = "AI_RECEPTIONIST_TOGGLED"
        )
    }
}

/**
 * Tool: get_receptionist_status
 * Checks if receptionist is active and reviews recent call logs.
 */
class MaxGetReceptionistStatusTool : MaxTool {
    override val name: String = "get_receptionist_status"
    override val description: String =
        "Queries current AI Receptionist state and call handling rules."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject())
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val isEnabled = MaxAiReceptionistController.isReceptionistEnabled.value
        val speech = "AI Receptionist is currently ${if (isEnabled) "active" else "off"}."

        return MaxToolResult(
            success = true,
            output = "📞 **AI Receptionist Status**: ${if (isEnabled) "ACTIVE" else "OFF"}\n" +
                    "• Audio Routing: Speakerphone (AEC Mic Listening)\n" +
                    "• Spam Filter: Active\n" +
                    "• Receptionist Greeting: \"Hello, this is Abhishek's AI assistant MAX...\"",
            speechResponse = speech,
            actionTag = "GET_RECEPTIONIST_STATUS"
        )
    }
}
