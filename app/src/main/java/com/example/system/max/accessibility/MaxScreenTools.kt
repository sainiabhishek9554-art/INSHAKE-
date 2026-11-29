package com.example.system.max.accessibility

import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import com.example.system.social.ScreenAutomationTracker
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: read_screen
 * Captures a compact semantic JSON snapshot of visible interactive UI nodes on the active Android screen.
 */
class MaxReadScreenTool : MaxTool {
    override val name: String = "read_screen"
    override val description: String =
        "Reads the active Android screen hierarchy. Returns a compact list of visible nodes with their deterministic id, text, description, role, and interactivity flags (clickable, editable, scrollable)."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("compact", JSONObject().apply {
                    put("type", "boolean")
                    put("description", "Whether to filter out empty unlabeled container nodes to optimize token usage. Defaults to true.")
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val compact = parameters["compact"] as? Boolean ?: true
        val snapshot = MaxScreenReader.captureScreen(compact = compact)

        if (!snapshot.isAccessibilityActive) {
            return MaxToolResult(
                success = false,
                output = "⚠️ **Accessibility Inactive**: Assistive Copilot is not running. Enable INSHAKE in Android Settings > Accessibility.",
                speechResponse = "Please enable accessibility permission in settings.",
                actionTag = "ACCESSIBILITY_DISABLED"
            )
        }

        val jsonOutput = snapshot.toJson(compact = compact).toString(2)
        val textSummary = snapshot.toStructuredSummary()

        return MaxToolResult(
            success = true,
            output = "📱 **Screen Readout** (${snapshot.packageName}):\n```json\n$jsonOutput\n```\n\n$textSummary",
            speechResponse = "I can see ${snapshot.nodes.size} elements on ${snapshot.packageName}.",
            actionTag = "READ_SCREEN",
            data = mapOf(
                "totalNodes" to snapshot.totalNodes,
                "packageName" to snapshot.packageName,
                "json" to jsonOutput
            )
        )
    }
}

/**
 * Tool: perform_action
 * Dispatches an atomic gesture or key event (click, type, scroll, back, home, clear) on a specific node or global window.
 */
class MaxPerformScreenActionTool : MaxTool {
    override val name: String = "perform_action"
    override val description: String =
        "Performs a hands-free UI action on the active screen: click, type (enter text), clear, scroll (down/up), or navigate back/home."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("node_id", JSONObject().apply {
                    put("type", "string")
                    put("description", "Deterministic ID of the target node obtained from read_screen (e.g. 'node_3'). Optional for global actions like scroll or back.")
                })
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("click", "type", "clear", "scroll", "back", "home", "recents")))
                    put("description", "The action to perform on the target node or window.")
                })
                put("input_text", JSONObject().apply {
                    put("type", "string")
                    put("description", "Text to input when action is 'type'.")
                })
                put("direction", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("down", "up", "forward", "backward")))
                    put("description", "Direction to scroll when action is 'scroll'. Default is down.")
                })
                put("fallback_text", JSONObject().apply {
                    put("type", "string")
                    put("description", "Fallback label/text to locate node if node_id reference has expired.")
                })
            })
            put("required", JSONArray(listOf("action")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val action = (parameters["action"] as? String ?: "click").lowercase().trim()
        val nodeId = parameters["node_id"] as? String
        val inputText = parameters["input_text"] as? String
        val direction = parameters["direction"] as? String
        val fallbackText = parameters["fallback_text"] as? String

        val result = MaxScreenActionDriver.performAction(
            nodeId = nodeId,
            action = action,
            inputText = inputText,
            direction = direction,
            fallbackText = fallbackText
        )

        return MaxToolResult(
            success = result.success,
            output = if (result.success) "✅ ${result.message}" else "❌ ${result.message}",
            speechResponse = if (result.success) "Done." else "Could not perform $action.",
            actionTag = "PERFORM_ACTION",
            latencyMs = result.latencyMs,
            data = mapOf("action" to action, "nodeId" to (nodeId ?: ""), "success" to result.success)
        )
    }
}

/**
 * Tool: wait_for
 * Polls the active window until expected text or UI element appears on screen.
 */
class MaxWaitForScreenTool : MaxTool {
    override val name: String = "wait_for"
    override val description: String =
        "Waits for a specific text label, button, or content description to appear on the screen before proceeding."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("text", JSONObject().apply {
                    put("type", "string")
                    put("description", "The text or description substring to wait for.")
                })
                put("timeout_ms", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Maximum time in milliseconds to wait. Default is 5000 (5 seconds).")
                })
            })
            put("required", JSONArray(listOf("text")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val text = parameters["text"] as? String ?: ""
        val timeoutMs = (parameters["timeout_ms"] as? Number)?.toLong() ?: 5000L

        val result = MaxScreenWaiter.waitFor(text, timeoutMs)

        return MaxToolResult(
            success = result.found,
            output = if (result.found) "✅ ${result.message} (${result.elapsedMs}ms)" else "⏱️ ${result.message}",
            speechResponse = if (result.found) "Screen updated." else "Waiting for $text timed out.",
            actionTag = "WAIT_FOR",
            latencyMs = result.elapsedMs,
            data = mapOf("found" to result.found, "nodeId" to (result.nodeId ?: ""))
        )
    }
}

/**
 * Tool: screen_automation_loop
 * Composite autonomous workflow tool for Instagram, WhatsApp, Telegram, or any other app.
 */
class MaxScreenLoopAutomationTool : MaxTool {
    override val name: String = "screen_automation_loop"
    override val description: String =
        "Autonomous multi-step UI automation loop for apps like Instagram, WhatsApp, Telegram, or generic apps (comment, like, send message, read feed)."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("app", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target app ('instagram', 'whatsapp', 'telegram', or app name).")
                })
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "Action to execute ('comment', 'like', 'send_message', 'read', 'reply').")
                })
                put("target", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target contact, channel, username, or post context.")
                })
                put("content", JSONObject().apply {
                    put("type", "string")
                    put("description", "Text to post, comment, or send.")
                })
                put("max_steps", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Maximum observe-act steps before aborting. Default is 15.")
                })
            })
            put("required", JSONArray(listOf("app", "action")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val app = parameters["app"] as? String ?: "instagram"
        val action = parameters["action"] as? String ?: "read"
        val target = parameters["target"] as? String
        val content = parameters["content"] as? String
        val maxSteps = (parameters["max_steps"] as? Number)?.toInt() ?: 15

        val result = MaxScreenLoopExecutor.executeTask(
            context = context.context,
            app = app,
            action = action,
            target = target,
            content = content,
            maxSteps = maxSteps
        )

        return MaxToolResult(
            success = result.success,
            output = result.summary,
            speechResponse = result.speechReply,
            actionTag = "SCREEN_LOOP_${app.uppercase()}",
            latencyMs = result.latencyMs,
            data = result.extractedData
        )
    }
}

/**
 * Tool: cancel_automation
 * Immediately halts all ongoing automations and returns system to safe standby.
 */
class MaxCancelAutomationTool : MaxTool {
    override val name: String = "cancel_automation"
    override val description: String =
        "Emergency Stop / Kill Switch. Immediately cancels all running screen automations, stops background delays, and resets active tasks."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("reason", JSONObject().apply {
                    put("type", "string")
                    put("description", "Reason for cancellation.")
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val reason = parameters["reason"] as? String ?: "User commanded cancel"
        ScreenAutomationTracker.cancelAllAutomations(reason)

        return MaxToolResult(
            success = true,
            output = "🛑 **Automation Cancelled**: $reason. All active loops terminated.",
            speechResponse = "All screen automations stopped.",
            actionTag = "CANCEL_AUTOMATION"
        )
    }
}
