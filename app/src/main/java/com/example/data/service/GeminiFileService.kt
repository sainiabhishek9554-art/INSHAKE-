package com.example.data.service

import android.util.Log
import com.example.data.api.GeminiApiClient
import com.example.data.model.GeminiFileData
import com.example.data.model.GeminiPart
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiUploadedFile(
    @Json(name = "name") val name: String, // e.g. "files/abc123xyz"
    @Json(name = "displayName") val displayName: String? = null,
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "sizeBytes") val sizeBytes: String? = null,
    @Json(name = "uri") val uri: String, // e.g. "https://generativelanguage.googleapis.com/v1beta/files/abc123xyz"
    @Json(name = "state") val state: String? = "ACTIVE", // "PROCESSING", "ACTIVE", "FAILED"
    @Json(name = "createTime") val createTime: String? = null,
    @Json(name = "expirationTime") val expirationTime: String? = null
)

/**
 * Service for interacting with the Google Gemini File API.
 * Ingests files (PDFs, images, documents) into the Gemini File Store,
 * enabling direct Retrieval-Augmented Generation (RAG) and multimodal reasoning.
 */
object GeminiFileService {
    private const val TAG = "GeminiFileService"
    private const val BASE_UPLOAD_URL = "https://generativelanguage.googleapis.com/upload/v1beta/files"
    private const val BASE_FILES_URL = "https://generativelanguage.googleapis.com/v1beta"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    /**
     * Uploads file bytes (PDF, Image, DOCX, TXT) to the Gemini File API.
     * Uses the standard resumable media upload protocol.
     * Returns the uploaded file metadata with the persistent `uri`.
     */
    suspend fun uploadFile(
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String
    ): GeminiUploadedFile? = withContext(Dispatchers.IO) {
        val apiKey = GeminiApiClient.getApiKey()
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not configured, skipping File API upload.")
            return@withContext null
        }

        try {
            Log.d(TAG, "Initiating Gemini File API upload for '$fileName' (${fileBytes.size} bytes, $mimeType)")

            // Step 1: Start resumable upload session
            val metadataJson = JSONObject().apply {
                put("file", JSONObject().apply {
                    put("display_name", fileName)
                })
            }.toString()

            val initRequest = Request.Builder()
                .url("$BASE_UPLOAD_URL?key=$apiKey")
                .addHeader("X-Goog-Upload-Protocol", "resumable")
                .addHeader("X-Goog-Upload-Command", "start")
                .addHeader("X-Goog-Upload-Header-Content-Length", fileBytes.size.toString())
                .addHeader("X-Goog-Upload-Header-Content-Type", mimeType)
                .addHeader("Content-Type", "application/json")
                .post(metadataJson.toRequestBody("application/json".toMediaTypeOrNull()))
                .build()

            val initResponse = httpClient.newCall(initRequest).execute()
            if (!initResponse.isSuccessful) {
                val errorBody = initResponse.body?.string()
                Log.e(TAG, "Failed to initiate file upload. HTTP ${initResponse.code}: $errorBody")
                return@withContext null
            }

            val uploadUrl = initResponse.header("X-Goog-Upload-URL")
                ?: initResponse.header("x-goog-upload-url")
            if (uploadUrl.isNullOrBlank()) {
                Log.e(TAG, "Gemini File API did not return X-Goog-Upload-URL header.")
                return@withContext null
            }

            // Step 2: Upload file bytes to the upload URL
            val uploadRequest = Request.Builder()
                .url(uploadUrl)
                .addHeader("Content-Length", fileBytes.size.toString())
                .addHeader("X-Goog-Upload-Offset", "0")
                .addHeader("X-Goog-Upload-Command", "upload, finalize")
                .post(fileBytes.toRequestBody(mimeType.toMediaTypeOrNull()))
                .build()

            val uploadResponse = httpClient.newCall(uploadRequest).execute()
            val responseBody = uploadResponse.body?.string()

            if (!uploadResponse.isSuccessful || responseBody.isNullOrBlank()) {
                Log.e(TAG, "Failed to upload file bytes. HTTP ${uploadResponse.code}: $responseBody")
                return@withContext null
            }

            Log.d(TAG, "Upload response received: $responseBody")
            val jsonObject = JSONObject(responseBody)
            val fileObj = jsonObject.optJSONObject("file") ?: jsonObject

            val name = fileObj.getString("name")
            val displayName = fileObj.optString("displayName", fileName)
            val detectedMime = fileObj.optString("mimeType", mimeType)
            val size = fileObj.optString("sizeBytes", fileBytes.size.toString())
            val uri = fileObj.optString("uri", "https://generativelanguage.googleapis.com/v1beta/$name")
            var state = fileObj.optString("state", "ACTIVE")

            var result = GeminiUploadedFile(
                name = name,
                displayName = displayName,
                mimeType = detectedMime,
                sizeBytes = size,
                uri = uri,
                state = state
            )

            // If file is still PROCESSING (common for large PDFs), poll briefly
            if (state == "PROCESSING") {
                result = pollFileStatusUntilActive(name, apiKey) ?: result
            }

            Log.i(TAG, "Successfully ingested file via Gemini File API: uri=${result.uri}, state=${result.state}")
            return@withContext result
        } catch (e: Exception) {
            Log.e(TAG, "Exception during Gemini File API upload: ${e.message}", e)
            return@withContext null
        }
    }

    /**
     * Polls the Gemini File API until the file is ACTIVE or timed out (max 5 attempts).
     */
    private suspend fun pollFileStatusUntilActive(
        fileNameResource: String,
        apiKey: String
    ): GeminiUploadedFile? = withContext(Dispatchers.IO) {
        val cleanName = fileNameResource.removePrefix("/")
        val pollUrl = "$BASE_FILES_URL/$cleanName?key=$apiKey"

        for (attempt in 1..5) {
            delay(1000)
            try {
                val req = Request.Builder().url(pollUrl).get().build()
                val resp = httpClient.newCall(req).execute()
                val body = resp.body?.string()
                if (resp.isSuccessful && !body.isNullOrBlank()) {
                    val json = JSONObject(body)
                    val state = json.optString("state", "ACTIVE")
                    if (state == "ACTIVE") {
                        return@withContext GeminiUploadedFile(
                            name = json.optString("name", fileNameResource),
                            displayName = json.optString("displayName"),
                            mimeType = json.optString("mimeType", "application/pdf"),
                            sizeBytes = json.optString("sizeBytes"),
                            uri = json.optString("uri", "https://generativelanguage.googleapis.com/v1beta/$fileNameResource"),
                            state = state
                        )
                    } else if (state == "FAILED") {
                        Log.e(TAG, "File processing failed on Gemini File API: $body")
                        return@withContext null
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error polling file status: ${e.message}")
            }
        }
        null
    }

    /**
     * Creates a GeminiPart with fileData referencing the ingested Gemini File API URI.
     */
    fun createPartFromFile(file: GeminiUploadedFile): GeminiPart {
        return GeminiPart(
            fileData = GeminiFileData(
                mimeType = file.mimeType,
                fileUri = file.uri
            )
        )
    }
}
