package com.example.system.max.optimization

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Response Cache & Dynamic Local Fast-Path Expansion Engine.
 * Caches deterministic LLM responses and tracks usage frequency logs.
 * Repeated LLM queries (3+ occurrences) are automatically promoted into
 * local fast-path rules to eliminate API calls entirely.
 */
data class CachedResponse(
    val prompt: String,
    val responseText: String,
    val actionTag: String,
    val frequencyCount: Int = 1,
    val isPromotedToLocalFastPath: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

class MaxResponseCache(private val context: Context) {

    companion object {
        private const val TAG = "MaxResponseCache"
        private const val CACHE_FILE = "max_response_cache.dat"
        private const val PROMOTION_THRESHOLD = 3 // 3 repeat queries -> auto-promote to local
        @Volatile private var instance: MaxResponseCache? = null

        fun getInstance(context: Context): MaxResponseCache {
            return instance ?: synchronized(this) {
                instance ?: MaxResponseCache(context.applicationContext).also { instance = it }
            }
        }
    }

    private val cacheMap = ConcurrentHashMap<String, CachedResponse>()

    init {
        loadCache()
    }

    /**
     * Looks up cached response for exact or normalized prompt.
     */
    fun getCachedResponse(prompt: String): CachedResponse? {
        val key = normalizeKey(prompt)
        val entry = cacheMap[key]
        if (entry != null) {
            Log.d(TAG, "Cache HIT for '$prompt' (Count: ${entry.frequencyCount})")
            val updated = entry.copy(frequencyCount = entry.frequencyCount + 1)
            cacheMap[key] = updated
            persistCache()
            return updated
        }
        return null
    }

    /**
     * Stores LLM response in cache and checks for fast-path auto-promotion.
     */
    fun putResponse(prompt: String, responseText: String, actionTag: String) {
        val key = normalizeKey(prompt)
        val existing = cacheMap[key]
        val newCount = (existing?.frequencyCount ?: 0) + 1
        val isPromoted = newCount >= PROMOTION_THRESHOLD

        val entry = CachedResponse(
            prompt = prompt,
            responseText = responseText,
            actionTag = actionTag,
            frequencyCount = newCount,
            isPromotedToLocalFastPath = isPromoted
        )
        cacheMap[key] = entry
        if (isPromoted && (existing?.isPromotedToLocalFastPath != true)) {
            Log.i(TAG, "🚀 Query '$prompt' repeated $newCount times! Auto-promoted to Local Fast-Path rule.")
        }
        persistCache()
    }

    /**
     * Gets top candidates promoted to local fast path.
     */
    fun getPromotedFastPathRules(): List<CachedResponse> {
        return cacheMap.values.filter { it.isPromotedToLocalFastPath }
    }

    /**
     * Gets top 20 LLM commands still going to API.
     */
    fun getTopLlmCommands(): List<CachedResponse> {
        return cacheMap.values
            .sortedByDescending { it.frequencyCount }
            .take(20)
    }

    private fun normalizeKey(prompt: String): String {
        return prompt.lowercase().trim().replace(Regex("[^a-z0-9\\s]"), "")
    }

    private fun persistCache() {
        try {
            val array = JSONArray()
            cacheMap.values.forEach { entry ->
                val obj = JSONObject().apply {
                    put("prompt", entry.prompt)
                    put("response", entry.responseText)
                    put("action", entry.actionTag)
                    put("count", entry.frequencyCount)
                    put("promoted", entry.isPromotedToLocalFastPath)
                    put("ts", entry.timestamp)
                }
                array.put(obj)
            }
            val file = File(context.filesDir, CACHE_FILE)
            file.writeText(array.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist response cache: ${e.message}")
        }
    }

    private fun loadCache() {
        try {
            val file = File(context.filesDir, CACHE_FILE)
            if (!file.exists()) return

            val array = JSONArray(file.readText())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val prompt = obj.getString("prompt")
                val response = obj.getString("response")
                val action = obj.optString("action", "LLM_REPLY")
                val count = obj.optInt("count", 1)
                val promoted = obj.optBoolean("promoted", false)
                val ts = obj.optLong("ts", System.currentTimeMillis())

                val entry = CachedResponse(prompt, response, action, count, promoted, ts)
                cacheMap[normalizeKey(prompt)] = entry
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load response cache: ${e.message}")
        }
    }
}
