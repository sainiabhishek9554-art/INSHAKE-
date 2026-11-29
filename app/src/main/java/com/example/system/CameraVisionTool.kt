package com.example.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.media.ToneGenerator
import android.media.AudioManager
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.example.data.api.GeminiApiClient
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiGenerationConfig
import com.example.data.model.GeminiInlineData
import com.example.data.model.GeminiPart
import com.example.data.model.GenerateContentRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * CameraVisionTool:
 * Equips INSHAKE with visual perception capabilities ("see").
 * Silently captures a single still camera frame (via CameraX or Camera2 fallback),
 * optimizes and compresses it to ~1024px, and sends it with the user's natural language question
 * to Gemini vision models.
 * 
 * Fully integrated as an AgentTool and into Floating HUD, Flow Mode, and Chat.
 */
class CameraVisionTool(private val context: Context) : AgentTool {

    override val name: String = "see_and_answer"
    override val description: String =
        "Captures a single camera frame (front or back camera) and answers visual questions about what INSHAKE sees."
    override val parameterSchema: String =
        """{"question": "String (the visual question asked by user)", "camera_facing": "String ('back' | 'front') optional"}"""

    companion object {
        private const val TAG = "CameraVisionTool"
        private const val MAX_VISION_DIMENSION = 1024
        private const val FRAME_CACHE_TTL_MS = 40_000L // 40 seconds for follow-up questions

        @Volatile
        private var instance: CameraVisionTool? = null

        fun getInstance(context: Context): CameraVisionTool {
            return instance ?: synchronized(this) {
                instance ?: CameraVisionTool(context.applicationContext).also {
                    instance = it
                }
            }
        }

        // In-memory ephemeral frame cache for follow-up questions ("aur kya dikh raha hai", etc.)
        private var lastCapturedBase64: String? = null
        private var lastCaptureTimestampMs: Long = 0L

        fun hasRecentCapture(): Boolean {
            val age = SystemClock.elapsedRealtime() - lastCaptureTimestampMs
            return lastCapturedBase64 != null && age < FRAME_CACHE_TTL_MS
        }

        fun getCachedBase64(): String? {
            val age = SystemClock.elapsedRealtime() - lastCaptureTimestampMs
            return if (lastCapturedBase64 != null && age < FRAME_CACHE_TTL_MS) {
                lastCapturedBase64
            } else {
                null
            }
        }

        fun saveCachedBase64(base64: String) {
            lastCapturedBase64 = base64
            lastCaptureTimestampMs = SystemClock.elapsedRealtime()
        }

        fun clearCache() {
            lastCapturedBase64 = null
            lastCaptureTimestampMs = 0L
        }

        /**
         * Detects whether a spoken prompt is an explicit visual question.
         * Triggered only on natural phrasing, never as passive continuous monitoring.
         */
        fun isVisualQuestion(rawQuery: String): Boolean {
            val q = rawQuery.lowercase().trim()
            if (q.isBlank()) return false

            // Exclude non-vision commands that explicitly ask to launch the camera app
            if (q == "open camera" || q == "camera kholo" || q == "launch camera" || q == "open camera app") {
                return false
            }

            // Explicit visual question phrases (Hindi / Hinglish / English)
            val visualPhrases = listOf(
                // Hindi & Hinglish
                "batao maine", "maine kya pehna", "maine kaun sa", "maine kis color", "meri shirt",
                "shirt ka color", "shirt kis color", "yeh kya hai", "ye kya hai", "ye kya h",
                "yeh kya h", "ye kya cheez hai", "kya cheez hai", "kya dikh raha hai",
                "kya dikh raha h", "kya dekh rahe ho", "samne kya hai", "saamne kya hai",
                "mujhe kya dikh raha", "samne kaun hai", "saamne kaun hai", "kitne log hain saamne",
                "kitne log hain samne", "kitne log dikh", "kitne log hai", "kitne log hain",
                "maine hath me kya", "mere hath me kya", "hath me kya hai", "haath me kya hai",
                "kaisi photo hai", "kya yeh photo acchi", "is this a good photo", "rate this photo",
                "ye text padho", "yeh text padho", "label padho", "kya likha hai", "kya likha h",
                "dekho aur batao", "camera se dekho", "dekh kar batao", "dekh ke batao",
                "dekho samne", "samne dekho", "read this label", "read this text",

                // English
                "what am i wearing", "what color is my shirt", "what color shirt", "what shirt am i wearing",
                "what is this", "what is that", "what's this", "what's that", "what are these",
                "what do you see", "what can you see", "what am i looking at", "what is in front of me",
                "what's in front of me", "what am i holding", "what is in my hand", "what's in my hand",
                "read this label for me", "read this text for me", "read the label", "read what is written",
                "how many people are here", "how many people in front", "who is in front of me",
                "describe what you see", "look at this", "take a look", "see and tell me",
                "see what this is", "can you see this", "tell me what you see"
            )

            for (phrase in visualPhrases) {
                if (q.contains(phrase)) return true
            }

            // Regex patterns for flexible matching
            val regexes = listOf(
                Regex(".*(shirt|tshirt|clothes|dress|pant|kapde|pehni|pehna).*(color|colour|rang|kaun|kaisa).*"),
                Regex(".*(color|colour|rang).*(shirt|tshirt|clothes|kapde).*"),
                Regex(".*(what|kya).*(holding|pakda|haath|hand).*"),
                Regex(".*(see|look|dekho|dikh).*(front|samne|saamne|this|yeh|ye).*"),
                Regex(".*(read|padho|padh).*(label|text|board|sign|written|likha).*"),
                Regex(".*(people|log|person).*(front|here|samne|saamne).*")
            )

            if (regexes.any { it.matches(q) }) return true

            // Follow-up questions about the same captured scene
            if (hasRecentCapture() && isFollowUpQuestion(q)) {
                return true
            }

            return false
        }

        /**
         * Checks if the question is a follow-up about the previously captured image scene.
         */
        fun isFollowUpQuestion(rawQuery: String): Boolean {
            val q = rawQuery.lowercase().trim()
            val followUpPhrases = listOf(
                "aur kya dikh raha", "aur kya hai", "aur kya h", "uske peeche kya hai",
                "uske bagal me kya hai", "iske baare me aur batao", "aur kuch dikh raha",
                "what else is there", "what else do you see", "what is behind it",
                "what's behind that", "tell me more about what you see", "and what else",
                "aur batao iske baare me", "aur kuch hai"
            )
            return followUpPhrases.any { q.contains(it) }
        }

        /**
         * Determines if the user is asking about their face / selfie, requiring the front camera.
         */
        fun preferFrontCamera(rawQuery: String): Boolean {
            val q = rawQuery.lowercase().trim()
            val frontKeywords = listOf(
                "front camera", "selfie", "front se", "mera chehra", "my face",
                "mere baal", "my hair", "my eyes", "meri aankh", "mera face",
                "front cam", "mere baal kaise"
            )
            return frontKeywords.any { q.contains(it) }
        }
    }

    init {
        AgentToolRegistry.registerTool(this)
        // Also register under alias
        AgentToolRegistry.registerTool(object : AgentTool {
            override val name: String = "camera_vision"
            override val description: String = this@CameraVisionTool.description
            override val parameterSchema: String = this@CameraVisionTool.parameterSchema
            override suspend fun execute(parameters: Map<String, Any?>) = this@CameraVisionTool.execute(parameters)
        })
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val question = (parameters["question"] as? String ?: "").trim()
        val facingParam = (parameters["camera_facing"] as? String)?.lowercase()?.trim()
        val isFront = when (facingParam) {
            "front" -> true
            "back" -> false
            else -> preferFrontCamera(question)
        }

        return seeAndAnswer(
            question = if (question.isNotBlank()) question else "What do you see in this photo?",
            useFrontCamera = isFront,
            forceRecapture = false
        )
    }

    /**
     * Core execution pipeline:
     * 1. Check CAMERA permission
     * 2. Determine if follow-up cached frame should be reused
     * 3. Provide visual orb feedback ("LOOKING" state + shutter pulse)
     * 4. Capture single still frame via CameraX (fallback Camera2)
     * 5. Resize to ~1024px on long edge and compress to JPEG Base64
     * 6. Send to Gemini vision model with prompt
     * 7. Return concise, direct answer
     */
    suspend fun seeAndAnswer(
        question: String,
        useFrontCamera: Boolean = false,
        forceRecapture: Boolean = false
    ): ToolExecutionResult = withContext(Dispatchers.IO) {
        // 1. Permission check
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return@withContext ToolExecutionResult(
                success = false,
                output = "Camera permission is required so INSHAKE can see what you are pointing at. Please grant camera access.",
                actionTag = "CAMERA_PERMISSION_REQUIRED"
            )
        }

        // 2. Check for follow-up reuse
        val isFollowUp = !forceRecapture && isFollowUpQuestion(question)
        val cachedBase64 = if (isFollowUp) getCachedBase64() else null

        val imageBase64: String
        if (cachedBase64 != null) {
            Log.d(TAG, "Reusing recent cached frame for follow-up question: \"$question\"")
            imageBase64 = cachedBase64
        } else {
            // 3. Orb & shutter feedback
            withContext(Dispatchers.Main) {
                FloatingOverlayController.setLooking(true)
                try {
                    val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
                    toneGen.release()
                } catch (_: Throwable) {}
            }

            // Brief optical focus delay for visual orb shutter pulse
            delay(300)

            // 4. Capture single still frame
            val capturedBitmap = captureSingleStillFrame(useFrontCamera)
            withContext(Dispatchers.Main) {
                FloatingOverlayController.setLooking(false)
                FloatingOverlayController.setProcessing(true)
            }

            if (capturedBitmap == null) {
                return@withContext ToolExecutionResult(
                    success = false,
                    output = "Unable to capture camera frame. Please ensure camera is not in use by another app.",
                    actionTag = "CAMERA_CAPTURE_FAILED"
                )
            }

            // 5. Resize & compress (~1024px max edge)
            val optimizedBitmap = resizeBitmap(capturedBitmap, MAX_VISION_DIMENSION)
            val base64 = bitmapToBase64(optimizedBitmap, 80)
            saveCachedBase64(base64)
            imageBase64 = base64
        }

        // 6. Query Gemini Vision Model
        val answer = queryGeminiVision(question, imageBase64)

        withContext(Dispatchers.Main) {
            FloatingOverlayController.setProcessing(false)
        }

        ToolExecutionResult(
            success = true,
            output = answer,
            actionTag = "SEE_AND_ANSWER",
            metadata = mapOf(
                "question" to question,
                "reused_cache" to (cachedBase64 != null),
                "front_camera" to useFrontCamera
            )
        )
    }

    /**
     * Captures a single still frame using CameraX with a headless lifecycle.
     * Falls back to Camera2 API directly if CameraX encounters any background service restrictions.
     */
    private suspend fun captureSingleStillFrame(useFrontCamera: Boolean): Bitmap? {
        val lensFacing = if (useFrontCamera) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK

        // Attempt 1: CameraX
        val cameraXResult = withTimeoutOrNull(3500) {
            captureWithCameraX(lensFacing)
        }
        if (cameraXResult != null) {
            return cameraXResult
        }

        Log.w(TAG, "CameraX capture timed out or failed; falling back to Camera2 headless engine.")

        // Attempt 2: Camera2 fallback (fully headless, zero lifecycle dependency)
        return withTimeoutOrNull(4000) {
            captureWithCamera2(useFrontCamera)
        }
    }

    /**
     * Headless CameraX ImageCapture pipeline.
     */
    private suspend fun captureWithCameraX(lensFacing: Int): Bitmap? = suspendCancellableCoroutine { continuation ->
        val executor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                if (!cameraProvider.hasCamera(cameraSelector)) {
                    Log.w(TAG, "Target lens facing not available on device: $lensFacing")
                    continuation.resume(null)
                    return@addListener
                }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(android.view.Surface.ROTATION_0)
                    .build()

                val headlessLifecycle = HeadlessLifecycleOwner()
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(headlessLifecycle, cameraSelector, imageCapture)

                imageCapture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(imageProxy: ImageProxy) {
                        try {
                            val bitmap = imageProxyToBitmap(imageProxy)
                            imageProxy.close()
                            cameraProvider.unbindAll()
                            headlessLifecycle.destroy()
                            if (continuation.isActive) continuation.resume(bitmap)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error decoding imageProxy", e)
                            imageProxy.close()
                            cameraProvider.unbindAll()
                            headlessLifecycle.destroy()
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e(TAG, "CameraX ImageCapture error: ${exception.message}", exception)
                        cameraProvider.unbindAll()
                        headlessLifecycle.destroy()
                        if (continuation.isActive) continuation.resume(null)
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize CameraX: ${e.message}", e)
                if (continuation.isActive) continuation.resume(null)
            }
        }, executor)
    }

    /**
     * Camera2 headless fallback engine.
     * Operates completely in background without SurfaceView or Activity lifecycle.
     */
    private suspend fun captureWithCamera2(useFrontCamera: Boolean): Bitmap? = suspendCancellableCoroutine { continuation ->
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (cameraManager == null) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        val thread = HandlerThread("Camera2HeadlessThread").apply { start() }
        val handler = Handler(thread.looper)

        try {
            val targetFacing = if (useFrontCamera) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            var targetCameraId: String? = null

            for (id in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing == targetFacing) {
                    targetCameraId = id
                    break
                }
            }

            if (targetCameraId == null) {
                targetCameraId = cameraManager.cameraIdList.firstOrNull()
            }

            if (targetCameraId == null) {
                thread.quitSafely()
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            val imageReader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 2)
            var cameraDevice: CameraDevice? = null

            imageReader.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage()
                if (image != null) {
                    try {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        image.close()
                        reader.close()
                        cameraDevice?.close()
                        thread.quitSafely()
                        if (continuation.isActive) continuation.resume(bitmap)
                    } catch (e: Exception) {
                        image.close()
                        reader.close()
                        cameraDevice?.close()
                        thread.quitSafely()
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            }, handler)

            cameraManager.openCamera(targetCameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    try {
                        val surfaces = listOf(imageReader.surface)
                        camera.createCaptureSession(surfaces, object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                try {
                                    val captureBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                        addTarget(imageReader.surface)
                                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                    }
                                    session.capture(captureBuilder.build(), null, handler)
                                } catch (e: Exception) {
                                    Log.e(TAG, "Camera2 session capture error", e)
                                    camera.close()
                                    imageReader.close()
                                    thread.quitSafely()
                                    if (continuation.isActive) continuation.resume(null)
                                }
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                camera.close()
                                imageReader.close()
                                thread.quitSafely()
                                if (continuation.isActive) continuation.resume(null)
                            }
                        }, handler)
                    } catch (e: Exception) {
                        camera.close()
                        imageReader.close()
                        thread.quitSafely()
                        if (continuation.isActive) continuation.resume(null)
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    imageReader.close()
                    thread.quitSafely()
                    if (continuation.isActive) continuation.resume(null)
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    imageReader.close()
                    thread.quitSafely()
                    if (continuation.isActive) continuation.resume(null)
                }
            }, handler)

        } catch (e: Exception) {
            Log.e(TAG, "Camera2 open error", e)
            thread.quitSafely()
            if (continuation.isActive) continuation.resume(null)
        }
    }

    /**
     * Converts CameraX ImageProxy to an oriented Bitmap.
     */
    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
        val buffer: ByteBuffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
        return bitmap
    }

    /**
     * Resizes the bitmap to have its longest edge <= maxDimension while preserving aspect ratio.
     */
    private fun resizeBitmap(original: Bitmap, maxDimension: Int): Bitmap {
        val width = original.width
        val height = original.height
        if (width <= maxDimension && height <= maxDimension) return original

        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (width >= height) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true)
    }

    /**
     * Compresses bitmap to JPEG Base64.
     */
    private fun bitmapToBase64(bitmap: Bitmap, quality: Int): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Sends the image + user's question to Gemini multimodal vision models.
     */
    private suspend fun queryGeminiVision(question: String, base64Jpeg: String): String {
        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isBlank()) {
            return "Vision model API key is not configured. Please enter your Gemini API key in Settings."
        }

        val visionInstruction = """
You are INSHAKE Vision Assistant. The user captured this photo and asked:
"$question"

Instructions:
- Keep your answer concise, direct, and accurate (1-2 sentences maximum).
- Match the user's language (Hindi, Hinglish, or English).
- Example: If asked "batao maine kis color ki shirt pehni hai", answer directly: "Aapne blue color ki shirt pehni hai."
- If asked "yeh kya hai", identify the object or scene immediately: "Yeh ek black wireless mouse hai."
- If asked "what am I holding", answer: "You are holding a blue ballpoint pen."
- Do NOT include fluff like "In this photo I see" or "Based on the image". Give the direct answer immediately.
""".trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Jpeg)),
                        GeminiPart(text = visionInstruction)
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.3f,
                maxOutputTokens = 350
            )
        )

        val modelsToTry = listOf("gemini-3.5-flash", "gemini-flash-latest", "gemini-3.1-flash-lite-preview", "gemini-3.1-pro-preview")

        for (model in modelsToTry) {
            try {
                val response = GeminiApiClient.service.generateContent(model, apiKey, request)
                val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                if (!text.isNullOrBlank()) {
                    return text
                }
            } catch (e: Exception) {
                Log.w(TAG, "Model $model vision call failed: ${e.message}")
            }
        }

        return "I was unable to analyze what I saw right now. Please try again."
    }

    /**
     * Lightweight Headless LifecycleOwner for CameraX in background services.
     */
    private class HeadlessLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.CREATED
            currentState = Lifecycle.State.STARTED
            currentState = Lifecycle.State.RESUMED
        }

        override val lifecycle: Lifecycle get() = registry

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }
}
