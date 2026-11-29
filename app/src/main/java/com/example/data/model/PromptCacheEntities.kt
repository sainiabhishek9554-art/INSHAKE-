package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

/**
 * Cached prompt and AI response in Room Database to eliminate redundant API calls
 * and achieve near-instantaneous response latency for frequent prompts.
 */
@Entity(
    tableName = "prompt_cache",
    indices = [
        Index(value = ["normalizedPrompt"]),
        Index(value = ["hitCount"]),
        Index(value = ["lastAccessedAt"])
    ]
)
@JsonClass(generateAdapter = true)
data class PromptCacheEntity(
    @PrimaryKey val cacheKey: String, // Unique hash of normalized prompt + language + config
    val promptText: String,
    val normalizedPrompt: String,
    val responseText: String,
    val systemConfigVersion: String = "v1.0",
    val ragContextHash: String? = null,
    val hitCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val avgLatencySavedMs: Long = 1200L,
    val tokensSavedEstimate: Int = 260,
    val ragMetricsJson: String? = null
)

/**
 * Cached system prompt configurations, tool manifests, and control scaffolds.
 */
@Entity(tableName = "system_config_cache")
@JsonClass(generateAdapter = true)
data class SystemConfigCacheEntity(
    @PrimaryKey val configKey: String, // e.g. "PRIMARY_SYSTEM_INSTRUCTIONS", "TOOL_MANIFEST", "RAG_PROMPT_TEMPLATE"
    val configValue: String,
    val version: String,
    val hash: String,
    val lastUpdatedAt: Long = System.currentTimeMillis(),
    val description: String = ""
)
