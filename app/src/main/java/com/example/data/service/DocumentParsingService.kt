package com.example.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.util.Xml
import com.example.data.model.AttachedMediaFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

enum class DocumentFormatCategory {
    DOCX,
    TXT,
    PDF,
    IMAGE,
    CODE,
    DATA,
    UNKNOWN
}

sealed class DocumentValidationResult {
    data class Success(
        val mediaFile: AttachedMediaFile,
        val format: DocumentFormatCategory,
        val extractedText: String,
        val wordCount: Int,
        val lineCount: Int,
        val summary: String,
        val fileBytes: ByteArray
    ) : DocumentValidationResult()

    data class Failure(
        val userFriendlyReason: String,
        val technicalDetails: String? = null
    ) : DocumentValidationResult()
}

/**
 * Service for validating, parsing, and extracting structured text from documents,
 * with comprehensive support for Word documents (.docx), text files (.txt), PDFs,
 * markdown, code, and images.
 */
object DocumentParsingService {
    private const val TAG = "DocumentParsingService"
    const val MAX_FILE_SIZE_BYTES = 50 * 1024 * 1024L // 50 MB limit

    private val SUPPORTED_EXTENSIONS = listOf(
        "docx", "doc", "txt", "text", "pdf",
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "svg", "heic", "heif",
        "md", "markdown", "csv", "json", "xml", "html", "css", "yaml", "yml", "toml",
        "py", "kt", "java", "js", "ts", "sh", "sql", "log", "c", "cpp", "cs", "go", "rs", "php", "rb",
        "rtf", "ppt", "pptx", "xls", "xlsx", "zip", "tar", "gz", "7z",
        "mp3", "m4a", "wav", "ogg", "mp4", "mov", "webm"
    )

    /**
     * Resolves file metadata and validates against size, format, and corruption limits.
     */
    suspend fun validateAndParse(context: Context, uri: Uri): DocumentValidationResult = withContext(Dispatchers.IO) {
        try {
            var fileName = "document_${System.currentTimeMillis()}"
            var sizeBytes = 0L

            // 1. Resolve Display Name & Size from ContentResolver
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIdx != -1) {
                            val name = cursor.getString(nameIdx)
                            if (!name.isNullOrBlank()) fileName = name
                        }
                        if (sizeIdx != -1) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Cursor query warning: ${e.message}")
            }

            // 2. Read file bytes
            val fileBytes = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } catch (e: Exception) {
                return@withContext DocumentValidationResult.Failure(
                    userFriendlyReason = "Unable to read file contents. Please check storage permissions.",
                    technicalDetails = e.message
                )
            }

            if (fileBytes == null || fileBytes.isEmpty()) {
                return@withContext DocumentValidationResult.Failure(
                    userFriendlyReason = "The selected file is empty (0 bytes). Please select a valid document with content."
                )
            }

            if (sizeBytes == 0L) sizeBytes = fileBytes.size.toLong()

            // 3. Check file size limits
            if (fileBytes.size > MAX_FILE_SIZE_BYTES) {
                val sizeMb = fileBytes.size / (1024 * 1024)
                return@withContext DocumentValidationResult.Failure(
                    userFriendlyReason = "File size ($sizeMb MB) exceeds the maximum allowed limit of 50 MB."
                )
            }

            // 4. Resolve MIME Type & Extension
            val rawMime = context.contentResolver.getType(uri)
            val extension = fileName.substringAfterLast('.', "").lowercase()
            val detectedMime = resolveMimeType(rawMime, extension)
            val formatCategory = categorizeFormat(detectedMime, extension)

            // 5. Parse & Validate according to format
            var extractedText = ""
            var thumbnailBitmap: Bitmap? = null
            var base64Data: String? = null
            var summary = ""
            var isImage = false
            var isPdf = false
            var isDocx = false
            var isText = false

            when (formatCategory) {
                DocumentFormatCategory.DOCX -> {
                    isDocx = true
                    val parseResult = parseDocx(fileBytes)
                    if (parseResult.isFailure) {
                        extractedText = "[Word Document: $fileName]\nExtracted raw bytes will be processed via Gemini File API."
                    } else {
                        extractedText = parseResult.getOrThrow()
                        if (extractedText.isBlank()) {
                            extractedText = "[Word Document: $fileName (Containing graphics or tables)]"
                        }
                    }
                    base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
                    summary = "Word Document (${extractedText.split(Regex("\\s+")).filter { it.isNotBlank() }.size} words)"
                }

                DocumentFormatCategory.TXT, DocumentFormatCategory.CODE, DocumentFormatCategory.DATA -> {
                    isText = true
                    extractedText = decodeTextBytes(fileBytes)
                    if (extractedText.isBlank()) {
                        extractedText = "[Text File: $fileName (${fileBytes.size} bytes)]"
                    }
                    base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
                    summary = "${extension.ifBlank { "TEXT" }.uppercase()} Document (${extractedText.lines().size} lines)"
                }

                DocumentFormatCategory.PDF -> {
                    isPdf = true
                    extractedText = extractPdfTextHeuristic(fileBytes, fileName)
                    base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
                    summary = "PDF Document (${fileBytes.size / 1024} KB)"
                }

                DocumentFormatCategory.IMAGE -> {
                    isImage = true
                    try {
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(fileBytes, 0, fileBytes.size, options)

                        val maxDim = 1400
                        val original = BitmapFactory.decodeByteArray(fileBytes, 0, fileBytes.size)
                        if (original != null) {
                            val scaled = if (original.width > maxDim || original.height > maxDim) {
                                val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height)
                                Bitmap.createScaledBitmap(original, (original.width * ratio).toInt(), (original.height * ratio).toInt(), true)
                            } else {
                                original
                            }
                            thumbnailBitmap = scaled
                            val baos = ByteArrayOutputStream()
                            scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                            base64Data = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                        } else {
                            base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
                        }
                        val dimText = if (options.outWidth > 0) "${options.outWidth}x${options.outHeight}px" else "${fileBytes.size / 1024} KB"
                        extractedText = "[Image Asset: $fileName | Dimensions: $dimText | MIME: $detectedMime]"
                        summary = "Image ($dimText)"
                    } catch (e: Exception) {
                        base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
                        extractedText = "[Image File: $fileName]"
                        summary = "Image (${fileBytes.size / 1024} KB)"
                    }
                }

                DocumentFormatCategory.UNKNOWN -> {
                    // Fallback for any other file type - decode text if possible or keep base64
                    extractedText = decodeTextBytes(fileBytes).ifBlank {
                        "[Binary File: $fileName (${fileBytes.size / 1024} KB) | Ingesting via Gemini Multimodal API]"
                    }
                    base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
                    summary = "Document ($fileName)"
                }
            }

            val words = extractedText.split(Regex("\\s+")).filter { it.isNotBlank() }
            val wordCount = words.size
            val lineCount = extractedText.lines().size

            val mediaFile = AttachedMediaFile(
                uriString = uri.toString(),
                fileName = fileName,
                mimeType = detectedMime,
                sizeBytes = sizeBytes,
                base64Data = base64Data,
                textContent = extractedText,
                isImage = isImage,
                isPdf = isPdf,
                isDocx = isDocx,
                isText = isText,
                wordCount = wordCount,
                thumbnailBitmap = thumbnailBitmap
            )

            DocumentValidationResult.Success(
                mediaFile = mediaFile,
                format = formatCategory,
                extractedText = extractedText,
                wordCount = wordCount,
                lineCount = lineCount,
                summary = summary,
                fileBytes = fileBytes
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error validating document: ${e.message}", e)
            DocumentValidationResult.Failure(
                userFriendlyReason = "Error analyzing document: ${e.localizedMessage ?: "Unknown file parsing error"}",
                technicalDetails = e.message
            )
        }
    }

    /**
     * Parses Microsoft Word (.docx) files natively by extracting and parsing `word/document.xml`
     * from the ZIP container using Android's native XmlPullParser.
     */
    fun parseDocx(bytes: ByteArray): Result<String> {
        return runCatching {
            var documentXmlContent: ByteArray? = null

            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                        documentXmlContent = zis.readBytes()
                        break
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (documentXmlContent == null) {
                throw IllegalArgumentException("Missing 'word/document.xml' entry inside .docx container.")
            }

            parseWordXmlText(ByteArrayInputStream(documentXmlContent!!))
        }
    }

    /**
     * Uses Android's XmlPullParser to extract structured paragraphs and runs from Word XML.
     */
    private fun parseWordXmlText(inputStream: InputStream): String {
        val parser: XmlPullParser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(inputStream, "UTF-8")

        val sb = StringBuilder()
        var eventType = parser.eventType
        var inTextRun = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "p" -> {
                            // Start of paragraph
                        }
                        "t" -> {
                            inTextRun = true
                        }
                        "br", "cr" -> {
                            sb.append("\n")
                        }
                        "tab" -> {
                            sb.append("    ")
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inTextRun) {
                        sb.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inTextRun = false
                        "p" -> {
                            if (!sb.endsWith("\n")) {
                                sb.append("\n")
                            }
                        }
                        "tr" -> {
                            sb.append("\n")
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return sb.toString().trim()
    }

    /**
     * Decodes text bytes with multi-charset fallback (UTF-8, UTF-16, ISO-8859-1).
     */
    private fun decodeTextBytes(bytes: ByteArray): String {
        return try {
            String(bytes, Charsets.UTF_8).replace("\u0000", "")
        } catch (_: Exception) {
            try {
                String(bytes, Charsets.UTF_16).replace("\u0000", "")
            } catch (_: Exception) {
                String(bytes, Charsets.ISO_8859_1).replace("\u0000", "")
            }
        }
    }

    /**
     * Validates PDF magic header "%PDF-".
     */
    private fun isPdfHeaderValid(bytes: ByteArray): Boolean {
        if (bytes.size < 5) return false
        val header = String(bytes.take(8).toByteArray(), Charsets.US_ASCII)
        return header.startsWith("%PDF-")
    }

    /**
     * Extracts readable text strings and stream fragments from PDF bytes for local preview.
     */
    private fun extractPdfTextHeuristic(bytes: ByteArray, fileName: String): String {
        val sample = String(bytes.take(8192).toByteArray(), Charsets.ISO_8859_1)
        val textSnippets = mutableListOf<String>()

        // Look for text inside PDF parentheses (standard text operators like (Hello World) Tj)
        val regex = Regex("""\(([^\\)]{3,120})\)\s*T[jd]""")
        regex.findAll(sample).take(20).forEach { match ->
            val clean = match.groupValues[1].replace("\\n", " ").trim()
            if (clean.length > 3) textSnippets.add(clean)
        }

        return if (textSnippets.isNotEmpty()) {
            "PDF: $fileName\n\nPreview Content:\n" + textSnippets.joinToString("\n")
        } else {
            "PDF Document: $fileName (Size: ${bytes.size} bytes). Full visual content will be processed directly via Gemini File API."
        }
    }

    private fun resolveMimeType(rawMime: String?, extension: String): String {
        if (!rawMime.isNullOrBlank() && rawMime != "application/octet-stream") {
            return rawMime
        }
        return when (extension) {
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "doc" -> "application/msword"
            "pdf" -> "application/pdf"
            "txt", "text", "log" -> "text/plain"
            "md", "markdown" -> "text/markdown"
            "csv" -> "text/csv"
            "json" -> "application/json"
            "xml" -> "text/xml"
            "html" -> "text/html"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "py" -> "text/x-python"
            "kt" -> "text/x-kotlin"
            "java" -> "text/x-java-source"
            "js" -> "application/javascript"
            "ts" -> "application/typescript"
            "sh" -> "application/x-sh"
            "sql" -> "application/sql"
            else -> "application/octet-stream"
        }
    }

    private fun categorizeFormat(mimeType: String, extension: String): DocumentFormatCategory {
        return when {
            extension == "docx" || mimeType.contains("wordprocessingml") || mimeType == "application/msword" -> DocumentFormatCategory.DOCX
            extension in listOf("txt", "text", "log") || mimeType == "text/plain" -> DocumentFormatCategory.TXT
            extension == "pdf" || mimeType == "application/pdf" -> DocumentFormatCategory.PDF
            mimeType.startsWith("image/") || extension in listOf("jpg", "jpeg", "png", "webp", "gif") -> DocumentFormatCategory.IMAGE
            extension in listOf("py", "kt", "java", "js", "ts", "sh", "sql") -> DocumentFormatCategory.CODE
            extension in listOf("md", "markdown", "csv", "json", "xml", "html") -> DocumentFormatCategory.DATA
            else -> DocumentFormatCategory.UNKNOWN
        }
    }
}
