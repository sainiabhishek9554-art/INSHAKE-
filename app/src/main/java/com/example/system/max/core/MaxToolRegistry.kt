package com.example.system.max.core

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe tool registry for the MAX AI module.
 * Stores and dispatches all system, telecom, app control, and accessibility tools.
 */
object MaxToolRegistry {
    private const val TAG = "MaxToolRegistry"
    private val tools = ConcurrentHashMap<String, MaxTool>()

    /**
     * Registers a new MAX tool.
     */
    fun registerTool(tool: MaxTool) {
        tools[tool.name.lowercase().trim()] = tool
        Log.d(TAG, "Registered MAX tool: ${tool.name} (Risk: ${tool.riskLevel.levelName})")
    }

    /**
     * Unregisters a MAX tool by name.
     */
    fun unregisterTool(name: String) {
        tools.remove(name.lowercase().trim())
    }

    /**
     * Retrieves a tool by name.
     */
    fun getTool(name: String): MaxTool? {
        return tools[name.lowercase().trim()]
    }

    /**
     * Returns all registered tools.
     */
    fun getAllTools(): List<MaxTool> {
        return tools.values.toList()
    }

    /**
     * Returns tool definitions formatted for Claude tool/function calling API.
     */
    fun getClaudeToolsJsonArray(): JSONArray {
        val array = JSONArray()
        for (tool in tools.values) {
            try {
                array.put(tool.getJsonSchema())
            } catch (e: Exception) {
                Log.w(TAG, "Error generating schema for ${tool.name}: ${e.message}")
            }
        }
        return array
    }

    /**
     * Checks if a tool requires spoken confirmation before running.
     */
    fun requiresConfirmation(toolName: String): Boolean {
        val tool = getTool(toolName) ?: return false
        return tool.requiresConfirmation
    }

    /**
     * Clears all registered tools (for testing).
     */
    fun clear() {
        tools.clear()
    }
}
