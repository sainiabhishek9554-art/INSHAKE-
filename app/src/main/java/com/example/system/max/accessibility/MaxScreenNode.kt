package com.example.system.max.accessibility

import org.json.JSONArray
import org.json.JSONObject

/**
 * Compact, lightweight representation of an on-screen UI node for LLM perception.
 * Uses semantic attributes (id, text, role, clickable, editable, scrollable) rather than raw pixels.
 */
data class MaxScreenNode(
    val nodeId: String,
    val viewId: String? = null,
    val text: String? = null,
    val contentDescription: String? = null,
    val role: String = "View", // e.g., "Button", "EditText", "TextView", "ImageView", "CheckBox", "List", "Scrollable"
    val clickable: Boolean = false,
    val editable: Boolean = false,
    val scrollable: Boolean = false,
    val focused: Boolean = false,
    val enabled: Boolean = true,
    val bounds: String? = null, // e.g. "[0,120][1080,240]"
    val depth: Int = 0,
    val packageName: String = "",
    val className: String = ""
) {
    /**
     * Converts to compact JSON for LLM tool consumption.
     */
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", nodeId)
            if (!viewId.isNullOrBlank()) put("view_id", viewId.substringAfterLast("/"))
            if (!text.isNullOrBlank()) put("text", text)
            if (!contentDescription.isNullOrBlank()) put("desc", contentDescription)
            put("role", role)
            if (clickable) put("clickable", true)
            if (editable) put("editable", true)
            if (scrollable) put("scrollable", true)
            if (focused) put("focused", true)
            if (!enabled) put("enabled", false)
            if (!bounds.isNullOrBlank()) put("bounds", bounds)
        }
    }

    /**
     * Formats node as a single compact textual line for easy LLM token efficiency.
     */
    fun toSummaryString(): String {
        val label = when {
            !text.isNullOrBlank() && !contentDescription.isNullOrBlank() -> "\"$text\" [desc: $contentDescription]"
            !text.isNullOrBlank() -> "\"$text\""
            !contentDescription.isNullOrBlank() -> "[desc: $contentDescription]"
            !viewId.isNullOrBlank() -> "<${viewId.substringAfterLast("/")}>"
            else -> "<unlabeled $role>"
        }
        val flags = mutableListOf<String>()
        if (clickable) flags.add("clickable")
        if (editable) flags.add("editable")
        if (scrollable) flags.add("scrollable")
        if (focused) flags.add("focused")

        val flagStr = if (flags.isNotEmpty()) " (${flags.joinToString(",")})" else ""
        return "[$nodeId] $role $label$flagStr"
    }
}

/**
 * Encapsulates a complete captured screen frame.
 */
data class MaxScreenSnapshot(
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String = "",
    val activityTitle: String = "",
    val totalNodes: Int = 0,
    val nodes: List<MaxScreenNode> = emptyList(),
    val isAccessibilityActive: Boolean = true
) {
    /**
     * Converts the entire screen snapshot into a compact JSON payload for Claude.
     */
    fun toJson(compact: Boolean = true): JSONObject {
        return JSONObject().apply {
            put("timestamp", timestamp)
            put("package_name", packageName)
            put("activity", activityTitle)
            put("total_nodes", totalNodes)
            put("is_service_active", isAccessibilityActive)

            val nodesArray = JSONArray()
            val filteredNodes = if (compact) {
                // Filter out empty unlabeled non-interactive container containers to save tokens
                nodes.filter { node ->
                    node.clickable ||
                    node.editable ||
                    node.scrollable ||
                    !node.text.isNullOrBlank() ||
                    !node.contentDescription.isNullOrBlank() ||
                    node.role in listOf("Button", "EditText", "CheckBox", "Switch", "SeekBar")
                }
            } else {
                nodes
            }

            for (n in filteredNodes) {
                nodesArray.put(n.toJson())
            }
            put("visible_interactive_nodes", nodesArray)
        }
    }

    /**
     * Compact human/LLM readable textual representation.
     */
    fun toStructuredSummary(): String {
        return buildString {
            append("📱 Screen: $packageName ($activityTitle)\n")
            append("Visible Elements (${nodes.size}):\n")
            val interactive = nodes.filter { it.clickable || it.editable || !it.text.isNullOrBlank() || !it.contentDescription.isNullOrBlank() }
            if (interactive.isEmpty()) {
                append("  (No interactive or text elements detected)\n")
            } else {
                interactive.take(30).forEach { node ->
                    append("  • ${node.toSummaryString()}\n")
                }
            }
        }
    }
}
