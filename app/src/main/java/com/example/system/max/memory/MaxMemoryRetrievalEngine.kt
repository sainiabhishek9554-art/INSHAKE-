package com.example.system.max.memory

import android.content.Context
import android.util.Log
import com.example.data.model.MemoryItem
import kotlinx.coroutines.flow.first
import kotlin.math.sqrt

/**
 * Lightweight Semantic & Keyword Embedding Retrieval Engine for MAX Long-Term Memory.
 * Computes vector similarity over decrypted memory entries and injects the top-k most relevant
 * entries into the Claude system prompt as a structured `<MAX_MEMORY>` block.
 */
class MaxMemoryRetrievalEngine(private val context: Context) {

    companion object {
        private const val TAG = "MaxMemoryRetrieval"
        private const val DEFAULT_TOP_K = 4
        private const val SIMILARITY_THRESHOLD = 0.15f
    }

    private val encryptedMemoryManager = MaxEncryptedMemoryManager.getInstance(context)

    /**
     * Retrieves the top-k most relevant memory items for a given command/context and
     * formats a structured prompt injection block.
     */
    suspend fun getRelevantMemoryPromptBlock(
        query: String,
        recentContext: String = "",
        topK: Int = DEFAULT_TOP_K
    ): String {
        val memories = encryptedMemoryManager.getAllMemoriesDecrypted().first()
        if (memories.isEmpty()) return ""

        val combinedQuery = "$query $recentContext".lowercase().trim()
        val queryTokens = tokenize(combinedQuery)
        if (queryTokens.isEmpty()) return formatMemoryBlock(memories.take(topK))

        val scoredList = memories.map { memory ->
            val memoryText = "${memory.title} ${memory.detail} ${memory.category}".lowercase()
            val memoryTokens = tokenize(memoryText)
            val score = calculateCosineSimilarity(queryTokens, memoryTokens)
            Pair(memory, score)
        }
            .sortedByDescending { it.second }

        val topMemories = scoredList
            .filter { it.second >= SIMILARITY_THRESHOLD }
            .take(topK)
            .map { it.first }

        return if (topMemories.isNotEmpty()) {
            formatMemoryBlock(topMemories)
        } else {
            // Fallback: return high-confidence user preferences & aliases
            val fallback = memories.filter {
                it.category in listOf("USER_IDENTITY", "USER_PREFERENCE", "CONTACT_ALIAS", "SYSTEM_RULE")
            }.take(3)
            formatMemoryBlock(fallback)
        }
    }

    /**
     * Tokenizes input text into a bag of meaningful terms (removing common stop words).
     */
    private fun tokenize(text: String): Map<String, Int> {
        val stopWords = setOf(
            "the", "is", "at", "which", "on", "a", "an", "and", "or", "in", "to", "for", "with",
            "hai", "h", "ka", "ki", "ke", "ko", "me", "se", "aur", "ye", "wo", "karo", "do"
        )
        val tokens = text.lowercase()
            .replace(Regex("""[^a-zA-Z0-9\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.length > 1 && !stopWords.contains(it) }

        val freqMap = mutableMapOf<String, Int>()
        for (token in tokens) {
            freqMap[token] = freqMap.getOrDefault(token, 0) + 1
        }
        return freqMap
    }

    /**
     * Calculates cosine similarity between two term-frequency vector maps.
     */
    private fun calculateCosineSimilarity(vec1: Map<String, Int>, vec2: Map<String, Int>): Float {
        var dotProduct = 0.0
        var norm1 = 0.0
        var norm2 = 0.0

        for ((term, count1) in vec1) {
            norm1 += count1 * count1
            val count2 = vec2[term] ?: 0
            dotProduct += count1 * count2
        }

        for ((_, count2) in vec2) {
            norm2 += count2 * count2
        }

        if (norm1 == 0.0 || norm2 == 0.0) return 0.0f
        val similarity = dotProduct / (sqrt(norm1) * sqrt(norm2))
        return similarity.toFloat()
    }

    /**
     * Formats top memories into a compact, clearly tagged XML block for Claude system prompt injection.
     */
    private fun formatMemoryBlock(items: List<MemoryItem>): String {
        if (items.isEmpty()) return ""
        val sb = StringBuilder()
        sb.append("\n<MAX_MEMORY>\n")
        sb.append("The following verified durable facts, personal preferences, and past decisions are stored in local encrypted memory:\n")
        items.forEach { item ->
            sb.append("- [${item.category}] ${item.title}: ${item.detail}\n")
        }
        sb.append("Use these facts seamlessly to personalize responses and resolve aliases without asking redundant questions.\n")
        sb.append("</MAX_MEMORY>\n")
        return sb.toString()
    }
}
