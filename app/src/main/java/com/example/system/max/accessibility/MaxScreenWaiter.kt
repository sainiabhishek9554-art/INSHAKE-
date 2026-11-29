package com.example.system.max.accessibility

import android.util.Log
import com.example.system.InshakeAccessibilityService
import com.example.system.social.ScreenAutomationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Result of a screen synchronization / wait_for query.
 */
data class MaxWaitResult(
    val found: Boolean,
    val matchedText: String,
    val nodeId: String? = null,
    val elapsedMs: Long = 0L,
    val message: String
)

/**
 * Screen synchronization component for MAX.
 * Implements poll-based verification for UI state transitions with cancellation checks.
 */
object MaxScreenWaiter {
    private const val TAG = "MaxScreenWaiter"

    /**
     * Polls the active screen until the target text or description appears, or timeout occurs.
     */
    suspend fun waitFor(
        text: String,
        timeoutMs: Long = 5000L,
        pollIntervalMs: Long = 300L
    ): MaxWaitResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val normalizedTarget = text.trim()

        if (normalizedTarget.isBlank()) {
            return@withContext MaxWaitResult(
                found = true,
                matchedText = "",
                message = "Empty search string provided."
            )
        }

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            // Check for immediate user cancel
            if (ScreenAutomationTracker.checkCancellation()) {
                return@withContext MaxWaitResult(
                    found = false,
                    matchedText = text,
                    elapsedMs = System.currentTimeMillis() - startTime,
                    message = "Wait cancelled by user."
                )
            }

            val service = InshakeAccessibilityService.instance
            if (service == null) {
                return@withContext MaxWaitResult(
                    found = false,
                    matchedText = text,
                    elapsedMs = System.currentTimeMillis() - startTime,
                    message = "Accessibility service is inactive."
                )
            }

            // Capture current screen snapshot
            val snapshot = MaxScreenReader.captureScreen(compact = true)
            val matchingNode = snapshot.nodes.firstOrNull { node ->
                (node.text != null && node.text.contains(normalizedTarget, ignoreCase = true)) ||
                (node.contentDescription != null && node.contentDescription.contains(normalizedTarget, ignoreCase = true))
            }

            if (matchingNode != null) {
                val elapsed = System.currentTimeMillis() - startTime
                Log.d(TAG, "Found element matching '$text' in ${elapsed}ms on node ${matchingNode.nodeId}")
                return@withContext MaxWaitResult(
                    found = true,
                    matchedText = matchingNode.text ?: matchingNode.contentDescription ?: text,
                    nodeId = matchingNode.nodeId,
                    elapsedMs = elapsed,
                    message = "Element matching \"$text\" appeared on screen."
                )
            }

            delay(pollIntervalMs)
        }

        val totalElapsed = System.currentTimeMillis() - startTime
        Log.w(TAG, "Timed out after ${totalElapsed}ms waiting for '$text'")
        return@withContext MaxWaitResult(
            found = false,
            matchedText = text,
            elapsedMs = totalElapsed,
            message = "Timed out after ${totalElapsed}ms waiting for \"$text\"."
        )
    }
}
