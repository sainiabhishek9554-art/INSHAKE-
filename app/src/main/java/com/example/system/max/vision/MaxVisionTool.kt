package com.example.system.max.vision

import android.content.Context
import android.util.Log
import com.example.system.CameraVisionTool
import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: camera_vision
 * Camera as Eyes: captures an image frame and uses visual intelligence to answer real-world questions.
 */
class MaxVisionTool : MaxTool {
    override val name: String = "camera_vision"
    override val description: String =
        "Uses device camera as eyes: captures a photo and answers visual questions (e.g., 'what color shirt am I wearing', 'what is in front of me', 'read this document')."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("question", JSONObject().apply {
                    put("type", "string")
                    put("description", "The visual question about the surroundings (e.g. 'what color shirt am I wearing', 'what object is this').")
                })
                put("camera_facing", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("back", "front")))
                    put("description", "Camera facing ('front' for selfies/user apparel, 'back' for surroundings/documents). Default is 'back'.")
                })
            })
            put("required", JSONArray(listOf("question")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val question = (parameters["question"] as? String)?.trim() ?: "What do you see?"
        val cameraFacing = (parameters["camera_facing"] as? String)?.trim() ?: "back"
        val ctx = context.context

        Log.d("MaxVisionTool", "Executing visual question: '$question' with camera facing: $cameraFacing")

        val cameraTool = CameraVisionTool.getInstance(ctx)
        val toolResult = cameraTool.execute(
            mapOf(
                "question" to question,
                "camera_facing" to cameraFacing
            )
        )

        val answerText = toolResult.output.ifBlank {
            "I captured the camera frame, but could not discern the answer clearly."
        }

        val speech = if (context.languageCode.startsWith("hi")) {
            "Camera se dekhne par: $answerText"
        } else {
            answerText
        }

        MaxToolResult(
            success = toolResult.success,
            output = "👁️ **MAX Visual Intelligence**:\n$answerText",
            speechResponse = speech,
            actionTag = "CAMERA_VISION",
            data = mapOf("question" to question, "facing" to cameraFacing)
        )
    }
}
