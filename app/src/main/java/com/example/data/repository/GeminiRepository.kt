package com.example.data.repository

import android.util.Log
import com.example.data.api.GeminiApiClient
import com.example.data.api.GeminiApiService
import com.example.data.model.GeminiCandidate
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiGenerationConfig
import com.example.data.model.GeminiInlineData
import com.example.data.model.GeminiPart
import com.example.data.model.GenerateContentRequest
import com.example.data.model.GenerateContentResponse
import com.squareup.moshi.JsonAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Interface defining the repository layer contract for interacting with the Google Gemini API.
 */
interface GeminiRepository {
    /**
     * Check if a valid API key is configured from BuildConfig (.env) or user settings.
     */
    fun isApiKeyConfigured(): Boolean

    /**
     * Retrieve the active Gemini API key.
     */
    fun getApiKey(): String

    /**
     * Set a runtime custom API key override.
     */
    fun setCustomApiKey(key: String)

    /**
     * Generate text response from a prompt.
     */
    suspend fun generateText(
        prompt: String,
        model: String = DEFAULT_MODEL,
        systemInstruction: String? = null,
        temperature: Float = 0.7f,
        maxOutputTokens: Int = 2048
    ): Result<String>

    /**
     * Generate text with multimodal image input (Base64).
     */
    suspend fun generateMultimodal(
        prompt: String,
        imageBase64: String,
        mimeType: String = "image/jpeg",
        model: String = DEFAULT_MODEL,
        systemInstruction: String? = null,
        temperature: Float = 0.7f
    ): Result<String>

    /**
     * Request structured JSON response from Gemini.
     */
    suspend fun generateStructuredJson(
        prompt: String,
        systemInstruction: String? = null,
        model: String = DEFAULT_MODEL,
        temperature: Float = 0.2f,
        maxOutputTokens: Int = 4096
    ): Result<String>

    /**
     * Direct raw request execution for advanced configurations.
     */
    suspend fun generateContent(
        request: GenerateContentRequest,
        model: String = DEFAULT_MODEL
    ): Result<GenerateContentResponse>

    /**
     * Stream content response as a cold Flow emitting chunks of text.
     */
    fun streamGenerateText(
        prompt: String,
        model: String = DEFAULT_MODEL,
        systemInstruction: String? = null
    ): Flow<String>

    /**
     * Stream complete structured request as a cold Flow emitting chunks of text.
     */
    fun streamContent(
        request: GenerateContentRequest,
        model: String = DEFAULT_MODEL
    ): Flow<String>

    companion object {
        const val DEFAULT_MODEL = "gemini-flash-latest"
        const val FAST_LITE_MODEL = "gemini-3.1-flash-lite-preview"
        const val PRO_MODEL = "gemini-3.1-pro-preview"
        const val IMAGE_MODEL = "gemini-2.5-flash-image"
        const val TTS_MODEL = "gemini-2.5-flash-preview-tts"
    }
}

/**
 * Production implementation of [GeminiRepository] backed by Retrofit [GeminiApiService].
 */
class GeminiRepositoryImpl(
    private val apiService: GeminiApiService = GeminiApiClient.service
) : GeminiRepository {

    private val responseAdapter: JsonAdapter<GenerateContentResponse> by lazy {
        GeminiApiClient.moshi.adapter(GenerateContentResponse::class.java)
    }

    override fun isApiKeyConfigured(): Boolean {
        return GeminiApiClient.isApiKeyConfigured()
    }

    override fun getApiKey(): String {
        return GeminiApiClient.getApiKey()
    }

    override fun setCustomApiKey(key: String) {
        GeminiApiClient.setApiKey(key)
    }

    override suspend fun generateText(
        prompt: String,
        model: String,
        systemInstruction: String?,
        temperature: Float,
        maxOutputTokens: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiKey = getApiKey()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Gemini API key is not configured. Please check your .env or AI Studio Secrets.")
                )
            }

            val request = GenerateContentRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = prompt)),
                        role = "user"
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = temperature,
                    maxOutputTokens = maxOutputTokens
                ),
                systemInstruction = systemInstruction?.let {
                    GeminiContent(parts = listOf(GeminiPart(text = it)))
                }
            )

            val response = apiService.generateContent(model, apiKey, request)
            val candidateText = extractCandidateText(response)

            if (candidateText != null) {
                Result.success(candidateText)
            } else {
                Result.failure(IllegalStateException("No text returned by Gemini API candidates."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating text with model $model", e)
            Result.failure(e)
        }
    }

    override suspend fun generateMultimodal(
        prompt: String,
        imageBase64: String,
        mimeType: String,
        model: String,
        systemInstruction: String?,
        temperature: Float
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiKey = getApiKey()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Gemini API key is not configured. Please check your .env or AI Studio Secrets.")
                )
            }

            val request = GenerateContentRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(text = prompt),
                            GeminiPart(inlineData = GeminiInlineData(mimeType = mimeType, data = imageBase64))
                        ),
                        role = "user"
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = temperature
                ),
                systemInstruction = systemInstruction?.let {
                    GeminiContent(parts = listOf(GeminiPart(text = it)))
                }
            )

            val response = apiService.generateContent(model, apiKey, request)
            val candidateText = extractCandidateText(response)

            if (candidateText != null) {
                Result.success(candidateText)
            } else {
                Result.failure(IllegalStateException("No text returned by Gemini API for multimodal input."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating multimodal content with model $model", e)
            Result.failure(e)
        }
    }

    override suspend fun generateStructuredJson(
        prompt: String,
        systemInstruction: String?,
        model: String,
        temperature: Float,
        maxOutputTokens: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiKey = getApiKey()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Gemini API key is not configured. Please check your .env or AI Studio Secrets.")
                )
            }

            val request = GenerateContentRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = prompt)),
                        role = "user"
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = temperature,
                    maxOutputTokens = maxOutputTokens,
                    responseMimeType = "application/json"
                ),
                systemInstruction = systemInstruction?.let {
                    GeminiContent(parts = listOf(GeminiPart(text = it)))
                }
            )

            val response = apiService.generateContent(model, apiKey, request)
            val jsonText = extractCandidateText(response)

            if (!jsonText.isNullOrBlank()) {
                Result.success(jsonText)
            } else {
                Result.failure(IllegalStateException("Empty JSON response received from Gemini API."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating structured JSON with model $model", e)
            Result.failure(e)
        }
    }

    override suspend fun generateContent(
        request: GenerateContentRequest,
        model: String
    ): Result<GenerateContentResponse> = withContext(Dispatchers.IO) {
        try {
            val apiKey = getApiKey()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Gemini API key is not configured. Please check your .env or AI Studio Secrets.")
                )
            }

            val response = apiService.generateContent(model, apiKey, request)
            Result.success(response)
        } catch (e: Exception) {
            Log.e(TAG, "Error executing generateContent with model $model", e)
            Result.failure(e)
        }
    }

    override fun streamGenerateText(
        prompt: String,
        model: String,
        systemInstruction: String?
    ): Flow<String> {
        val request = GenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt)),
                    role = "user"
                )
            ),
            systemInstruction = systemInstruction?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            }
        )
        return streamContent(request, model)
    }

    override fun streamContent(
        request: GenerateContentRequest,
        model: String
    ): Flow<String> = flow {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException("Gemini API key is not configured.")
        }

        val responseBody = apiService.streamGenerateContent(model, apiKey, request)
        responseBody.byteStream().bufferedReader().use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val rawLine = line?.trim() ?: continue
                if (rawLine.isEmpty()) continue

                // Check for Server-Sent Events data prefix
                val jsonPayload = if (rawLine.startsWith("data:")) {
                    rawLine.removePrefix("data:").trim()
                } else {
                    rawLine
                }

                if (jsonPayload.isEmpty() || jsonPayload == "[DONE]" || jsonPayload == "[" || jsonPayload == "]" || jsonPayload == ",") {
                    continue
                }

                val cleanJson = if (jsonPayload.startsWith(",")) jsonPayload.substring(1).trim() else jsonPayload

                try {
                    val chunkResponse = responseAdapter.fromJson(cleanJson)
                    val chunkText = extractCandidateText(chunkResponse)
                    if (!chunkText.isNullOrEmpty()) {
                        emit(chunkText)
                        continue
                    }
                } catch (_: Exception) {}

                // Fast fallback JSON extraction if partial chunk
                try {
                    val jsonObject = JSONObject(cleanJson)
                    val candidates = jsonObject.optJSONArray("candidates")
                    if (candidates != null && candidates.length() > 0) {
                        val candidate = candidates.getJSONObject(0)
                        val content = candidate.optJSONObject("content")
                        val parts = content?.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val text = parts.getJSONObject(0).optString("text")
                            if (text.isNotEmpty()) {
                                emit(text)
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun extractCandidateText(response: GenerateContentResponse?): String? {
        val candidate = response?.candidates?.firstOrNull() ?: return null
        return candidate.content?.parts?.mapNotNull { it.text }?.joinToString(separator = "")?.takeIf { it.isNotEmpty() }
    }

    companion object {
        private const val TAG = "GeminiRepository"
    }
}
