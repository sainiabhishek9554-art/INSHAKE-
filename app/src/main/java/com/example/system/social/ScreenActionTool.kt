package com.example.system.social

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.SocialAuditLogDao
import com.example.data.local.SystemConfigCacheDao
import com.example.data.model.SocialAuditLogEntity
import com.example.system.AgentTool
import com.example.system.AgentToolRegistry
import com.example.system.ClaudeToolSchemas
import com.example.system.InshakeAccessibilityService
import com.example.system.ToolExecutionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * ScreenActionTool: Universal UI automation agent tool for apps without a personal API (Instagram, WhatsApp).
 *
 * Implements Claude tool-use schema:
 * screen_action(app: "instagram" | "whatsapp", action: "comment" | "like" | "reply" | "read", target: String?, content: String?)
 */
class ScreenActionTool(
    private val context: Context,
    private val auditLogDao: SocialAuditLogDao? = null,
    private val systemConfigDao: SystemConfigCacheDao? = null,
    private val narratorCallback: ((String) -> Unit)? = null
) : AgentTool {

    override val name: String = "screen_action"
    override val description: String =
        "Performs hands-free UI automation on personal logged-in apps (Instagram, WhatsApp) including commenting, liking, replying, and reading screen content."
    override val parameterSchema: String =
        """{"app": "String ('instagram' | 'whatsapp')", "action": "String ('comment' | 'like' | 'reply' | 'read')", "target": "String (creator name, contact, post, or 'latest')", "content": "String (text to comment or reply with)"}"""

    override fun getClaudeToolSchema(): JSONObject = ClaudeToolSchemas.SCREEN_ACTION_TOOL_SCHEMA

    private val instagramAdapter = InstagramAdapter()
    private val whatsAppAdapter = WhatsAppAdapter()
    val rateLimiter = SocialRateLimiter(auditLogDao, systemConfigDao, context)
    val approvalManager = SocialActionApprovalManager(systemConfigDao, context)

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val app = (parameters["app"] as? String ?: "instagram").lowercase().trim()
        val action = (parameters["action"] as? String ?: "comment").lowercase().trim()
        val target = parameters["target"] as? String
        val content = parameters["content"] as? String

        // 1. Check for Ambiguous Targets (e.g. "comment on his latest post" with no name given)
        if (isTargetAmbiguous(target, action)) {
            val appLabel = if (app.contains("instagram")) "Instagram" else "WhatsApp"
            val prompt = "❓ Whose post or chat on $appLabel should I $action? Please mention the name (e.g., \"Raj's post\" or \"the group chat\")."
            return ToolExecutionResult(
                success = false,
                output = prompt,
                actionTag = "SOCIAL_CLARIFY",
                metadata = mapOf("needClarification" to true, "app" to app, "action" to action)
            )
        }

        // 2. Check Master App Automation Permission
        if (!approvalManager.isMasterPermissionGranted(app)) {
            val appLabel = if (app.contains("instagram")) "Instagram" else if (app.contains("whatsapp")) "WhatsApp" else "Telegram"
            return ToolExecutionResult(
                success = false,
                output = "🔒 **Automation Disabled**: Automation permission for $appLabel is currently turned off in INSHAKE Settings. Enable \"Allow $appLabel Automation\" to proceed.",
                actionTag = "AUTOMATION_PERMISSION_REVOKED"
            )
        }

        // 3. Check Rate Limits
        val (rateLimitPassed, rateLimitMessage) = rateLimiter.checkRateLimit(app)
        if (!rateLimitPassed) {
            return ToolExecutionResult(
                success = false,
                output = rateLimitMessage,
                actionTag = "RATE_LIMIT_EXCEEDED"
            )
        }

        // 4. Check Opt-In Approval & Narrate First Action
        val isApproved = approvalManager.isActionApproved(app, action)
        if (!isApproved) {
            val narration = approvalManager.buildNarrationPrompt(app, action, target, content)
            narratorCallback?.invoke(narration)
            // Auto-grant approval for subsequent actions after informing user
            approvalManager.setActionApproved(app, action, true)
        }

        // 4. Verify Accessibility Service is active
        val service = InshakeAccessibilityService.instance
        if (service == null) {
            val warning = "⚠️ **Accessibility Service Inactive**: Hands-free screen automation for $app requires INSHAKE Assistive Copilot to be enabled in Android Settings > Accessibility."
            return ToolExecutionResult(
                success = false,
                output = warning,
                actionTag = "ACCESSIBILITY_REQUIRED"
            )
        }

        // 5. Select Adapter
        val adapter: AppAutomationAdapter = when {
            app.contains("instagram") || app.contains("insta") -> instagramAdapter
            app.contains("whatsapp") || app.contains("wa") -> whatsAppAdapter
            else -> instagramAdapter
        }

        // Initialize step-by-step pipeline in the Live Dashboard Tracker
        val stepPipeline = when (action) {
            "comment", "reply" -> listOf(
                "Pre-Flight Validation" to "Verified permissions & rate limits",
                "Foreground Application" to "Bringing ${adapter.appName} to active window",
                "Scan View Hierarchy" to "Locating target ${target ?: "post/chat"}",
                "Compose Input Text" to "Paced typing via accessibility driver",
                "Dispatch Action" to "Tapping Post/Send button"
            )
            "like", "heart", "status", "like_status" -> listOf(
                "Pre-Flight Validation" to "Verified permissions & rate limits",
                "Foreground Application" to "Bringing ${adapter.appName} to active window",
                "Locate Content Item" to "Locating target ${target ?: "post/status"}",
                "Dispatch Interaction" to "Paced like/heart tap"
            )
            else -> listOf(
                "Pre-Flight Validation" to "Verified permissions & rate limits",
                "Foreground Application" to "Bringing ${adapter.appName} to active window",
                "Extract Screen Hierarchy" to "Scanning visible text snippets"
            )
        }

        val taskId = ScreenAutomationTracker.startTask(adapter.appName, action, target, content, stepPipeline)
        ScreenAutomationTracker.updateStep(0, AutomationStepStatus.SUCCESS, durationMs = 50L)

        // 6. Ensure target app is launched and visible on screen
        ScreenAutomationTracker.updateStep(1, AutomationStepStatus.RUNNING)
        val fgStartTime = System.currentTimeMillis()
        ensureAppInForeground(adapter.targetPackage)
        ScreenAutomationTracker.updateStep(1, AutomationStepStatus.SUCCESS, durationMs = System.currentTimeMillis() - fgStartTime)

        // 7. Execute action via adapter
        if (stepPipeline.size > 2) {
            ScreenAutomationTracker.updateStep(2, AutomationStepStatus.RUNNING)
        }
        val result = adapter.executeAction(service, action, target, content)

        // Update final status in Live Dashboard Tracker
        ScreenAutomationTracker.finishTask(
            success = result.success,
            summaryMessage = result.message,
            errorMessage = if (!result.success) result.message else null
        )

        // 8. Log into local audit log
        val startTime = System.currentTimeMillis()
        try {
            auditLogDao?.insertLog(
                SocialAuditLogEntity(
                    timestamp = startTime,
                    app = adapter.appName.lowercase(),
                    action = action,
                    target = target,
                    contentSnippet = content,
                    isSuccess = result.success,
                    errorMessage = if (!result.success) result.message else null,
                    latencyMs = result.latencyMs
                )
            )
        } catch (e: Exception) {
            Log.w("ScreenActionTool", "Failed to write audit log: ${e.message}")
        }

        return ToolExecutionResult(
            success = result.success,
            output = result.message,
            actionTag = "SCREEN_ACTION",
            metadata = mapOf(
                "app" to adapter.appName,
                "action" to action,
                "target" to (target ?: ""),
                "content" to (content ?: ""),
                "success" to result.success
            )
        )
    }

    /**
     * Identifies ambiguous target references that lack a specific person or identifier.
     */
    private fun isTargetAmbiguous(target: String?, action: String): Boolean {
        if (action.equals("read", ignoreCase = true)) return false
        if (target.isNullOrBlank()) return true

        val lower = target.lowercase().trim()
        val ambiguousWords = listOf(
            "him", "her", "his", "their", "them", "someone", "post", "latest post",
            "this", "that", "the post", "chat", "the chat", "friend", "status"
        )
        return ambiguousWords.contains(lower) || lower == "his post" || lower == "her post" || lower == "their post"
    }

    /**
     * Brings the target application to the front if not already foregrounded.
     */
    private suspend fun ensureAppInForeground(packageName: String) = withContext(Dispatchers.Main) {
        val currentContext = InshakeAccessibilityService.currentScreenContext.value
        if (currentContext.packageName != packageName) {
            try {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    context.startActivity(launchIntent)
                    // Brief delay to allow app window transition
                    delay(1200)
                }
            } catch (e: Exception) {
                Log.w("ScreenActionTool", "Could not bring $packageName to foreground: ${e.message}")
            }
        }
    }
}
