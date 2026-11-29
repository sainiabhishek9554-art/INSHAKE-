package com.example.system.max.orchestrator

import android.content.Context
import android.util.Log
import com.example.data.api.AICoderStudioService
import com.example.data.api.GeminiImageService
import com.example.data.api.VeoVideoService
import com.example.data.model.ProjectArchitectureType
import com.example.data.model.TextToVideoScriptRequest
import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: generate_image_inline
 * Orchestrator: MAX calls the image sub-AI directly and returns the visual result inline.
 */
class MaxGenerateImageOrchestratorTool : MaxTool {
    override val name: String = "generate_image_inline"
    override val description: String =
        "Main AI Orchestrator: Directly calls the Image Sub-AI to generate an image from a prompt and displays the result inline without changing screens."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("prompt", JSONObject().apply {
                    put("type", "string")
                    put("description", "Detailed visual description of the image to generate.")
                })
                put("aspect_ratio", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("1:1", "16:9", "9:16", "4:3", "3:4")))
                    put("description", "Aspect ratio of the generated image (default: '1:1').")
                })
            })
            put("required", JSONArray(listOf("prompt")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val prompt = (parameters["prompt"] as? String)?.trim() ?: "futuristic AI assistant holographic sphere"
        val aspectRatio = (parameters["aspect_ratio"] as? String)?.trim() ?: "1:1"

        Log.d("MaxOrchestrator", "MAX orchestrating Image Generation: '$prompt'")

        val result = GeminiImageService.generateImage(
            prompt = prompt,
            aspectRatio = aspectRatio
        )

        return@withContext if (result.isSuccess) {
            val imgData = result.getOrNull()
            val speech = if (context.languageCode.startsWith("hi")) {
                "Aapki image generate ho gayi hai: $prompt"
            } else {
                "I have generated the image of $prompt inline for you."
            }

            MaxToolResult(
                success = true,
                output = "🎨 **Image Generated Inline**:\n• Prompt: \"$prompt\"\n• Aspect Ratio: $aspectRatio\n• Model: Neural Diffusion / Gemini Vision\n• Latency: ${imgData?.durationMs ?: 0}ms",
                speechResponse = speech,
                actionTag = "ORCHESTRATE_IMAGE",
                data = mapOf(
                    "prompt" to prompt,
                    "aspectRatio" to aspectRatio
                )
            )
        } else {
            val err = result.exceptionOrNull()?.message ?: "Unknown error in image sub-AI"
            Log.w("MaxOrchestrator", "Image generation failed, falling back: $err")
            MaxToolResult(
                success = false,
                output = "⚠️ Image sub-AI reported: $err. MAX ready to retry with alternate settings.",
                speechResponse = "Image generation encountered an error. Would you like me to retry?"
            )
        }
    }
}

/**
 * Tool: generate_code_inline
 * Orchestrator: MAX calls the AI Coder sub-AI to generate software architectures and code inline.
 */
class MaxGenerateCodeOrchestratorTool : MaxTool {
    override val name: String = "generate_code_inline"
    override val description: String =
        "Main AI Orchestrator: Supervises the AI Coder sub-AI to produce full-stack architectures, code files, and technical specifications inline."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("idea", JSONObject().apply {
                    put("type", "string")
                    put("description", "Software or app idea to architect and write code for.")
                })
                put("type", JSONObject().apply {
                    put("type", "string")
                    put("description", "Project category ('mobile', 'web', 'ai', 'enterprise').")
                })
            })
            put("required", JSONArray(listOf("idea")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val idea = (parameters["idea"] as? String)?.trim() ?: "Kotlin Android app"
        val coderService = AICoderStudioService()

        Log.d("MaxOrchestrator", "MAX orchestrating AI Coder for idea: '$idea'")

        val result = coderService.generateProject(
            userIdeaPrompt = idea,
            projectType = ProjectArchitectureType.FULLSTACK_SAAS
        )

        return@withContext if (result.isSuccess) {
            val arch = result.getOrNull()
            val filesCount = arch?.files?.size ?: 0
            val speech = if (context.languageCode.startsWith("hi")) {
                "Maine $idea ke liye architecture aur code files generate kar di hain."
            } else {
                "I have architected the solution and generated $filesCount source files inline."
            }

            val fileSnippets = arch?.files?.take(3)?.joinToString("\n\n") { file ->
                "📄 **${file.path}** (${file.language}):\n```${file.language.lowercase()}\n${file.content.take(250)}...\n```"
            } ?: ""

            MaxToolResult(
                success = true,
                output = "💻 **AI Coder Architecture Ready**:\n• Project: ${arch?.projectName}\n• Files Generated: $filesCount\n\n$fileSnippets",
                speechResponse = speech,
                actionTag = "ORCHESTRATE_CODE",
                data = mapOf("projectName" to (arch?.projectName ?: ""), "fileCount" to filesCount)
            )
        } else {
            val err = result.exceptionOrNull()?.message ?: "Coding sub-AI failed"
            MaxToolResult(
                success = false,
                output = "⚠️ AI Coder reported: $err. MAX can retry with a modular prompt.",
                speechResponse = "The code generator encountered an error. I can retry for you."
            )
        }
    }
}

/**
 * Tool: generate_video_inline
 * Orchestrator: MAX calls the Veo video sub-AI to generate video scripts and productions inline.
 */
class MaxGenerateVideoOrchestratorTool : MaxTool {
    override val name: String = "generate_video_inline"
    override val description: String =
        "Main AI Orchestrator: Directly calls the Veo Video Sub-AI to produce AI video projects and motion scenes."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("prompt", JSONObject().apply {
                    put("type", "string")
                    put("description", "Video scenario description or script.")
                })
                put("duration_sec", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Duration in seconds (5-8 seconds). Default is 5.")
                })
            })
            put("required", JSONArray(listOf("prompt")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val prompt = (parameters["prompt"] as? String)?.trim() ?: "drone flight over futuristic neon city"
        val duration = (parameters["duration_sec"] as? Number)?.toInt() ?: 5

        Log.d("MaxOrchestrator", "MAX orchestrating Video Scene Planning: '$prompt'")

        val scenePlanner = com.example.system.max.video.MaxScenePlannerAndReviewEngine.getInstance(context.context)
        val plan = scenePlanner.planVideoScenes(prompt)

        val charSummary = if (plan.charactersInvolved.isNotEmpty()) {
            "• **Consistent Characters**: ${plan.charactersInvolved.joinToString(", ")}"
        } else "• **Style**: ${plan.stylePreset.displayName}"

        val scenesSummary = plan.scenes.joinToString("\n") { scene ->
            "  🎬 **Scene ${scene.sceneNumber}**: ${scene.title}\n     • Visual: ${scene.visualPrompt.take(120)}...\n     • Camera: ${scene.cameraMovement} | Duration: ${scene.durationSec}s\n     • Narration: \"${scene.narrationText}\""
        }

        val output = """
            🎬 **Pre-Render Video Scene Plan Ready (Phase 5 Review)**:
            • **Project Title**: ${plan.title}
            $charSummary
            • **Total Duration**: ${plan.totalDurationSec}s | **Scenes**: ${plan.scenes.size}
            
            $scenesSummary
            
            ✨ *Character consistency anchors and preview thumbnails generated. Tap **Approve & Render** to initiate Veo 3.1 video synthesis.*
        """.trimIndent()

        val speech = "Maine ${plan.scenes.size} scenes ka plan aur character anchors taiyar kar diye hain for $prompt. Review karke render approve kijiye."

        return@withContext MaxToolResult(
            success = true,
            output = output,
            speechResponse = speech,
            actionTag = "ORCHESTRATE_VIDEO"
        )
    }
}
