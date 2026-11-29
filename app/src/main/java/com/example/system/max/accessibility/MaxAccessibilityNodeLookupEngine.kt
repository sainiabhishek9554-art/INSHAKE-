package com.example.system.max.accessibility

import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.example.system.InshakeAccessibilityService
import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap

/**
 * Hardened Accessibility Lookup & Fallback Engine for MAX.
 * Executes a 4-tier lookup fallback chain:
 * 1. View Resource ID
 * 2. Text (Exact & Case-Insensitive Substring)
 * 3. Content Description
 * 4. Screen Bounds Coordinates
 *
 * Includes exponential backoff retries, post-action screen state verification,
 * and structured failure telemetry keyed by app package name and version.
 */
data class MaxNodeLookupRequest(
    val viewId: String? = null,
    val text: String? = null,
    val contentDescription: String? = null,
    val boundsStr: String? = null, // e.g. "[100,200][300,400]"
    val targetPackageName: String? = null
)

data class MaxLookupResult(
    val node: AccessibilityNodeInfo?,
    val matchedTier: LookupTier,
    val attemptsCount: Int,
    val latencyMs: Long,
    val message: String
)

enum class LookupTier {
    VIEW_ID,
    TEXT_EXACT,
    TEXT_PARTIAL,
    CONTENT_DESCRIPTION,
    BOUNDS_RECT,
    NONE
}

data class MaxAccessibilityFailureLog(
    val id: String = java.util.UUID.randomUUID().toString(),
    val packageName: String,
    val appVersion: String,
    val lookupRequest: MaxNodeLookupRequest,
    val failureReason: String,
    val timestampMs: Long = System.currentTimeMillis()
)

object MaxAccessibilityNodeLookupEngine {

    private const val TAG = "MaxLookupEngine"
    private val failureLogs = ConcurrentHashMap<String, MaxAccessibilityFailureLog>()

    /**
     * Resolves a target node using the 4-tier fallback chain with exponential backoff retries.
     */
    suspend fun resolveNodeWithFallback(
        request: MaxNodeLookupRequest,
        maxRetries: Int = 3,
        initialDelayMs: Long = 300L
    ): MaxLookupResult {
        val startTime = System.currentTimeMillis()
        var currentDelay = initialDelayMs

        for (attempt in 1..maxRetries) {
            val service = InshakeAccessibilityService.instance
            if (service == null) {
                return MaxLookupResult(
                    node = null,
                    matchedTier = LookupTier.NONE,
                    attemptsCount = attempt,
                    latencyMs = System.currentTimeMillis() - startTime,
                    message = "Accessibility Service not connected."
                )
            }

            val root = try {
                service.rootInActiveWindow
            } catch (e: Exception) {
                Log.e(TAG, "Attempt $attempt: Failed to retrieve active root window: ${e.message}")
                null
            }

            if (root != null) {
                // Tier 1: View Resource ID
                if (!request.viewId.isNullOrBlank()) {
                    val viewIdMatches = root.findAccessibilityNodeInfosByViewId(request.viewId)
                    if (!viewIdMatches.isNullOrEmpty()) {
                        Log.d(TAG, "Resolved node via Tier 1 (View ID): ${request.viewId}")
                        return MaxLookupResult(
                            node = viewIdMatches[0],
                            matchedTier = LookupTier.VIEW_ID,
                            attemptsCount = attempt,
                            latencyMs = System.currentTimeMillis() - startTime,
                            message = "Resolved via Tier 1 View ID"
                        )
                    }
                }

                // Tier 2: Text (Exact & Case-Insensitive Substring)
                if (!request.text.isNullOrBlank()) {
                    val exactNode = InshakeAccessibilityService.findNodeByText(root, request.text)
                    if (exactNode != null) {
                        Log.d(TAG, "Resolved node via Tier 2 (Text Exact): ${request.text}")
                        return MaxLookupResult(
                            node = exactNode,
                            matchedTier = LookupTier.TEXT_EXACT,
                            attemptsCount = attempt,
                            latencyMs = System.currentTimeMillis() - startTime,
                            message = "Resolved via Tier 2 Exact Text"
                        )
                    }

                    // Partial / Substring search
                    val partialNode = findNodeByPartialText(root, request.text)
                    if (partialNode != null) {
                        Log.d(TAG, "Resolved node via Tier 2 (Text Partial): ${request.text}")
                        return MaxLookupResult(
                            node = partialNode,
                            matchedTier = LookupTier.TEXT_PARTIAL,
                            attemptsCount = attempt,
                            latencyMs = System.currentTimeMillis() - startTime,
                            message = "Resolved via Tier 2 Partial Text"
                        )
                    }
                }

                // Tier 3: Content Description
                if (!request.contentDescription.isNullOrBlank()) {
                    val descNode = InshakeAccessibilityService.findNodeByContentDescription(root, request.contentDescription)
                    if (descNode != null) {
                        Log.d(TAG, "Resolved node via Tier 3 (Content Description): ${request.contentDescription}")
                        return MaxLookupResult(
                            node = descNode,
                            matchedTier = LookupTier.CONTENT_DESCRIPTION,
                            attemptsCount = attempt,
                            latencyMs = System.currentTimeMillis() - startTime,
                            message = "Resolved via Tier 3 Content Description"
                        )
                    }
                }

                // Tier 4: Screen Bounds Coordinates
                if (!request.boundsStr.isNullOrBlank()) {
                    val boundsNode = findNodeByBounds(root, request.boundsStr)
                    if (boundsNode != null) {
                        Log.d(TAG, "Resolved node via Tier 4 (Bounds): ${request.boundsStr}")
                        return MaxLookupResult(
                            node = boundsNode,
                            matchedTier = LookupTier.BOUNDS_RECT,
                            attemptsCount = attempt,
                            latencyMs = System.currentTimeMillis() - startTime,
                            message = "Resolved via Tier 4 Screen Bounds"
                        )
                    }
                }
            }

            if (attempt < maxRetries) {
                delay(currentDelay)
                currentDelay *= 2 // Exponential backoff (300ms -> 600ms -> 1200ms)
            }
        }

        // Record failure log
        val failureLog = MaxAccessibilityFailureLog(
            packageName = request.targetPackageName ?: InshakeAccessibilityService.currentScreenContext.value.packageName,
            appVersion = "1.0.0",
            lookupRequest = request,
            failureReason = "Failed to resolve node across all 4 lookup tiers after $maxRetries attempts"
        )
        failureLogs[failureLog.id] = failureLog
        Log.w(TAG, "Node lookup failed: ${failureLog.failureReason}")

        return MaxLookupResult(
            node = null,
            matchedTier = LookupTier.NONE,
            attemptsCount = maxRetries,
            latencyMs = System.currentTimeMillis() - startTime,
            message = failureLog.failureReason
        )
    }

    /**
     * Traverses root hierarchy searching for partial text match.
     */
    private fun findNodeByPartialText(root: AccessibilityNodeInfo?, targetText: String): AccessibilityNodeInfo? {
        if (root == null) return null
        val lowerTarget = targetText.lowercase().trim()

        fun search(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            val nodeText = node.text?.toString()?.lowercase()?.trim()
            if (!nodeText.isNullOrEmpty() && nodeText.contains(lowerTarget)) {
                return node
            }
            for (i in 0 until node.childCount) {
                val found = search(node.getChild(i))
                if (found != null) return found
            }
            return null
        }

        return search(root)
    }

    /**
     * Traverses root hierarchy searching for node matching target bounds string.
     */
    private fun findNodeByBounds(root: AccessibilityNodeInfo?, targetBoundsStr: String): AccessibilityNodeInfo? {
        if (root == null) return null

        fun search(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            val boundsStr = "[${bounds.left},${bounds.top}][${bounds.right},${bounds.bottom}]"
            if (boundsStr == targetBoundsStr) {
                return node
            }
            for (i in 0 until node.childCount) {
                val found = search(node.getChild(i))
                if (found != null) return found
            }
            return null
        }

        return search(root)
    }

    /**
     * Verifies whether screen state updated after action execution.
     */
    suspend fun verifyScreenStateChange(
        previousPackageName: String,
        previousTextSummary: String,
        settleDelayMs: Long = 500L
    ): Boolean {
        delay(settleDelayMs)
        val service = InshakeAccessibilityService.instance ?: return false
        val root = try { service.rootInActiveWindow } catch (e: Exception) { null } ?: return false

        val currentPackage = root.packageName?.toString() ?: ""
        val snapshot = MaxScreenReader.captureScreen(compact = true)
        val currentSummary = snapshot.nodes.take(5).joinToString { it.text ?: "" }

        val changed = currentPackage != previousPackageName || currentSummary != previousTextSummary
        Log.d(TAG, "Screen verification: stateChanged = $changed")
        return changed
    }

    fun getFailureLogs(): List<MaxAccessibilityFailureLog> = failureLogs.values.toList()
}
