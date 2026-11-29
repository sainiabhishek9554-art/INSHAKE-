package com.example.system.max.optimization

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Anthropic & Gemini Prompt Caching Optimizer for MAX.
 * Injects `cache_control: {"type": "ephemeral"}` metadata on static system prompt blocks,
 * tool schemas, and the MAX persona document so repeated requests benefit from prompt caching,
 * reducing latency by >60% and lowering API costs.
 */
object MaxPromptCachingManager {

    private const val TAG = "MaxPromptCaching"

    /**
     * Builds cached system prompt blocks for Anthropic Messages API.
     */
    fun createCachedSystemPromptBlocks(
        personaDocument: String,
        coreSystemRules: String,
        dynamicContextBlock: String = ""
    ): JSONArray {
        val blocks = JSONArray()

        // Block 1: Static Persona & Tone Document (CACHED)
        blocks.put(JSONObject().apply {
            put("type", "text")
            put("text", personaDocument.trim())
            put("cache_control", JSONObject().apply { put("type", "ephemeral") })
        })

        // Block 2: Static Tool & System Rules (CACHED)
        blocks.put(JSONObject().apply {
            put("type", "text")
            put("text", coreSystemRules.trim())
            put("cache_control", JSONObject().apply { put("type", "ephemeral") })
        })

        // Block 3: Dynamic Per-Turn Context (Memory + Situational Context, UNCACHED)
        if (dynamicContextBlock.isNotBlank()) {
            blocks.put(JSONObject().apply {
                put("type", "text")
                put("text", dynamicContextBlock.trim())
            })
        }

        return blocks
    }

    /**
     * Injects prompt caching flag onto the final tool in tool list to cache all preceding schemas.
     */
    fun injectToolCacheControl(toolsArray: JSONArray): JSONArray {
        if (toolsArray.length() == 0) return toolsArray
        try {
            val lastTool = toolsArray.getJSONObject(toolsArray.length() - 1)
            lastTool.put("cache_control", JSONObject().apply { put("type", "ephemeral") })
        } catch (e: Exception) {
            Log.w(TAG, "Failed to inject tool cache control: ${e.message}")
        }
        return toolsArray
    }
}
