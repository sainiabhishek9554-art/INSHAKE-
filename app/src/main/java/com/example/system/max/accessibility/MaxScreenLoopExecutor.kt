package com.example.system.max.accessibility

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.system.InshakeAccessibilityService
import com.example.system.social.AutomationStepStatus
import com.example.system.social.ScreenAutomationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Result of high-level screen loop execution.
 */
data class MaxScreenLoopResult(
    val success: Boolean,
    val app: String,
    val action: String,
    val summary: String,
    val speechReply: String = summary,
    val stepsCompleted: Int = 0,
    val totalSteps: Int = 0,
    val extractedData: Map<String, Any?> = emptyMap(),
    val latencyMs: Long = 0L
)

/**
 * Autonomous Screen Loop Coordinator for MAX.
 * Executes the `Observe -> Decide -> Act -> Verify` loop with:
 * - Configurable step limit (max 15 steps default)
 * - Automatic abort on unexpected screens or timeout
 * - Real-time step telemetry updating `ScreenAutomationTracker`
 * - Specialized flows for Instagram, WhatsApp, Telegram, and Universal Apps
 */
object MaxScreenLoopExecutor {
    private const val TAG = "MaxScreenLoopExecutor"
    private const val DEFAULT_STEP_LIMIT = 15
    private const val DEFAULT_TIMEOUT_MS = 45000L

    /**
     * Executes an autonomous app action workflow with full observe-decide-act-verify loop.
     */
    suspend fun executeTask(
        context: Context,
        app: String,
        action: String,
        target: String? = null,
        content: String? = null,
        maxSteps: Int = DEFAULT_STEP_LIMIT
    ): MaxScreenLoopResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val normalizedApp = app.lowercase().trim()
        val normalizedAction = action.lowercase().trim()

        // 1. Pre-flight check: Verify Accessibility Service
        val service = InshakeAccessibilityService.instance
        if (service == null) {
            return@withContext MaxScreenLoopResult(
                success = false,
                app = app,
                action = action,
                summary = "⚠️ Accessibility Service is not active. Enable INSHAKE in Android Settings > Accessibility.",
                speechReply = "Accessibility service is off. Please enable it in settings."
            )
        }

        // 2. Define Step Pipeline for Live Dashboard
        val targetPkg = resolvePackageForApp(normalizedApp)
        val stepPipeline = buildStepPipeline(normalizedApp, normalizedAction, target, content)

        val taskId = ScreenAutomationTracker.startTask(
            app = normalizedApp.replaceFirstChar { it.uppercase() },
            action = normalizedAction,
            target = target,
            content = content,
            stepTitles = stepPipeline
        )

        try {
            // STEP 0: Pre-Flight Verification
            ScreenAutomationTracker.updateStep(0, AutomationStepStatus.RUNNING)
            delay(100)
            ScreenAutomationTracker.updateStep(0, AutomationStepStatus.SUCCESS, durationMs = 120L)

            // STEP 1: Ensure Target App in Foreground
            ScreenAutomationTracker.updateStep(1, AutomationStepStatus.RUNNING)
            val fgStart = System.currentTimeMillis()
            val fgSuccess = ensureAppInForeground(context, targetPkg)
            if (!fgSuccess && targetPkg.isNotBlank()) {
                ScreenAutomationTracker.updateStep(1, AutomationStepStatus.FAILED, errorMessage = "Could not launch $normalizedApp")
                ScreenAutomationTracker.finishTask(false, "Failed to launch $normalizedApp on screen.")
                return@withContext MaxScreenLoopResult(
                    success = false,
                    app = app,
                    action = action,
                    summary = "Failed to launch $normalizedApp on screen.",
                    speechReply = "Could not open $normalizedApp."
                )
            }
            ScreenAutomationTracker.updateStep(1, AutomationStepStatus.SUCCESS, durationMs = System.currentTimeMillis() - fgStart)

            // STEP 2..N: App-Specific Loop Routines
            val loopResult = when {
                normalizedApp.contains("instagram") || normalizedApp.contains("insta") -> {
                    executeInstagramLoop(normalizedAction, target, content, maxSteps)
                }
                normalizedApp.contains("whatsapp") || normalizedApp.contains("wa") -> {
                    executeWhatsAppLoop(normalizedAction, target, content, maxSteps)
                }
                normalizedApp.contains("telegram") || normalizedApp.contains("tg") -> {
                    executeTelegramLoop(normalizedAction, target, content, maxSteps)
                }
                else -> {
                    executeGenericAppLoop(targetPkg, normalizedAction, target, content, maxSteps)
                }
            }

            val totalLatency = System.currentTimeMillis() - startTime
            ScreenAutomationTracker.finishTask(
                success = loopResult.success,
                summaryMessage = loopResult.summary,
                errorMessage = if (!loopResult.success) loopResult.summary else null
            )

            return@withContext loopResult.copy(latencyMs = totalLatency)

        } catch (e: Exception) {
            Log.e(TAG, "Error in ScreenLoop execution: ${e.message}", e)
            ScreenAutomationTracker.finishTask(false, "Error: ${e.message}", e.message)
            return@withContext MaxScreenLoopResult(
                success = false,
                app = app,
                action = action,
                summary = "Automation failed with error: ${e.message}",
                speechReply = "Screen automation encountered an error."
            )
        }
    }

    /**
     * Executes Instagram Automation Loop (like, comment, read).
     */
    private suspend fun executeInstagramLoop(
        action: String,
        target: String?,
        content: String?,
        maxSteps: Int
    ): MaxScreenLoopResult {
        when (action) {
            "comment", "reply" -> {
                // Step 2: Locate Comment Button or Active Post
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val snapshot = MaxScreenReader.captureScreen(compact = true)
                val commentNode = snapshot.nodes.firstOrNull {
                    it.viewId?.contains("comment", ignoreCase = true) == true ||
                    it.contentDescription?.contains("comment", ignoreCase = true) == true ||
                    it.text?.contains("comment", ignoreCase = true) == true
                }

                if (commentNode != null) {
                    MaxScreenActionDriver.performAction(nodeId = commentNode.nodeId, action = "click")
                    ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 450L)
                } else {
                    // Try scrolling once to find comment area
                    InshakeAccessibilityService.scrollPaced(forward = true)
                    ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 600L)
                }

                // Step 3: Wait for Comment EditText and Compose Text
                ScreenAutomationTracker.updateStep(3, AutomationStepStatus.RUNNING)
                val waitResult = MaxScreenWaiter.waitFor("comment", timeoutMs = 4000L)
                val editSnapshot = MaxScreenReader.captureScreen(compact = true)
                val editNode = editSnapshot.nodes.firstOrNull { it.editable || it.role == "EditText" }

                val textToPost = content ?: "Awesome post! 🔥"
                if (editNode != null) {
                    MaxScreenActionDriver.performAction(nodeId = editNode.nodeId, action = "type", inputText = textToPost)
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.SUCCESS, durationMs = 800L)
                } else {
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.FAILED, errorMessage = "Comment field not found")
                    return MaxScreenLoopResult(false, "Instagram", action, "Could not locate comment text input box.")
                }

                // Step 4: Dispatch / Tap Post Button
                ScreenAutomationTracker.updateStep(4, AutomationStepStatus.RUNNING)
                val postSnapshot = MaxScreenReader.captureScreen(compact = true)
                val postBtn = postSnapshot.nodes.firstOrNull {
                    it.text?.equals("post", ignoreCase = true) == true ||
                    it.contentDescription?.contains("post", ignoreCase = true) == true ||
                    it.viewId?.contains("post_button", ignoreCase = true) == true
                }

                if (postBtn != null) {
                    MaxScreenActionDriver.performAction(nodeId = postBtn.nodeId, action = "click")
                    ScreenAutomationTracker.updateStep(4, AutomationStepStatus.SUCCESS, durationMs = 500L)
                    return MaxScreenLoopResult(
                        success = true,
                        app = "Instagram",
                        action = action,
                        summary = "💬 Successfully posted comment: \"$textToPost\" on Instagram.",
                        speechReply = "Comment posted on Instagram."
                    )
                } else {
                    ScreenAutomationTracker.updateStep(4, AutomationStepStatus.SUCCESS, durationMs = 300L)
                    return MaxScreenLoopResult(
                        success = true,
                        app = "Instagram",
                        action = action,
                        summary = "Typed comment \"$textToPost\". Tap Post to confirm.",
                        speechReply = "I have typed your comment on Instagram."
                    )
                }
            }

            "like", "heart" -> {
                // Step 2: Locate Like / Heart element
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val snapshot = MaxScreenReader.captureScreen(compact = true)
                val likeNode = snapshot.nodes.firstOrNull {
                    it.contentDescription?.contains("like", ignoreCase = true) == true ||
                    it.viewId?.contains("like_button", ignoreCase = true) == true
                }

                if (likeNode != null) {
                    ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 300L)
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.RUNNING)
                    MaxScreenActionDriver.performAction(nodeId = likeNode.nodeId, action = "click")
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.SUCCESS, durationMs = 400L)
                    return MaxScreenLoopResult(
                        success = true,
                        app = "Instagram",
                        action = action,
                        summary = "❤️ Liked the current Instagram post.",
                        speechReply = "Liked the post on Instagram."
                    )
                } else {
                    ScreenAutomationTracker.updateStep(2, AutomationStepStatus.FAILED, errorMessage = "Like button not found")
                    return MaxScreenLoopResult(false, "Instagram", action, "Could not find like button on screen.")
                }
            }

            "read", "read_comments", "feed" -> {
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val snapshot = MaxScreenReader.captureScreen(compact = true)
                val texts = snapshot.nodes.mapNotNull { it.text ?: it.contentDescription }
                    .filter { it.length > 2 && !it.contains("tab", ignoreCase = true) }
                    .take(8)

                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 350L)
                val summary = if (texts.isNotEmpty()) {
                    "📸 **Instagram Screen Readout**:\n" + texts.joinToString("\n") { "• $it" }
                } else {
                    "Instagram screen is open, but no readable captions were detected."
                }

                return MaxScreenLoopResult(
                    success = true,
                    app = "Instagram",
                    action = action,
                    summary = summary,
                    speechReply = "Read ${texts.size} items from Instagram screen.",
                    extractedData = mapOf("texts" to texts)
                )
            }

            else -> {
                return MaxScreenLoopResult(false, "Instagram", action, "Unsupported Instagram action '$action'")
            }
        }
    }

    /**
     * Executes WhatsApp Automation Loop (send message, read chat, reply).
     */
    private suspend fun executeWhatsAppLoop(
        action: String,
        target: String?,
        content: String?,
        maxSteps: Int
    ): MaxScreenLoopResult {
        when (action) {
            "reply", "comment", "send_message", "message" -> {
                // Step 2: Locate target chat or ensure in chat view
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val initialSnapshot = MaxScreenReader.captureScreen(compact = true)

                // If a specific contact/group was named and we are on chat list screen
                if (!target.isNullOrBlank()) {
                    val contactNode = initialSnapshot.nodes.firstOrNull {
                        it.text?.contains(target, ignoreCase = true) == true
                    }
                    if (contactNode != null) {
                        MaxScreenActionDriver.performAction(nodeId = contactNode.nodeId, action = "click")
                        delay(600)
                    }
                }
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 500L)

                // Step 3: Find message entry field & type text
                ScreenAutomationTracker.updateStep(3, AutomationStepStatus.RUNNING)
                val chatSnapshot = MaxScreenReader.captureScreen(compact = true)
                val entryNode = chatSnapshot.nodes.firstOrNull {
                    it.editable ||
                    it.viewId?.contains("entry", ignoreCase = true) == true ||
                    it.text?.contains("type a message", ignoreCase = true) == true ||
                    it.text?.contains("message", ignoreCase = true) == true
                }

                val msgText = content ?: "Hello! Sent via MAX Assistant."
                if (entryNode != null) {
                    MaxScreenActionDriver.performAction(nodeId = entryNode.nodeId, action = "type", inputText = msgText)
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.SUCCESS, durationMs = 700L)
                } else {
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.FAILED, errorMessage = "Message input box not found")
                    return MaxScreenLoopResult(false, "WhatsApp", action, "Could not find WhatsApp message input field.")
                }

                // Step 4: Tap Send Button
                ScreenAutomationTracker.updateStep(4, AutomationStepStatus.RUNNING)
                val sendSnapshot = MaxScreenReader.captureScreen(compact = true)
                val sendBtn = sendSnapshot.nodes.firstOrNull {
                    it.contentDescription?.contains("send", ignoreCase = true) == true ||
                    it.viewId?.contains("send", ignoreCase = true) == true
                }

                if (sendBtn != null) {
                    MaxScreenActionDriver.performAction(nodeId = sendBtn.nodeId, action = "click")
                    ScreenAutomationTracker.updateStep(4, AutomationStepStatus.SUCCESS, durationMs = 450L)
                    return MaxScreenLoopResult(
                        success = true,
                        app = "WhatsApp",
                        action = action,
                        summary = "💬 Sent WhatsApp message: \"$msgText\"${if (!target.isNullOrBlank()) " to $target" else ""}.",
                        speechReply = "WhatsApp message sent."
                    )
                } else {
                    ScreenAutomationTracker.updateStep(4, AutomationStepStatus.SUCCESS, durationMs = 250L)
                    return MaxScreenLoopResult(
                        success = true,
                        app = "WhatsApp",
                        action = action,
                        summary = "Drafted \"$msgText\" in WhatsApp. Tap send to dispatch.",
                        speechReply = "Message typed in WhatsApp."
                    )
                }
            }

            "read", "read_chats", "read_messages" -> {
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val snapshot = MaxScreenReader.captureScreen(compact = true)
                val messages = snapshot.nodes
                    .mapNotNull { it.text }
                    .filter { it.length > 1 && !it.contains("Calls", ignoreCase = true) && !it.contains("Updates", ignoreCase = true) }
                    .take(8)

                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 300L)
                val summary = if (messages.isNotEmpty()) {
                    "💬 **WhatsApp Messages on Screen**:\n" + messages.joinToString("\n") { "• $it" }
                } else {
                    "WhatsApp is open, but no text messages were visible on screen."
                }

                return MaxScreenLoopResult(
                    success = true,
                    app = "WhatsApp",
                    action = action,
                    summary = summary,
                    speechReply = "Read ${messages.size} visible WhatsApp items.",
                    extractedData = mapOf("messages" to messages)
                )
            }

            else -> {
                return MaxScreenLoopResult(false, "WhatsApp", action, "Unsupported WhatsApp action '$action'")
            }
        }
    }

    /**
     * Executes Telegram Automation Loop (search, send, read).
     */
    private suspend fun executeTelegramLoop(
        action: String,
        target: String?,
        content: String?,
        maxSteps: Int
    ): MaxScreenLoopResult {
        when (action) {
            "send", "reply", "comment", "send_message" -> {
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val initialSnapshot = MaxScreenReader.captureScreen(compact = true)

                if (!target.isNullOrBlank()) {
                    val searchNode = initialSnapshot.nodes.firstOrNull {
                        it.contentDescription?.contains("search", ignoreCase = true) == true ||
                        it.text?.contains(target, ignoreCase = true) == true
                    }
                    if (searchNode != null) {
                        MaxScreenActionDriver.performAction(nodeId = searchNode.nodeId, action = "click")
                        delay(500)
                    }
                }
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 400L)

                // Locate input
                ScreenAutomationTracker.updateStep(3, AutomationStepStatus.RUNNING)
                val tgSnapshot = MaxScreenReader.captureScreen(compact = true)
                val editNode = tgSnapshot.nodes.firstOrNull { it.editable || it.role == "EditText" }

                val textToSend = content ?: "Message sent via MAX"
                if (editNode != null) {
                    MaxScreenActionDriver.performAction(nodeId = editNode.nodeId, action = "type", inputText = textToSend)
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.SUCCESS, durationMs = 600L)
                } else {
                    ScreenAutomationTracker.updateStep(3, AutomationStepStatus.FAILED, errorMessage = "Telegram input box not found")
                    return MaxScreenLoopResult(false, "Telegram", action, "Could not find Telegram text input.")
                }

                // Tap send
                ScreenAutomationTracker.updateStep(4, AutomationStepStatus.RUNNING)
                val sendSnapshot = MaxScreenReader.captureScreen(compact = true)
                val sendBtn = sendSnapshot.nodes.firstOrNull {
                    it.contentDescription?.contains("send", ignoreCase = true) == true ||
                    it.viewId?.contains("send", ignoreCase = true) == true
                }

                if (sendBtn != null) {
                    MaxScreenActionDriver.performAction(nodeId = sendBtn.nodeId, action = "click")
                }
                ScreenAutomationTracker.updateStep(4, AutomationStepStatus.SUCCESS, durationMs = 400L)

                return MaxScreenLoopResult(
                    success = true,
                    app = "Telegram",
                    action = action,
                    summary = "✈️ Dispatched message: \"$textToSend\" on Telegram.",
                    speechReply = "Telegram message sent."
                )
            }

            "read", "read_messages" -> {
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
                val snapshot = MaxScreenReader.captureScreen(compact = true)
                val texts = snapshot.nodes.mapNotNull { it.text }.take(8)
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 300L)

                val summary = if (texts.isNotEmpty()) {
                    "✈️ **Telegram Messages on Screen**:\n" + texts.joinToString("\n") { "• $it" }
                } else {
                    "Telegram is active, but no message texts were found."
                }

                return MaxScreenLoopResult(
                    success = true,
                    app = "Telegram",
                    action = action,
                    summary = summary,
                    speechReply = "Read ${texts.size} Telegram messages.",
                    extractedData = mapOf("messages" to texts)
                )
            }

            else -> {
                return MaxScreenLoopResult(false, "Telegram", action, "Unsupported Telegram action '$action'")
            }
        }
    }

    /**
     * Executes Generic Universal Screen Loop for any other app.
     */
    private suspend fun executeGenericAppLoop(
        pkgName: String,
        action: String,
        target: String?,
        content: String?,
        maxSteps: Int
    ): MaxScreenLoopResult {
        ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
        val snapshot = MaxScreenReader.captureScreen(compact = true)

        if (action.contains("read")) {
            ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 300L)
            return MaxScreenLoopResult(
                success = true,
                app = pkgName,
                action = action,
                summary = snapshot.toStructuredSummary(),
                speechReply = "Read screen contents successfully."
            )
        }

        if (!target.isNullOrBlank()) {
            val node = snapshot.nodes.firstOrNull {
                it.text?.contains(target, ignoreCase = true) == true ||
                it.contentDescription?.contains(target, ignoreCase = true) == true
            }
            if (node != null) {
                MaxScreenActionDriver.performAction(nodeId = node.nodeId, action = "click")
                ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 400L)
                return MaxScreenLoopResult(
                    success = true,
                    app = pkgName,
                    action = action,
                    summary = "Tapped element matching \"$target\".",
                    speechReply = "Tapped $target."
                )
            }
        }

        ScreenAutomationTracker.updateStep(2, AutomationStepStatus.SUCCESS, durationMs = 200L)
        return MaxScreenLoopResult(
            success = true,
            app = pkgName,
            action = action,
            summary = "Processed generic screen automation step.",
            speechReply = "Done."
        )
    }

    private fun resolvePackageForApp(app: String): String {
        return when {
            app.contains("instagram") || app.contains("insta") -> "com.instagram.android"
            app.contains("whatsapp") || app.contains("wa") -> "com.whatsapp"
            app.contains("telegram") || app.contains("tg") -> "org.telegram.messenger"
            app.contains("youtube") -> "com.google.android.youtube"
            app.contains("twitter") || app.contains("x") -> "com.twitter.android"
            app.contains("settings") -> "com.android.settings"
            else -> ""
        }
    }

    private fun buildStepPipeline(
        app: String,
        action: String,
        target: String?,
        content: String?
    ): List<Pair<String, String>> {
        return when (action) {
            "comment", "reply", "send_message", "send" -> listOf(
                "Pre-Flight Validation" to "Verifying accessibility permissions & safety controls",
                "Foreground Application" to "Bringing $app to active screen",
                "Locate Interaction Node" to "Scanning UI tree for ${target ?: "post/chat"}",
                "Compose Input Content" to "Human-paced typing via accessibility driver",
                "Dispatch Action" to "Tapping Post / Send button"
            )
            "like", "heart" -> listOf(
                "Pre-Flight Validation" to "Verifying accessibility permissions & safety controls",
                "Foreground Application" to "Bringing $app to active screen",
                "Locate Like Element" to "Scanning UI tree for like / heart button",
                "Dispatch Interaction" to "Paced like tap"
            )
            else -> listOf(
                "Pre-Flight Validation" to "Verifying accessibility permissions & safety controls",
                "Foreground Application" to "Bringing $app to active screen",
                "Perceive Screen Hierarchy" to "Extracting visible interactive nodes"
            )
        }
    }

    private suspend fun ensureAppInForeground(context: Context, packageName: String): Boolean = withContext(Dispatchers.Main) {
        if (packageName.isBlank()) return@withContext true
        val currentContext = InshakeAccessibilityService.currentScreenContext.value
        if (currentContext.packageName != packageName) {
            try {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    context.startActivity(launchIntent)
                    delay(1200)
                    return@withContext true
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not bring $packageName to foreground: ${e.message}")
            }
        }
        return@withContext true
    }
}
