package com.example.data.api

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Base64
import android.util.Log
import com.example.data.model.ImageToVideoRequest
import com.example.data.model.TextToVideoScriptRequest
import com.example.data.model.VeoVideoProject
import com.example.data.model.VideoScene
import com.example.data.model.VideoStylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

object VeoVideoService {
    private const val TAG = "VeoVideoService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Submit Veo Text-to-Video generation request and poll operation until completed MP4 download
     */
    suspend fun generateTextToVideo(
        context: Context,
        request: TextToVideoScriptRequest,
        onProgress: (step: String, progress: Float) -> Unit = { _, _ -> }
    ): Result<VeoVideoProject> = withContext(Dispatchers.IO) {
        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(
                Exception("Video generation failed: Paid-tier Gemini API key required for Veo 3.1. Please configure a valid API key in Settings or Secrets panel.")
            )
        }

        val projectId = UUID.randomUUID().toString().take(8)
        val promptText = request.topicOrScript.trim()

        try {
            onProgress("🎬 Submitting Veo video generation request...", 0.05f)

            val durationSeconds = request.durationSec.coerceIn(5, 8)

            val configJson = JSONObject().apply {
                put("durationSeconds", durationSeconds)
                put("duration_seconds", durationSeconds)
                put("generateAudio", true)
                put("generate_audio", true)
                put("resolution", "1080p")
                put("aspectRatio", request.aspectRatio)
                put("aspect_ratio", request.aspectRatio)
                put("enhancePrompt", true)
                put("enhance_prompt", true)
            }

            val requestJson = JSONObject().apply {
                put("prompt", promptText)
                put("config", configJson)
            }

            val (operationName, successfulEndpoint) = submitVeoRequest(apiKey, requestJson)

            Log.i(TAG, "Veo operation created ($operationName) via $successfulEndpoint")

            // Poll long-running operation
            val videoFile = pollOperationAndSaveVideo(context, apiKey, operationName, projectId, onProgress)

            // Extract keyframe previews
            onProgress("✨ Extracting keyframe previews from Veo video...", 0.95f)
            val keyframeBase64List = extractKeyframeBase64List(videoFile)

            val title = generateVideoTitle(promptText, request.stylePreset)
            val project = VeoVideoProject(
                id = projectId,
                title = title,
                prompt = promptText,
                type = request.videoType,
                stylePreset = request.stylePreset,
                cameraMotion = request.cameraMotion,
                aspectRatio = request.aspectRatio,
                durationSec = durationSeconds,
                fps = 30,
                scriptText = promptText,
                scenes = listOf(
                    VideoScene(
                        sceneNumber = 1,
                        title = "Veo Video Track",
                        shotDurationMs = (durationSeconds * 1000).toLong(),
                        cameraMove = request.cameraMotion.displayName,
                        visualPrompt = promptText,
                        frameBase64 = keyframeBase64List.firstOrNull(),
                        caption = promptText.take(50)
                    )
                ),
                framesBase64 = keyframeBase64List,
                videoFilePath = videoFile.absolutePath,
                aiEngineUsed = "Veo 3.1 Generative Video",
                createdAt = System.currentTimeMillis()
            )

            onProgress("✅ Veo Video Generation Complete!", 1.0f)
            Result.success(project)
        } catch (t: Throwable) {
            Log.e(TAG, "Veo text-to-video error", t)
            Result.failure(Exception("Video generation failed: ${t.localizedMessage ?: "Unknown error"}", t))
        }
    }

    /**
     * Submit Veo Image-to-Video animation request and poll operation until completed MP4 download
     */
    suspend fun animateImageToVideo(
        context: Context,
        request: ImageToVideoRequest,
        onProgress: (step: String, progress: Float) -> Unit = { _, _ -> }
    ): Result<VeoVideoProject> = withContext(Dispatchers.IO) {
        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(
                Exception("Video generation failed: Paid-tier Gemini API key required for Veo 3.1. Please configure a valid API key in Settings or Secrets panel.")
            )
        }

        val projectId = UUID.randomUUID().toString().take(8)
        val motionPrompt = request.motionPrompt.trim()

        try {
            onProgress("📸 Submitting Veo image animation request...", 0.05f)

            val durationSeconds = request.durationSec.coerceIn(5, 8)

            val configJson = JSONObject().apply {
                put("durationSeconds", durationSeconds)
                put("duration_seconds", durationSeconds)
                put("generateAudio", true)
                put("generate_audio", true)
                put("resolution", "1080p")
                put("aspectRatio", request.aspectRatio)
                put("aspect_ratio", request.aspectRatio)
                put("enhancePrompt", true)
                put("enhance_prompt", true)
            }

            val imageJson = JSONObject().apply {
                put("imageBytes", request.sourceImageBase64)
                put("mimeType", "image/jpeg")
            }

            val requestJson = JSONObject().apply {
                put("prompt", motionPrompt)
                put("image", imageJson)
                put("config", configJson)
            }

            val (operationName, successfulEndpoint) = submitVeoRequest(apiKey, requestJson)

            Log.i(TAG, "Veo image animation operation created ($operationName) via $successfulEndpoint")

            val videoFile = pollOperationAndSaveVideo(context, apiKey, operationName, projectId, onProgress)

            onProgress("✨ Extracting keyframe previews from Veo video...", 0.95f)
            val keyframeBase64List = extractKeyframeBase64List(videoFile)

            val title = "🎬 Veo Motion: ${motionPrompt.take(30)}"
            val project = VeoVideoProject(
                id = projectId,
                title = title,
                prompt = motionPrompt,
                type = request.animationMode,
                stylePreset = request.stylePreset,
                cameraMotion = request.cameraMotion,
                aspectRatio = request.aspectRatio,
                durationSec = durationSeconds,
                fps = 30,
                scriptText = motionPrompt,
                scenes = listOf(
                    VideoScene(
                        sceneNumber = 1,
                        title = "Veo Animated Track",
                        shotDurationMs = (durationSeconds * 1000).toLong(),
                        cameraMove = request.cameraMotion.displayName,
                        visualPrompt = motionPrompt,
                        frameBase64 = request.sourceImageBase64,
                        caption = motionPrompt.take(50)
                    )
                ),
                framesBase64 = keyframeBase64List.ifEmpty { listOf(request.sourceImageBase64) },
                videoFilePath = videoFile.absolutePath,
                sourceImageBase64 = request.sourceImageBase64,
                aiEngineUsed = "Veo 3.1 Generative Video",
                createdAt = System.currentTimeMillis()
            )

            onProgress("✅ Veo Video Animation Complete!", 1.0f)
            Result.success(project)
        } catch (t: Throwable) {
            Log.e(TAG, "Veo image-to-video error", t)
            Result.failure(Exception("Video generation failed: ${t.localizedMessage ?: "Unknown error"}", t))
        }
    }

    /**
     * Submits Veo request with sequential multi-endpoint fallback to handle variations in API models/versions.
     */
    private fun submitVeoRequest(
        apiKey: String,
        requestJson: JSONObject
    ): Pair<String, String> {
        // Absolute URLs for Google Generative AI Veo model endpoints
        val candidateEndpoints = listOf(
            "https://generativelanguage.googleapis.com/v1beta/models/veo-3.1-generate-preview:generateVideos",
            "https://generativelanguage.googleapis.com/v1beta/models/veo-3.1-fast-generate-preview:generateVideos",
            "https://generativelanguage.googleapis.com/v1alpha/models/veo-3.1-generate-preview:generateVideos",
            "https://generativelanguage.googleapis.com/v1alpha/models/veo-3.1-fast-generate-preview:generateVideos",
            "https://generativelanguage.googleapis.com/v1beta/models/veo-2.0-generate-001:generateVideos"
        )

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = requestJson.toString().toRequestBody(mediaType)

        var lastErrorCode = 0
        var lastErrorBody = ""

        for (absoluteUrlPattern in candidateEndpoints) {
            val fullUrl = "$absoluteUrlPattern?key=$apiKey"
            Log.i(TAG, "[API Request Submit] Absolute URL: $absoluteUrlPattern")

            val request = Request.Builder()
                .url(fullUrl)
                .post(body)
                .build()

            try {
                val response = httpClient.newCall(request).execute()
                val responseBody = response.body?.string().orEmpty()

                logResponseDetails("Submit Request", absoluteUrlPattern, response, responseBody)

                if (response.isSuccessful) {
                    val responseJson = JSONObject(responseBody)
                    val operationName = responseJson.optString("name")
                        .ifBlank { responseJson.optJSONObject("metadata")?.optString("name").orEmpty() }

                    if (operationName.isNotBlank()) {
                        Log.i(TAG, "Veo request succeeded via endpoint: $absoluteUrlPattern (Operation: $operationName)")
                        return Pair(operationName, absoluteUrlPattern)
                    }
                }

                lastErrorCode = response.code
                lastErrorBody = responseBody

                // If error is forbidden/billing or invalid arguments, fail early since endpoint exists
                if (response.code != 404 && response.code != 405) {
                    val errMessage = parseApiError(response.code, responseBody)
                    throw Exception(errMessage)
                }
            } catch (e: Exception) {
                if (e.message?.contains("Paid-tier") == true || e.message?.contains("Quota") == true || e.message?.contains("rejected") == true) {
                    throw e
                }
                Log.w(TAG, "Exception calling endpoint $absoluteUrlPattern: ${e.message}")
            }
        }

        val formattedError = parseApiError(lastErrorCode, lastErrorBody)
        throw Exception(formattedError)
    }

    private suspend fun pollOperationAndSaveVideo(
        context: Context,
        apiKey: String,
        operationName: String,
        projectId: String,
        onProgress: (step: String, progress: Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val maxWaitMs = 300_000L // 5 minutes max timeout
        val pollIntervalMs = 10_000L // 10 seconds poll interval
        val startTime = System.currentTimeMillis()

        // Clean up leading slashes and version prefixes to ensure absolute URL pathing
        val cleanOpName = operationName
            .removePrefix("/")
            .removePrefix("v1beta/")
            .removePrefix("v1alpha/")

        val pollUrls = if (operationName.startsWith("http://") || operationName.startsWith("https://")) {
            val urlWithKey = if (operationName.contains("?")) "$operationName&key=$apiKey" else "$operationName?key=$apiKey"
            listOf(urlWithKey)
        } else {
            listOf(
                "$BASE_URL/v1beta/$cleanOpName?key=$apiKey",
                "$BASE_URL/v1alpha/$cleanOpName?key=$apiKey",
                "$BASE_URL/$cleanOpName?key=$apiKey"
            )
        }

        var currentUrlIdx = 0

        while (true) {
            val elapsedMs = System.currentTimeMillis() - startTime
            if (elapsedMs > maxWaitMs) {
                throw Exception("Generation request timed out after 5 minutes. Veo server processing exceeded timeout.")
            }

            val elapsedSec = (elapsedMs / 1000).toInt()
            val progressFrac = 0.10f + (0.80f * (elapsedMs.toFloat() / maxWaitMs.toFloat())).coerceAtMost(0.85f)
            onProgress("Generating video with Veo... (${elapsedSec}s elapsed) - this can take 1-2 minutes", progressFrac)

            delay(pollIntervalMs)

            val pollUrl = pollUrls[currentUrlIdx.coerceAtMost(pollUrls.lastIndex)]
            val pollRequest = Request.Builder()
                .url(pollUrl)
                .get()
                .build()

            val response = httpClient.newCall(pollRequest).execute()
            val responseBody = response.body?.string().orEmpty()

            logResponseDetails("Poll Operation", pollUrl.substringBefore("?"), response, responseBody)

            if (!response.isSuccessful) {
                if (response.code == 404 && currentUrlIdx < pollUrls.lastIndex) {
                    Log.w(TAG, "Poll absolute URL $pollUrl returned 404, falling back to next candidate URL...")
                    currentUrlIdx++
                    continue
                }
                val errMsg = parseApiError(response.code, responseBody)
                throw Exception("Polling operation failed: $errMsg")
            }

            val pollJson = JSONObject(responseBody)

            if (pollJson.has("error")) {
                val errObj = pollJson.getJSONObject("error")
                val msg = errObj.optString("message", "Operation failed")
                throw Exception("Veo generation failed: $msg")
            }

            val isDone = pollJson.optBoolean("done", false)
            if (isDone) {
                onProgress("✨ Downloading completed Veo video file...", 0.92f)

                val responseObj = pollJson.optJSONObject("response")
                    ?: throw Exception("Veo operation completed but returned no response payload.")

                val generatedVideos = responseObj.optJSONArray("generatedVideos")
                    ?: responseObj.optJSONArray("generated_videos")
                    ?: throw Exception("Veo response did not contain generatedVideos array.")

                if (generatedVideos.length() == 0) {
                    throw Exception("Veo returned an empty generatedVideos array.")
                }

                val videoItem = generatedVideos.getJSONObject(0)
                val videoContainer = videoItem.optJSONObject("video") ?: videoItem

                val base64BytesStr = videoContainer.optString("videoBytes").ifBlank {
                    videoContainer.optString("video_bytes").ifBlank {
                        videoContainer.optString("bytes")
                    }
                }

                val videoUri = videoContainer.optString("uri").ifBlank {
                    videoContainer.optString("videoUri").ifBlank {
                        videoContainer.optString("downloadUri")
                    }
                }

                val rawBytes: ByteArray = if (base64BytesStr.isNotBlank()) {
                    Base64.decode(base64BytesStr, Base64.NO_WRAP)
                } else if (videoUri.isNotBlank()) {
                    val downloadUrl = if (videoUri.contains("?")) "$videoUri&key=$apiKey" else "$videoUri?key=$apiKey"
                    val downloadReq = Request.Builder().url(downloadUrl).get().build()
                    val downloadResp = httpClient.newCall(downloadReq).execute()

                    logResponseDetails("Download Video Stream", videoUri.substringBefore("?"), downloadResp, "[Binary Video Stream]")

                    if (!downloadResp.isSuccessful) {
                        throw Exception("Failed to download video stream from $videoUri (HTTP ${downloadResp.code})")
                    }
                    downloadResp.body?.bytes() ?: throw Exception("Downloaded video stream was empty.")
                } else {
                    throw Exception("Veo output contained neither videoBytes nor download URI.")
                }

                val outputFile = File(context.filesDir, "veo_video_${projectId}.mp4")
                outputFile.writeBytes(rawBytes)
                Log.i(TAG, "Successfully saved Veo MP4 video (${rawBytes.size} bytes) to ${outputFile.absolutePath}")
                return@withContext outputFile
            }
        }

        throw Exception("Unexpected exit from polling loop.")
    }

    /**
     * Helper to log HTTP status and detailed response headers for API debugging.
     */
    private fun logResponseDetails(
        actionTag: String,
        url: String,
        response: okhttp3.Response,
        bodySnippet: String
    ) {
        val headersString = response.headers.joinToString("; ") { "${it.first}: ${it.second}" }
        Log.d(TAG, "[$actionTag] URL: $url | Status: ${response.code} ${response.message}")
        Log.d(TAG, "[$actionTag Headers] $headersString")
        if (!response.isSuccessful) {
            Log.w(TAG, "[$actionTag Failure Body] ${bodySnippet.take(500)}")
        }
    }

    private fun extractKeyframeBase64List(videoFile: File): List<String> {
        val result = mutableListOf<String>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoFile.absolutePath)
            val durationMsStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationMsStr?.toLongOrNull() ?: 8000L
            val frameCount = 8
            val intervalUs = (durationMs * 1000L) / frameCount

            for (i in 0 until frameCount) {
                val timeUs = i * intervalUs
                val bmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bmp != null) {
                    val stream = java.io.ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                    val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                    result.add(base64)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract keyframes from video MP4: ${e.message}")
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
        return result
    }

    private fun parseApiError(statusCode: Int, responseBody: String): String {
        return try {
            val json = JSONObject(responseBody)
            val errObj = json.optJSONObject("error")
            val message = errObj?.optString("message") ?: "HTTP $statusCode"
            val status = errObj?.optString("status") ?: ""

            when {
                statusCode == 404 || status == "NOT_FOUND" ->
                    "Veo video generation endpoint or model not found (HTTP 404). Note: Paid-tier Gemini API Key with Veo access is required in AI Studio Settings or Secrets panel."
                statusCode == 403 || status == "PERMISSION_DENIED" ->
                    "Paid-tier Gemini API key required for Veo video generation ($message)."
                statusCode == 429 || status == "RESOURCE_EXHAUSTED" ->
                    "Quota or rate limit exceeded ($message)."
                statusCode == 400 || status == "INVALID_ARGUMENT" ->
                    "Prompt or parameters rejected ($message)."
                else -> message
            }
        } catch (_: Exception) {
            when (statusCode) {
                404 -> "Veo video generation endpoint not found (HTTP 404). Note: Paid-tier Gemini API Key with Veo access is required in AI Studio Settings or Secrets panel."
                403 -> "Paid-tier Gemini API key required for Veo video generation."
                429 -> "Quota or rate limit exceeded. Please try again later."
                else -> if (responseBody.isNotBlank()) "HTTP $statusCode: $responseBody" else "HTTP $statusCode error"
            }
        }
    }

    private fun generateVideoTitle(script: String, style: VideoStylePreset): String {
        val clean = script.trim()
            .replace(Regex("[^a-zA-Z0-9 ]"), "")
            .split(" ")
            .filter { it.length > 2 }
            .take(4)
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }

        return if (clean.isNotBlank()) "🎬 $clean (${style.displayName})" else "🎬 Veo Video Production"
    }
}

