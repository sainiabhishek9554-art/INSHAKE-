package com.example.data.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.service.DocumentParsingService
import com.example.data.service.DocumentValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class AttachedMediaFile(
    val uriString: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val base64Data: String? = null,
    val textContent: String? = null,
    val isImage: Boolean = false,
    val isPdf: Boolean = false,
    val isDocx: Boolean = false,
    val isText: Boolean = false,
    val wordCount: Int = 0,
    val validationError: String? = null,
    val geminiFileUri: String? = null,
    val geminiFileName: String? = null,
    val fileBytes: ByteArray? = null,
    val thumbnailBitmap: Bitmap? = null
) {
    val isValid: Boolean
        get() = validationError == null

    val typeBadge: String
        get() = when {
            isDocx -> "DOCX WORD"
            isPdf -> "PDF DOC"
            isImage -> "IMAGE"
            isText -> "TEXT / CODE"
            else -> "DOCUMENT"
        }

    val formattedSize: String
        get() {
            return when {
                sizeBytes >= 1024 * 1024 -> String.format("%.1f MB", sizeBytes / (1024f * 1024f))
                sizeBytes >= 1024 -> String.format("%.1f KB", sizeBytes / 1024f)
                sizeBytes > 0 -> "$sizeBytes B"
                else -> ""
            }
        }
}

object MediaAttachmentHelper {
    suspend fun loadFromUri(context: Context, uri: Uri): AttachedMediaFile? = withContext(Dispatchers.IO) {
        when (val res = DocumentParsingService.validateAndParse(context, uri)) {
            is DocumentValidationResult.Success -> {
                res.mediaFile.copy(fileBytes = res.fileBytes)
            }
            is DocumentValidationResult.Failure -> {
                var fileName = "document"
                try {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (cursor.moveToFirst() && idx != -1) {
                            cursor.getString(idx)?.let { fileName = it }
                        }
                    }
                } catch (_: Exception) {}

                AttachedMediaFile(
                    uriString = uri.toString(),
                    fileName = fileName,
                    mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream",
                    sizeBytes = 0L,
                    validationError = res.userFriendlyReason
                )
            }
        }
    }

    suspend fun processUri(context: Context, uri: Uri): AttachedMediaFile? = loadFromUri(context, uri)

    suspend fun validateAndLoad(context: Context, uri: Uri): DocumentValidationResult =
        DocumentParsingService.validateAndParse(context, uri)
}
