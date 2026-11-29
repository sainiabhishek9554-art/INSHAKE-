package com.example.system.max.accessibility

import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.example.system.InshakeAccessibilityService
import com.example.system.social.ScreenAutomationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Result of executing a low-level screen action.
 */
data class MaxActionResult(
    val success: Boolean,
    val action: String,
    val nodeId: String?,
    val message: String,
    val latencyMs: Long = 0L
)

/**
 * Screen Action Driver for MAX.
 * Executes accessibility actions (click, type, scroll, back, home, clear) using
 * human-paced delays, hierarchy traversal, and emergency cancellation checkpoints.
 */
object MaxScreenActionDriver {
    private const val TAG = "MaxScreenActionDriver"

    /**
     * Dispatches an action onto a target node or the global window.
     */
    suspend fun performAction(
        nodeId: String? = null,
        action: String,
        inputText: String? = null,
        direction: String? = null,
        fallbackText: String? = null
    ): MaxActionResult = withContext(Dispatchers.Default) {
        val startTime = System.currentTimeMillis()

        if (ScreenAutomationTracker.checkCancellation()) {
            return@withContext MaxActionResult(
                success = false,
                action = action,
                nodeId = nodeId,
                message = "Action aborted: Emergency Cancel All was triggered."
            )
        }

        val service = InshakeAccessibilityService.instance
        if (service == null) {
            return@withContext MaxActionResult(
                success = false,
                action = action,
                nodeId = nodeId,
                message = "Accessibility Service is not active. Enable INSHAKE in Accessibility Settings."
            )
        }

        val normalizedAction = action.lowercase().trim()

        // 1. Handle Global Actions (Back, Home, Recents)
        when (normalizedAction) {
            "back", "global_back" -> {
                val success = InshakeAccessibilityService.performGlobalBack()
                delay(400)
                return@withContext MaxActionResult(
                    success = success,
                    action = action,
                    nodeId = null,
                    message = if (success) "Executed Global Back navigation" else "Failed to execute Global Back",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            "home", "global_home" -> {
                val success = InshakeAccessibilityService.performGlobalHome()
                delay(500)
                return@withContext MaxActionResult(
                    success = success,
                    action = action,
                    nodeId = null,
                    message = if (success) "Navigated to Home screen" else "Failed to navigate Home",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            "recents", "global_recents" -> {
                val success = InshakeAccessibilityService.performGlobalRecents()
                delay(500)
                return@withContext MaxActionResult(
                    success = success,
                    action = action,
                    nodeId = null,
                    message = if (success) "Opened Recent Apps overview" else "Failed to open Recents",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
        }

        // 2. Resolve target AccessibilityNodeInfo
        var targetNode: AccessibilityNodeInfo? = null
        if (!nodeId.isNullOrBlank()) {
            targetNode = MaxScreenReader.getNodeById(nodeId)
        }

        // Fallback: If node reference was lost, attempt finding by fallback text
        if (targetNode == null && !fallbackText.isNullOrBlank()) {
            val root = service.rootInActiveWindow
            targetNode = InshakeAccessibilityService.findNodeByText(root, fallbackText)
                ?: InshakeAccessibilityService.findNodeByContentDescription(root, fallbackText)
        }

        // 3. Global scroll if no specific node provided
        if (normalizedAction.startsWith("scroll") && targetNode == null) {
            val isDown = direction?.equals("up", ignoreCase = true) == true ||
                    normalizedAction.contains("down") ||
                    normalizedAction.contains("forward") ||
                    direction?.equals("down", ignoreCase = true) == true ||
                    direction == null
            val scrolled = InshakeAccessibilityService.scrollPaced(forward = isDown)
            return@withContext MaxActionResult(
                success = scrolled,
                action = action,
                nodeId = null,
                message = if (scrolled) "Scrolled screen successfully" else "Could not scroll current window",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        if (targetNode == null) {
            return@withContext MaxActionResult(
                success = false,
                action = action,
                nodeId = nodeId,
                message = "Target node '$nodeId' could not be found or screen changed.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 4. Perform Node-Specific Action
        return@withContext when (normalizedAction) {
            "click", "tap", "press" -> {
                val clicked = InshakeAccessibilityService.clickNodePaced(targetNode)
                MaxActionResult(
                    success = clicked,
                    action = action,
                    nodeId = nodeId,
                    message = if (clicked) "Tapped node $nodeId" else "Failed to tap node $nodeId",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            "type", "set_text", "input", "write" -> {
                val textToSet = inputText ?: ""
                val typed = InshakeAccessibilityService.setTextOnNodePaced(targetNode, textToSet)
                MaxActionResult(
                    success = typed,
                    action = action,
                    nodeId = nodeId,
                    message = if (typed) "Entered text into $nodeId: \"$textToSet\"" else "Failed to enter text into $nodeId",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            "clear", "clear_text" -> {
                val cleared = InshakeAccessibilityService.setTextOnNodePaced(targetNode, "")
                MaxActionResult(
                    success = cleared,
                    action = action,
                    nodeId = nodeId,
                    message = if (cleared) "Cleared text in node $nodeId" else "Failed to clear text in $nodeId",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            "scroll", "scroll_forward", "scroll_backward", "scroll_down", "scroll_up" -> {
                val isForward = direction?.contains("down") == true || direction?.contains("forward") == true || normalizedAction.contains("down") || normalizedAction.contains("forward")
                val actionCode = if (isForward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                val scrolled = try {
                    targetNode.performAction(actionCode)
                } catch (e: Exception) {
                    false
                }
                InshakeAccessibilityService.humanPacedDelay(300, 500)
                MaxActionResult(
                    success = scrolled,
                    action = action,
                    nodeId = nodeId,
                    message = if (scrolled) "Scrolled node $nodeId" else "Failed to scroll node $nodeId",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            "focus" -> {
                val focused = targetNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                MaxActionResult(
                    success = focused,
                    action = action,
                    nodeId = nodeId,
                    message = if (focused) "Focused node $nodeId" else "Could not focus $nodeId",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
            else -> {
                MaxActionResult(
                    success = false,
                    action = action,
                    nodeId = nodeId,
                    message = "Unsupported action '$action'",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
        }
    }
}
