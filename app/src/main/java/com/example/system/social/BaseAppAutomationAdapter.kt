package com.example.system.social

import android.accessibilityservice.AccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Base abstract class for app-specific automation adapters (InstagramAdapter, WhatsAppAdapter).
 *
 * Implements common pacing utilities, uniform default action handling for 'comment', 'like',
 * and 'read', and consistent execution flow with cancellation support.
 */
abstract class BaseAppAutomationAdapter : AppAutomationAdapter {

    /**
     * Executes randomized human-like delay between steps to mimic manual interaction.
     * Respects immediate 'Cancel All' emergency requests.
     */
    protected open suspend fun humanPacedDelay(minMs: Long = 400L, maxMs: Long = 800L) {
        if (ScreenAutomationTracker.checkCancellation()) {
            throw CancellationException("Emergency Cancel All triggered by user")
        }
        val delayTime = Random.nextLong(minMs, maxMs)
        delay(delayTime)
        if (ScreenAutomationTracker.checkCancellation()) {
            throw CancellationException("Emergency Cancel All triggered by user")
        }
    }

    override suspend fun executeAction(
        service: AccessibilityService,
        action: String,
        target: String?,
        content: String?
    ): ScreenActionResult {
        if (ScreenAutomationTracker.checkCancellation()) {
            return ScreenActionResult(
                success = false,
                message = "🛑 Emergency Stop: Screen automation was cancelled by user.",
                app = appName,
                action = action,
                target = target,
                content = content
            )
        }
        val startTime = System.currentTimeMillis()
        val normalizedAction = action.lowercase().trim()
        val result = try {
            when (normalizedAction) {
                "like", "heart", "like_status", "status" -> like(service, target)
                "comment" -> comment(service, target, content ?: "")
                "reply", "send_message", "message" -> reply(service, target, content ?: "")
                "read", "read_feed", "feed", "read_chats", "read_messages" -> read(service)
                else -> commentOrReply(service, target, content ?: "")
            }
        } catch (e: CancellationException) {
            ScreenActionResult(
                success = false,
                message = "🛑 Emergency Stop: Ongoing automation was cancelled.",
                app = appName,
                action = action,
                target = target,
                content = content
            )
        } catch (e: Exception) {
            ScreenActionResult(
                success = false,
                message = "⚠️ Automation error: ${e.message}",
                app = appName,
                action = action,
                target = target,
                content = content
            )
        }
        val latency = System.currentTimeMillis() - startTime
        return result.copy(latencyMs = latency)
    }
}
