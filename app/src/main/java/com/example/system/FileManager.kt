package com.example.system

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * File category for MediaStore query filtering.
 */
enum class FileCategory {
    SCREENSHOT,
    DOWNLOAD,
    DOCUMENT,
    IMAGE,
    AUDIO,
    VIDEO,
    ALL
}

/**
 * Structured data representation of a discovered device file.
 */
data class DeviceFileItem(
    val id: Long,
    val displayName: String,
    val uri: Uri,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAdded: Long,
    val bucketName: String,
    val relativePath: String = "",
    val isScreenshot: Boolean = false
) {
    val formattedSize: String
        get() {
            val kb = sizeBytes / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
                mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
                kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
                else -> "$sizeBytes B"
            }
        }

    val formattedDate: String
        get() = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(dateAdded * 1000L))
}

/**
 * Result returned from a file operation.
 */
data class FileOperationResult(
    val success: Boolean,
    val message: String,
    val files: List<DeviceFileItem> = emptyList(),
    val requiresConfirmation: Boolean = false,
    val pendingAction: String? = null
)

/**
 * InshakeFileManager: Fast MediaStore querying, multi-app sharing,
 * safe deletion with confirmation, and file movement.
 */
object InshakeFileManager {

    private const val TAG = "InshakeFileManager"

    // Last queried file stored for follow-up actions (e.g. "WhatsApp pe bhejo" or "delete kar do")
    var lastFoundFile: DeviceFileItem? = null
        private set

    /**
     * Finds files indexed in MediaStore by query, category, and recency.
     */
    suspend fun findFiles(
        context: Context,
        query: String = "",
        category: FileCategory = FileCategory.ALL,
        recency: String = "ANY", // "RECENT", "TODAY", "YESTERDAY", "ANY"
        limit: Int = 10
    ): List<DeviceFileItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<DeviceFileItem>()
        val contentResolver = context.contentResolver

        val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (category) {
                FileCategory.SCREENSHOT, FileCategory.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                FileCategory.DOWNLOAD -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL)
                FileCategory.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                FileCategory.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                FileCategory.DOCUMENT, FileCategory.ALL -> MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
            }
        } else {
            when (category) {
                FileCategory.SCREENSHOT, FileCategory.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                FileCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                FileCategory.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                else -> MediaStore.Files.getContentUri("external")
            }
        }

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.MediaColumns.BUCKET_DISPLAY_NAME else MediaStore.MediaColumns.DATA,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.MediaColumns.RELATIVE_PATH else MediaStore.MediaColumns.DATA
        )

        val selectionArgs = mutableListOf<String>()
        val selectionClauses = mutableListOf<String>()

        // 1. Filter Category & Buckets
        when (category) {
            FileCategory.SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    selectionClauses.add("(${MediaStore.MediaColumns.BUCKET_DISPLAY_NAME} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?)")
                    selectionArgs.add("%Screenshot%")
                    selectionArgs.add("%Screenshot%")
                } else {
                    selectionClauses.add("(${MediaStore.MediaColumns.DATA} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?)")
                    selectionArgs.add("%Screenshot%")
                    selectionArgs.add("%Screenshot%")
                }
            }
            FileCategory.DOCUMENT -> {
                selectionClauses.add("(${MediaStore.MediaColumns.MIME_TYPE} LIKE ? OR ${MediaStore.MediaColumns.MIME_TYPE} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?)")
                selectionArgs.add("%pdf%")
                selectionArgs.add("%document%")
                selectionArgs.add("%.pdf")
            }
            FileCategory.DOWNLOAD -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    selectionClauses.add("(${MediaStore.MediaColumns.BUCKET_DISPLAY_NAME} LIKE ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?)")
                    selectionArgs.add("%Download%")
                    selectionArgs.add("%Download%")
                }
            }
            else -> {}
        }

        // 2. Filter Text Query
        if (query.isNotBlank()) {
            selectionClauses.add("${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?")
            selectionArgs.add("%$query%")
        }

        // 3. Filter Recency
        val nowSec = System.currentTimeMillis() / 1000L
        when (recency.uppercase()) {
            "RECENT", "TODAY" -> {
                selectionClauses.add("${MediaStore.MediaColumns.DATE_ADDED} >= ?")
                selectionArgs.add((nowSec - 86400L).toString()) // Last 24 hours
            }
            "YESTERDAY" -> {
                selectionClauses.add("${MediaStore.MediaColumns.DATE_ADDED} >= ? AND ${MediaStore.MediaColumns.DATE_ADDED} <= ?")
                selectionArgs.add((nowSec - 172800L).toString())
                selectionArgs.add((nowSec - 86400L).toString())
            }
        }

        val selection = if (selectionClauses.isNotEmpty()) selectionClauses.joinToString(" AND ") else null
        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC LIMIT $limit"

        try {
            val cursor: Cursor? = contentResolver.query(
                collectionUri,
                projection,
                selection,
                if (selectionArgs.isNotEmpty()) selectionArgs.toTypedArray() else null,
                sortOrder
            )

            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) c.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME) else -1
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val name = c.getString(nameCol) ?: "Unknown File"
                    val mime = if (mimeCol != -1) c.getString(mimeCol) ?: "application/octet-stream" else "application/octet-stream"
                    val size = if (sizeCol != -1) c.getLong(sizeCol) else 0L
                    val date = if (dateCol != -1) c.getLong(dateCol) else 0L
                    val bucket = if (bucketCol != -1) c.getString(bucketCol) ?: "" else ""
                    val path = if (pathCol != -1) c.getString(pathCol) ?: "" else ""

                    val contentUri = ContentUris.withAppendedId(collectionUri, id)
                    val isScreenshot = bucket.contains("Screenshot", ignoreCase = true) ||
                            name.contains("Screenshot", ignoreCase = true) ||
                            path.contains("Screenshot", ignoreCase = true)

                    val item = DeviceFileItem(
                        id = id,
                        displayName = name,
                        uri = contentUri,
                        mimeType = mime,
                        sizeBytes = size,
                        dateAdded = date,
                        bucketName = bucket,
                        relativePath = path,
                        isScreenshot = isScreenshot
                    )
                    results.add(item)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query MediaStore files: ${e.message}", e)
        }

        if (results.isNotEmpty()) {
            lastFoundFile = results.first()
        }

        results
    }

    /**
     * Sends/shares a file to another app (e.g. WhatsApp, Telegram, Gmail) or general Share Chooser.
     */
    fun sendFile(
        context: Context,
        fileItem: DeviceFileItem?,
        targetApp: String = "",
        contact: String = ""
    ): Pair<Boolean, String> {
        val targetFile = fileItem ?: lastFoundFile
        if (targetFile == null) {
            return Pair(false, "No file selected. Please find or specify a file first.")
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (targetFile.mimeType.isNotBlank()) targetFile.mimeType else "*/*"
            putExtra(Intent.EXTRA_STREAM, targetFile.uri)
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            if (contact.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, "Sending ${targetFile.displayName} to $contact")
            }
        }

        val resolvedPackage = when (targetApp.lowercase().trim()) {
            "whatsapp", "wa" -> "com.whatsapp"
            "telegram" -> "org.telegram.messenger"
            "gmail", "email", "mail" -> "com.google.android.gm"
            "drive", "google drive" -> "com.google.android.apps.docs"
            "instagram" -> "com.instagram.android"
            "bluetooth" -> "com.android.bluetooth"
            else -> ""
        }

        return try {
            if (resolvedPackage.isNotBlank()) {
                shareIntent.setPackage(resolvedPackage)
                context.startActivity(shareIntent)
                val appLabel = targetApp.replaceFirstChar { it.uppercase() }
                Pair(true, "Opening $appLabel to send \"${targetFile.displayName}\".")
            } else {
                val chooser = Intent.createChooser(shareIntent, "Share ${targetFile.displayName} via").apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(chooser)
                Pair(true, "Prepared \"${targetFile.displayName}\" for sharing.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share file: ${e.message}", e)
            Pair(false, "Failed to send file: ${e.message}")
        }
    }

    /**
     * Deletes a file from MediaStore with explicit confirmation check.
     */
    suspend fun deleteFile(
        context: Context,
        fileItem: DeviceFileItem?,
        confirmed: Boolean = false
    ): FileOperationResult = withContext(Dispatchers.IO) {
        val targetFile = fileItem ?: lastFoundFile
        if (targetFile == null) {
            return@withContext FileOperationResult(false, "No file found to delete.")
        }

        if (!confirmed) {
            val confirmPrompt = "Are you sure you want to delete \"${targetFile.displayName}\" (${targetFile.formattedSize})?"
            return@withContext FileOperationResult(
                success = false,
                message = confirmPrompt,
                files = listOf(targetFile),
                requiresConfirmation = true,
                pendingAction = "CONFIRM_DELETE"
            )
        }

        try {
            val rows = context.contentResolver.delete(targetFile.uri, null, null)
            if (rows > 0) {
                if (lastFoundFile?.id == targetFile.id) {
                    lastFoundFile = null
                }
                BackgroundActivityLogManager.logActivity(
                    title = "🗑️ File Deleted: ${targetFile.displayName}",
                    description = "Deleted ${targetFile.formattedSize} from storage.",
                    category = "SYSTEM",
                    appSource = "INSHAKE Files"
                )
                FileOperationResult(true, "\"${targetFile.displayName}\" has been deleted.")
            } else {
                FileOperationResult(false, "Could not delete \"${targetFile.displayName}\" (permission or system lock).")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting file: ${e.message}", e)
            FileOperationResult(false, "Error deleting file: ${e.message}")
        }
    }
}

/**
 * FileManagementTool: Universal AgentTool for voice commands and Gemini models.
 */
class FileManagementTool(private val context: Context) : AgentTool {
    override val name: String = "file_management"
    override val description: String =
        "Search indexed device files (screenshots, PDFs, downloads, media), share files directly to WhatsApp/Telegram/Gmail, and delete files with voice confirmation."
    override val parameterSchema: String =
        """{"action": "String ('find_file' | 'send_file' | 'delete_file' | 'get_last_screenshot')", "query": "String (optional)", "type": "String ('screenshot' | 'download' | 'document' | 'image' | 'all')", "target_app": "String ('whatsapp' | 'telegram' | 'gmail' | optional)", "contact": "String (optional)", "confirmed": "Boolean (optional)"}"""

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val action = (parameters["action"] as? String ?: "").lowercase().trim()
        val query = (parameters["query"] as? String ?: "").trim()
        val typeStr = (parameters["type"] as? String ?: "all").uppercase().trim()
        val targetApp = (parameters["target_app"] as? String ?: parameters["app"] as? String ?: "").trim()
        val contact = (parameters["contact"] as? String ?: "").trim()
        val confirmed = (parameters["confirmed"] as? Boolean) ?: false

        val category = when {
            action == "get_last_screenshot" || typeStr.contains("SCREENSHOT") -> FileCategory.SCREENSHOT
            typeStr.contains("DOWNLOAD") -> FileCategory.DOWNLOAD
            typeStr.contains("DOC") || typeStr.contains("PDF") -> FileCategory.DOCUMENT
            typeStr.contains("IMAGE") || typeStr.contains("PHOTO") -> FileCategory.IMAGE
            typeStr.contains("AUDIO") -> FileCategory.AUDIO
            typeStr.contains("VIDEO") -> FileCategory.VIDEO
            else -> FileCategory.ALL
        }

        return when {
            action == "find_file" || action == "get_last_screenshot" || action == "search" -> {
                val files = InshakeFileManager.findFiles(context, query = query, category = category, limit = 5)
                if (files.isEmpty()) {
                    ToolExecutionResult(false, "No matching files found on storage.")
                } else {
                    val first = files.first()
                    val fileListStr = files.joinToString("\n") { "• ${it.displayName} (${it.formattedSize}, ${it.formattedDate})" }
                    val speech = "Found ${files.size} file${if (files.size > 1) "s" else ""}. Most recent is ${first.displayName} (${first.formattedSize})."
                    ToolExecutionResult(
                        success = true,
                        output = "$speech\n\n$fileListStr",
                        actionTag = "FIND_FILES",
                        metadata = mapOf("file_id" to first.id, "file_name" to first.displayName, "file_uri" to first.uri.toString())
                    )
                }
            }

            action == "send_file" || action == "share_file" -> {
                // First try to find matching file if query specified, else use lastFoundFile
                var targetFile = InshakeFileManager.lastFoundFile
                if (query.isNotBlank() || category != FileCategory.ALL) {
                    val matching = InshakeFileManager.findFiles(context, query = query, category = category, limit = 1)
                    if (matching.isNotEmpty()) {
                        targetFile = matching.first()
                    }
                }

                if (targetFile == null) {
                    val searchAttempt = InshakeFileManager.findFiles(context, category = FileCategory.ALL, limit = 1)
                    targetFile = searchAttempt.firstOrNull()
                }

                val (success, message) = InshakeFileManager.sendFile(context, targetFile, targetApp, contact)
                ToolExecutionResult(success, message, actionTag = "SEND_FILE")
            }

            action == "delete_file" -> {
                var targetFile = InshakeFileManager.lastFoundFile
                if (query.isNotBlank() || category != FileCategory.ALL) {
                    val matching = InshakeFileManager.findFiles(context, query = query, category = category, limit = 1)
                    if (matching.isNotEmpty()) {
                        targetFile = matching.first()
                    }
                }

                val res = InshakeFileManager.deleteFile(context, targetFile, confirmed = confirmed)
                ToolExecutionResult(
                    success = res.success,
                    output = res.message,
                    actionTag = if (res.requiresConfirmation) "CONFIRM_DELETE_FILE" else "DELETE_FILE",
                    metadata = mapOf("requires_confirmation" to res.requiresConfirmation)
                )
            }

            else -> ToolExecutionResult(false, "Unknown file management action: $action")
        }
    }
}
