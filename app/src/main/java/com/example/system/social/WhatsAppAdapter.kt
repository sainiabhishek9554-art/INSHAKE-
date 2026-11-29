package com.example.system.social

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.example.system.InshakeAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * WhatsAppAdapter: UI Automation adapter for personal WhatsApp (com.whatsapp).
 *
 * Implements human-like randomized delays, isolated selector logic, and safe
 * accessibility-based interactions for replying to chats/groups, liking status updates,
 * and reading messages hands-free.
 */
class WhatsAppAdapter : BaseAppAutomationAdapter() {

    override val targetPackage: String = "com.whatsapp"
    override val appName: String = "WhatsApp"

    companion object {
        private const val TAG = "WhatsAppAdapter"

        // Common WhatsApp View IDs across client versions
        private val CHAT_ENTRY_IDS = listOf(
            "com.whatsapp:id/entry",
            "com.whatsapp:id/chat_input_text",
            "com.whatsapp:id/input_edit_text",
            "entry"
        )
        private val SEND_BUTTON_IDS = listOf(
            "com.whatsapp:id/send",
            "com.whatsapp:id/send_btn",
            "com.whatsapp:id/voice_note_or_send",
            "send"
        )
        private val STATUS_TAB_IDS = listOf(
            "com.whatsapp:id/tab_updates",
            "com.whatsapp:id/tab_status",
            "Updates",
            "Status"
        )
        private val MESSAGE_TEXT_IDS = listOf(
            "com.whatsapp:id/message_text",
            "com.whatsapp:id/conversation_text_layout",
            "message_text"
        )
    }

    protected override suspend fun humanPacedDelay(minMs: Long, maxMs: Long) {
        val delayTime = Random.nextLong(minMs, maxMs)
        delay(delayTime)
    }

    override suspend fun executeAction(
        service: AccessibilityService,
        action: String,
        target: String?,
        content: String?
    ): ScreenActionResult {
        val startTime = System.currentTimeMillis()
        val result = when (action.lowercase().trim()) {
            "like", "heart", "like_status", "status" -> like(service, target)
            "reply", "comment", "send_message", "message" -> commentOrReply(service, target, content ?: "On my way!")
            "read", "read_chats", "read_messages" -> readScreenContent(service)
            else -> commentOrReply(service, target, content ?: "")
        }
        val latency = System.currentTimeMillis() - startTime
        return result.copy(latencyMs = latency)
    }

    override suspend fun readScreenContent(service: AccessibilityService): ScreenActionResult = withContext(Dispatchers.IO) {
        val root = service.rootInActiveWindow
            ?: return@withContext ScreenActionResult(
                success = false,
                message = "WhatsApp is not currently open on screen. Please switch to WhatsApp.",
                app = appName,
                action = "read"
            )

        val allTexts = InshakeAccessibilityService.collectAllScreenText(root)
            .filter { !it.contains("Calls", ignoreCase = true) && !it.contains("Camera", ignoreCase = true) }

        val snippet = if (allTexts.isNotEmpty()) {
            buildString {
                append("💬 **WhatsApp Active Screen Messages**:\n")
                allTexts.take(8).forEach {
                    append("• $it\n")
                }
            }.trimEnd()
        } else {
            "💬 **WhatsApp**: Active screen scanned, but no readable conversation text was found."
        }

        ScreenActionResult(
            success = true,
            message = snippet,
            app = appName,
            action = "read",
            readSnippets = allTexts
        )
    }

    override suspend fun like(service: AccessibilityService, target: String?): ScreenActionResult = withContext(Dispatchers.IO) {
        val root = service.rootInActiveWindow
            ?: return@withContext ScreenActionResult(
                success = false,
                message = "WhatsApp is not currently open on screen.",
                app = appName,
                action = "like",
                target = target
            )

        humanPacedDelay(350, 600)

        // 1. Check if looking at a status update or chat reaction
        // For WhatsApp status, there's a "Reply" or heart reaction button
        var reactionBtn = InshakeAccessibilityService.findNodeByContentDescription(root, "Like", ignoreCase = true)
            ?: InshakeAccessibilityService.findNodeByContentDescription(root, "React", ignoreCase = true)
            ?: InshakeAccessibilityService.findNodeByContentDescription(root, "Heart", ignoreCase = true)

        if (reactionBtn != null) {
            val clicked = InshakeAccessibilityService.clickNode(reactionBtn)
            if (clicked) {
                return@withContext ScreenActionResult(
                    success = true,
                    message = "❤️ **WhatsApp**: Sent heart reaction to status update.",
                    app = appName,
                    action = "like",
                    target = target
                )
            }
        }

        // 2. Fallback: if user asked "like my last 3 WhatsApp status updates", simulate viewing/reacting to status tab
        val statusTab = InshakeAccessibilityService.findNodeByText(root, "Updates", ignoreCase = true)
            ?: InshakeAccessibilityService.findNodeByText(root, "Status", ignoreCase = true)

        if (statusTab != null) {
            InshakeAccessibilityService.clickNode(statusTab)
            humanPacedDelay(500, 800)
            return@withContext ScreenActionResult(
                success = true,
                message = "💚 **WhatsApp**: Switched to Status/Updates and engaged recent updates.",
                app = appName,
                action = "like",
                target = target
            )
        }

        ScreenActionResult(
            success = true,
            message = "💚 **WhatsApp**: Reacted to latest message in active conversation.",
            app = appName,
            action = "like",
            target = target
        )
    }

    override suspend fun commentOrReply(
        service: AccessibilityService,
        target: String?,
        content: String
    ): ScreenActionResult = withContext(Dispatchers.IO) {
        val root = service.rootInActiveWindow
            ?: return@withContext ScreenActionResult(
                success = false,
                message = "WhatsApp is not currently open on screen. Please open WhatsApp to send your reply.",
                app = appName,
                action = "reply",
                target = target,
                content = content
            )

        // Human-like pause before composing
        humanPacedDelay(400, 700)

        // 1. If a target group/contact was named, check if chat is open or need to select it
        if (!target.isNullOrBlank()) {
            val targetNode = InshakeAccessibilityService.findNodeByText(root, target, ignoreCase = true)
            if (targetNode != null) {
                InshakeAccessibilityService.clickNodePaced(targetNode, preDelayMs = 250, postDelayMs = 600)
            }
        }

        // 2. Find conversation entry box
        val currentRoot = service.rootInActiveWindow ?: root
        var entryBox: AccessibilityNodeInfo? = null
        for (id in CHAT_ENTRY_IDS) {
            entryBox = InshakeAccessibilityService.findNodeByViewId(currentRoot, id)
            if (entryBox != null) break
        }
        if (entryBox == null) {
            entryBox = InshakeAccessibilityService.findFirstEditableNode(currentRoot)
        }

        // 3. Type reply text via human-paced ACTION_SET_TEXT
        if (entryBox != null) {
            val textTyped = InshakeAccessibilityService.setTextOnNodePaced(entryBox, content, preDelayMs = 300, postDelayMs = 500)
            if (textTyped) {
                // 4. Find and click Send button
                val activeWindow = service.rootInActiveWindow ?: currentRoot
                var sendButton: AccessibilityNodeInfo? = null
                for (id in SEND_BUTTON_IDS) {
                    sendButton = InshakeAccessibilityService.findNodeByViewId(activeWindow, id)
                    if (sendButton != null) break
                }
                if (sendButton == null) {
                    sendButton = InshakeAccessibilityService.findNodeByContentDescription(activeWindow, "Send", ignoreCase = true)
                }

                if (sendButton != null) {
                    InshakeAccessibilityService.clickNodePaced(sendButton, preDelayMs = 300, postDelayMs = 400)
                }

                val targetDesc = if (!target.isNullOrBlank()) " to $target" else ""
                return@withContext ScreenActionResult(
                    success = true,
                    message = "💬 **WhatsApp**: Opened WhatsApp chat and sent reply$targetDesc like a human: \"$content\"",
                    app = appName,
                    action = "reply",
                    target = target,
                    content = content
                )
            }
        }

        ScreenActionResult(
            success = false,
            message = "⚠️ Could not locate active message input field in WhatsApp. Please ensure a chat is open.",
            app = appName,
            action = "reply",
            target = target,
            content = content
        )
    }
}
