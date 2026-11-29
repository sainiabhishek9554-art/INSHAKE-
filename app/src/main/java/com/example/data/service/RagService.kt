package com.example.data.service

import android.content.Context
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.model.GeminiFileData
import com.example.data.model.GeminiPart
import com.example.data.model.MemoryItem
import com.example.data.model.RagContextMetrics
import com.example.data.model.WorkspaceFileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

data class RagChunk(
    val chunkId: String,
    val documentId: String,
    val documentName: String,
    val mimeType: String,
    val geminiFileUri: String?,
    val chunkIndex: Int,
    val text: String,
    val keywords: Set<String>
)

data class RagDocument(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val fullText: String,
    val geminiFileUri: String? = null,
    val geminiFileName: String? = null,
    val chunks: List<RagChunk>,
    val summary: String,
    val wordCount: Int,
    val indexedAt: Long = System.currentTimeMillis()
)

data class RagRetrievalResult(
    val query: String,
    val scoredChunks: List<Pair<RagChunk, Float>>,
    val referencedDocuments: List<RagDocument>,
    val groundingContext: String,
    val activeGeminiParts: List<GeminiPart>
)

/**
 * High-performance RAG (Retrieval-Augmented Generation) Engine.
 * Ingests documents (PDFs, DOCX, TXT, Images) using the Gemini File API for native grounding
 * and local semantic chunk indexing for fast, citation-backed retrieval.
 */
object RagService {
    private const val TAG = "RagService"

    private val _indexedDocuments = MutableStateFlow<List<RagDocument>>(emptyList())
    val indexedDocuments: StateFlow<List<RagDocument>> = _indexedDocuments.asStateFlow()

    private val allChunks = mutableListOf<RagChunk>()

    private val STOP_WORDS = setOf(
        "the", "is", "at", "which", "on", "and", "a", "an", "in", "to", "for", "of", "with",
        "as", "by", "that", "this", "it", "from", "be", "are", "or", "was", "not", "have"
    )

    /**
     * Ingests a validated document into the RAG engine:
     * 1. Ingests via Gemini File API for PDFs, images, and documents.
     * 2. Chunks extracted text into semantic passages.
     * 3. Indexes chunks for retrieval.
     * 4. Persists to Room Database for offline resilience.
     */
    suspend fun ingestDocument(
        context: Context,
        successResult: DocumentValidationResult.Success
    ): RagDocument = withContext(Dispatchers.IO) {
        val docId = UUID.randomUUID().toString()
        val media = successResult.mediaFile
        val fileName = media.fileName
        val mimeType = media.mimeType
        val rawBytes = successResult.fileBytes
        val extractedText = successResult.extractedText

        Log.d(TAG, "Ingesting document into RAG: $fileName ($mimeType, ${rawBytes.size} bytes)")

        // 1. Upload to Gemini File API (especially critical for PDFs and images)
        var geminiFileUri: String? = null
        var geminiFileName: String? = null

        val uploadedFile = GeminiFileService.uploadFile(
            fileBytes = rawBytes,
            fileName = fileName,
            mimeType = mimeType
        )

        if (uploadedFile != null) {
            geminiFileUri = uploadedFile.uri
            geminiFileName = uploadedFile.name
            Log.i(TAG, "Gemini File API ingestion successful: uri=$geminiFileUri")
        } else {
            Log.d(TAG, "Gemini File API returned null, falling back to local RAG chunking.")
        }

        // 2. Chunking: split text into semantic passages of ~400-600 characters with 100 character overlap
        val chunks = createChunks(
            documentId = docId,
            documentName = fileName,
            mimeType = mimeType,
            geminiFileUri = geminiFileUri,
            text = extractedText
        )

        val ragDoc = RagDocument(
            id = docId,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = media.sizeBytes,
            fullText = extractedText,
            geminiFileUri = geminiFileUri,
            geminiFileName = geminiFileName,
            chunks = chunks,
            summary = successResult.summary,
            wordCount = successResult.wordCount
        )

        // 3. Update memory index
        synchronized(allChunks) {
            allChunks.removeAll { it.documentName == fileName }
            allChunks.addAll(chunks)
        }

        val updatedList = _indexedDocuments.value.filter { it.fileName != fileName } + ragDoc
        _indexedDocuments.value = updatedList

        // 4. Persist to Room Database
        try {
            val db = AppDatabase.getDatabase(context)
            // Persist as Workspace file
            val fileType = when {
                media.isDocx -> "WORD_DOCX"
                media.isPdf -> "PDF_DOC"
                media.isImage -> "IMAGE"
                else -> "TEXT_DOCUMENT"
            }
            db.workspaceFileDao().insertFile(
                WorkspaceFileEntity(
                    fileName = fileName,
                    fileType = fileType,
                    content = extractedText.take(50000), // safe ceiling
                    sizeBytes = media.sizeBytes,
                    lastModified = System.currentTimeMillis()
                )
            )

            // Persist RAG memory item
            db.memoryDao().insertMemory(
                MemoryItem(
                    category = "RAG_DOCUMENT_INDEX",
                    title = "Ingested: $fileName",
                    detail = "MIME: $mimeType | Words: ${successResult.wordCount} | Chunks: ${chunks.size} | GeminiUri: ${geminiFileUri ?: "None"}",
                    confidence = 0.99f
                )
            )
            Log.d(TAG, "Document persisted to Room database.")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist RAG document to Room: ${e.message}")
        }

        ragDoc
    }

    /**
     * Splits document text into overlapping chunks and computes keyword index.
     */
    private fun createChunks(
        documentId: String,
        documentName: String,
        mimeType: String,
        geminiFileUri: String?,
        text: String
    ): List<RagChunk> {
        if (text.isBlank()) {
            return listOf(
                RagChunk(
                    chunkId = UUID.randomUUID().toString(),
                    documentId = documentId,
                    documentName = documentName,
                    mimeType = mimeType,
                    geminiFileUri = geminiFileUri,
                    chunkIndex = 0,
                    text = "[Document $documentName has no text or is purely visual]",
                    keywords = extractKeywords(documentName)
                )
            )
        }

        val paragraphs = text.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
        val chunkList = mutableListOf<RagChunk>()
        var chunkIndex = 0

        var currentChunkBuilder = StringBuilder()

        for (paragraph in paragraphs) {
            if (currentChunkBuilder.length + paragraph.length > 600 && currentChunkBuilder.isNotBlank()) {
                val chunkContent = currentChunkBuilder.toString().trim()
                chunkList.add(
                    RagChunk(
                        chunkId = "$documentId-$chunkIndex",
                        documentId = documentId,
                        documentName = documentName,
                        mimeType = mimeType,
                        geminiFileUri = geminiFileUri,
                        chunkIndex = chunkIndex++,
                        text = chunkContent,
                        keywords = extractKeywords(chunkContent)
                    )
                )
                // Overlap: keep last 120 characters
                val overlap = if (chunkContent.length > 120) chunkContent.takeLast(120) else ""
                currentChunkBuilder = StringBuilder(overlap).append("\n")
            }
            currentChunkBuilder.append(paragraph).append("\n\n")
        }

        if (currentChunkBuilder.isNotBlank()) {
            val chunkContent = currentChunkBuilder.toString().trim()
            chunkList.add(
                RagChunk(
                    chunkId = "$documentId-$chunkIndex",
                    documentId = documentId,
                    documentName = documentName,
                    mimeType = mimeType,
                    geminiFileUri = geminiFileUri,
                    chunkIndex = chunkIndex,
                    text = chunkContent,
                    keywords = extractKeywords(chunkContent)
                )
            )
        }

        return chunkList
    }

    /**
     * Searches indexed chunks using token similarity, keyword overlap, and exact matches.
     */
    fun searchChunks(query: String, maxResults: Int = 4): List<Pair<RagChunk, Float>> {
        val queryKeywords = extractKeywords(query)
        val normalizedQuery = query.lowercase().trim()

        if (queryKeywords.isEmpty() && normalizedQuery.length < 3) {
            return emptyList()
        }

        val scored = synchronized(allChunks) {
            allChunks.map { chunk ->
                var score = 0f
                val chunkTextLower = chunk.text.lowercase()

                // 1. Exact phrase matching
                if (chunkTextLower.contains(normalizedQuery)) {
                    score += 10.0f
                }

                // 2. Document name match
                if (normalizedQuery.contains(chunk.documentName.lowercase().substringBeforeLast('.'))) {
                    score += 8.0f
                }

                // 3. Keyword matching
                var matches = 0
                for (kw in queryKeywords) {
                    if (chunk.keywords.contains(kw)) {
                        matches++
                        score += 2.5f
                    } else if (chunkTextLower.contains(kw)) {
                        score += 1.0f
                    }
                }

                chunk to score
            }
        }

        return scored
            .filter { it.second >= 1.5f }
            .sortedByDescending { it.second }
            .take(maxResults)
    }

    /**
     * Builds grounded Retrieval-Augmented Generation context for a user query.
     * Generates both the text citations and GeminiPart file references.
     */
    fun retrieveAndBuildRagContext(query: String): RagRetrievalResult? {
        val topScored = searchChunks(query, maxResults = 4)
        if (topScored.isEmpty()) return null

        val matchedDocs = topScored.mapNotNull { (chunk, _) ->
            _indexedDocuments.value.find { it.id == chunk.documentId }
        }.distinctBy { it.id }

        val sb = StringBuilder()
        sb.append("=== GROUNDING RETRIEVAL-AUGMENTED CONTEXT (RAG) ===\n")
        sb.append("The user has uploaded and indexed documents. Ground your answer strictly on the verified citations below. When answering, cite the document name and section:\n\n")

        topScored.forEachIndexed { idx, (chunk, score) ->
            sb.append("[SOURCE #${idx + 1}: ${chunk.documentName} | Section #${chunk.chunkIndex + 1}")
            if (!chunk.geminiFileUri.isNullOrBlank()) {
                sb.append(" | Gemini File API: ${chunk.geminiFileUri}")
            }
            sb.append("]\n")
            sb.append(chunk.text)
            sb.append("\n\n")
        }
        sb.append("=== END OF GROUNDING CONTEXT ===\n")

        // Construct GeminiPart with fileData for any matched documents that have a Gemini File API URI
        val geminiParts = matchedDocs.mapNotNull { doc ->
            val uri = doc.geminiFileUri
            if (!uri.isNullOrBlank()) {
                GeminiPart(
                    fileData = GeminiFileData(
                        mimeType = doc.mimeType,
                        fileUri = uri
                    )
                )
            } else null
        }

        return RagRetrievalResult(
            query = query,
            scoredChunks = topScored,
            referencedDocuments = matchedDocs,
            groundingContext = sb.toString(),
            activeGeminiParts = geminiParts
        )
    }

    private fun extractKeywords(text: String): Set<String> {
        return text.lowercase()
            .replace(Regex("[^a-z0-9\\s_]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && !STOP_WORDS.contains(it) }
            .toSet()
    }

    fun getIndexedDocumentCount(): Int = _indexedDocuments.value.size

    fun getCurrentDocumentsHash(): String {
        val docs = _indexedDocuments.value
        if (docs.isEmpty()) return "empty_docs"
        return docs.joinToString(";") { "${it.id}_${it.fileName}_${it.sizeBytes}" }.hashCode().toString()
    }

    /**
     * Computes the confidence score and context relevance metrics for a RAG retrieval result.
     * Evaluates keyword hit ratio, exact phrase alignment, and source chunk distribution.
     */
    fun calculateContextMetrics(
        retrieval: RagRetrievalResult,
        retrievalLatencyMs: Long = 20L,
        isCacheHit: Boolean = false
    ): RagContextMetrics {
        val topScored = retrieval.scoredChunks
        if (topScored.isEmpty()) {
            return RagContextMetrics(
                confidenceScore = 0.0f,
                contextRelevance = 0.0f,
                sourceDocumentCount = 0,
                matchedChunksCount = 0,
                topScoredChunkIndex = 0,
                retrievalLatencyMs = retrievalLatencyMs,
                groundingLevel = "LOW",
                querySnippet = retrieval.query.take(60),
                isCacheHit = isCacheHit
            )
        }

        val topScore = topScored.maxOfOrNull { it.second } ?: 1.0f
        val avgScore = topScored.map { it.second }.average().toFloat()

        // 1. Normalized Confidence Score (0.0f - 1.0f)
        // A score >= 12 indicates exact phrase or document title match
        val rawConfidence = when {
            topScore >= 12.0f -> 0.92f + ((topScore - 12.0f) / 20.0f).coerceAtMost(0.07f)
            topScore >= 6.0f -> 0.78f + ((topScore - 6.0f) / 6.0f) * 0.13f
            topScore >= 2.5f -> 0.60f + ((topScore - 2.5f) / 3.5f) * 0.17f
            else -> 0.40f + (topScore / 2.5f) * 0.19f
        }.coerceIn(0.20f, 0.99f)

        // 2. Context Relevance (Keyword overlap & semantic density)
        val queryKeywords = extractKeywords(retrieval.query)
        val matchedKeywords = mutableSetOf<String>()
        for (kw in queryKeywords) {
            if (topScored.any { (chunk, _) ->
                    chunk.keywords.contains(kw) || chunk.text.contains(kw, ignoreCase = true)
                }) {
                matchedKeywords.add(kw)
            }
        }

        val keywordOverlapRatio = if (queryKeywords.isNotEmpty()) {
            matchedKeywords.size.toFloat() / queryKeywords.size
        } else 0.75f

        val scoreDensityRatio = (avgScore / 10.0f).coerceIn(0.1f, 1.0f)
        val rawRelevance = (0.60f * keywordOverlapRatio + 0.40f * scoreDensityRatio).coerceIn(0.25f, 0.98f)

        val groundingLevel = when {
            rawConfidence >= 0.82f -> "HIGH"
            rawConfidence >= 0.65f -> "OPTIMAL"
            else -> "MODERATE"
        }

        val docNames = retrieval.referencedDocuments.map { it.fileName }.distinct()
        val snippets = topScored.take(2).map { (chunk, _) ->
            val clean = chunk.text.replace(Regex("\\s+"), " ").trim()
            if (clean.length > 130) clean.take(130) + "..." else clean
        }

        return RagContextMetrics(
            confidenceScore = rawConfidence,
            contextRelevance = rawRelevance,
            sourceDocumentCount = docNames.size,
            matchedChunksCount = topScored.size,
            topScoredChunkIndex = topScored.firstOrNull()?.first?.chunkIndex ?: 0,
            sourceDocuments = docNames,
            topKeywordsMatched = matchedKeywords.take(6).toList(),
            retrievalLatencyMs = retrievalLatencyMs,
            groundingLevel = groundingLevel,
            querySnippet = retrieval.query.take(60),
            previewSnippets = snippets,
            isCacheHit = isCacheHit
        )
    }
}
