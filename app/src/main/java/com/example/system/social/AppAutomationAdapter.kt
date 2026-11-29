package com.example.system.social

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Result returned by an AppAutomationAdapter action execution.
 */
data class ScreenActionResult(
    val success: Boolean,
    val message: String,
    val app: String,
    val action: String,
    val target: String? = null,
    val content: String? = null,
    val readSnippets: List<String> = emptyList(),
    val latencyMs: Long = 0L
)

/**
 * Universal interface for app-specific UI automation adapters (Instagram, WhatsApp, etc.).
 *
 * Isolates all app-specific view-IDs, resource IDs, and hierarchy navigation logic
 * so UI changes in one app only break its respective adapter file.
 */
interface AppAutomationAdapter {
    val targetPackage: String
    val appName: String

    /**
     * Executes the requested high-level user action on the app.
     */
    suspend fun executeAction(
        service: AccessibilityService,
        action: String,
        target: String?,
        content: String?
    ): ScreenActionResult

    /**
     * Reads visible text and feed items from the current active screen.
     */
    suspend fun readScreenContent(service: AccessibilityService): ScreenActionResult

    /**
     * Taps the like button or heart icon on the target post or message.
     */
    suspend fun like(
        service: AccessibilityService,
        target: String?
    ): ScreenActionResult

    /**
     * Types and sends a comment or message reply.
     */
    suspend fun commentOrReply(
        service: AccessibilityService,
        target: String?,
        content: String
    ): ScreenActionResult

    /**
     * Convenience alias for readScreenContent.
     */
    suspend fun read(service: AccessibilityService): ScreenActionResult = readScreenContent(service)

    /**
     * Convenience alias for commentOrReply.
     */
    suspend fun comment(
        service: AccessibilityService,
        target: String?,
        content: String
    ): ScreenActionResult = commentOrReply(service, target, content)

    /**
     * Convenience alias for commentOrReply.
     */
    suspend fun reply(
        service: AccessibilityService,
        target: String?,
        content: String
    ): ScreenActionResult = commentOrReply(service, target, content)
}
