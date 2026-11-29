package com.example.data.api

import android.util.Log
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiPart
import com.example.data.model.GenerateContentRequest
import com.example.data.model.VideoStylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Prompt Refiner Service: Uses a smaller Gemini model instance ('gemini-3.1-flash-lite-preview')
 * to pre-process and expand user text prompts into high-fidelity, highly descriptive
 * video prompts before sending them to the video generation API.
 */
object GeminiPromptRefinerService {
    private const val TAG = "PromptRefinerService"
    // Smaller, fast Gemini model instance for quick prompt pre-processing
    private const val REFINER_MODEL = "gemini-3.1-flash-lite-preview"

    suspend fun refinePrompt(
        userPrompt: String,
        stylePreset: VideoStylePreset
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanInput = userPrompt.trim()
        if (cleanInput.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Prompt cannot be empty"))
        }

        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY") {
            try {
                val systemPrompt = """
                    You are a world-class AI Video Prompt Refiner. Your task is to pre-process and refine user text prompts into high-fidelity, visually rich video generation prompts.
                    
                    User Original Prompt: "$cleanInput"
                    Visual Style Preset: "${stylePreset.displayName} (${stylePreset.description})"
                    
                    Instructions:
                    1. Expand the prompt into 2-3 vivid sentences describing exact subject details, camera movement, atmospheric lighting, spatial depth, textures, and visual mood.
                    2. Maintain 100% alignment with the user's intent—do NOT invent unrelated subjects or sci-fi themes unless requested.
                    3. Output ONLY the refined prompt text without intro text, commentary, or quotation marks.
                """.trimIndent()

                val request = GenerateContentRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(GeminiPart(text = systemPrompt))
                        )
                    )
                )

                val response = GeminiApiClient.service.generateContent(REFINER_MODEL, apiKey, request)
                val refinedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()

                if (!refinedText.isNullOrBlank()) {
                    Log.i(TAG, "Prompt refined successfully via $REFINER_MODEL")
                    return@withContext Result.success(refinedText.removeSurrounding("\""))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gemini $REFINER_MODEL API prompt refinement failed, using intelligent procedural refiner: ${e.message}")
            }
        }

        // Intelligent Local Procedural Prompt Refiner (Offline / Fallback Engine)
        val enriched = proceduralRefine(cleanInput, stylePreset)
        Result.success(enriched)
    }

    private fun proceduralRefine(input: String, stylePreset: VideoStylePreset): String {
        val sentences = input.split(Regex("[.!?]")).filter { it.isNotBlank() }
        val mainSubject = sentences.firstOrNull()?.trim() ?: input

        val lighting = when (stylePreset) {
            VideoStylePreset.CYBERPUNK_NEON -> "volumetric neon-lit cyan and magenta reflections"
            VideoStylePreset.COMMERCIAL_PRODUCT_AD -> "pristine studio softbox illumination, glossy surface highlights"
            VideoStylePreset.CINEMATIC_4K -> "anamorphic lens flares, warm golden hour atmospheric depth"
            VideoStylePreset.ANIME_3D -> "vibrant cel-shaded anime highlights, dynamic cinematic speed lines"
            VideoStylePreset.RETRO_SCI_FI -> "vintage VHS scanlines, analog CRT phosphor glow"
            VideoStylePreset.TRENDY_80S_VINTAGE -> "1980s neon laser grid backdrop, warm Kodachrome 35mm film grain, nostalgic analog Polaroid flash glow"
            VideoStylePreset.DYNAMIC_MOTION -> "high-energy kinetic motion blur, energetic lighting transitions"
            VideoStylePreset.NATURAL_REALISTIC -> "authentic photorealistic natural sunlight, true-to-life textures"
            VideoStylePreset.AUTO_MATCH -> "cinematic lighting, crisp spatial depth, balanced shadow contrast"
        }

        return "$mainSubject. Detailed focal subject view with $lighting, rich tactile textures, smooth subtle camera tracking, and master compositions in high resolution."
    }
}
