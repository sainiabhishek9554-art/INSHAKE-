package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * Metric analysis of RAG document retrieval for grounded AI answers.
 * Shows confidence score, semantic relevance, source documents, and matched keywords.
 */
@JsonClass(generateAdapter = true)
data class RagContextMetrics(
    val confidenceScore: Float, // 0.0f - 1.0f (e.g. 0.94 = 94%)
    val contextRelevance: Float, // 0.0f - 1.0f (e.g. 0.88 = 88%)
    val sourceDocumentCount: Int,
    val matchedChunksCount: Int,
    val topScoredChunkIndex: Int,
    val sourceDocuments: List<String> = emptyList(),
    val topKeywordsMatched: List<String> = emptyList(),
    val retrievalLatencyMs: Long = 0L,
    val groundingLevel: String = "HIGH", // "HIGH", "OPTIMAL", "MODERATE"
    val querySnippet: String = "",
    val previewSnippets: List<String> = emptyList(),
    val isCacheHit: Boolean = false
)
