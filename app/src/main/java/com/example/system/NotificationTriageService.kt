package com.example.system

import android.content.Context
import android.util.Log

/**
 * NotificationTriageTool: Universal AgentTool for Gemini AI & voice commands
 * to summarize missed notifications and clear promotional noise.
 */
class NotificationTriageTool(private val context: Context) : AgentTool {
    override val name: String = "notification_triage"
    override val description: String =
        "Triages incoming notifications, summarizes missed important messages during busy periods, detects urgent alerts/OTPs, and auto-dismisses promotional spam."
    override val parameterSchema: String =
        """{"action": "String ('summarize_missed' | 'auto_dismiss_low_priority' | 'check_urgent' | 'get_unread')", "period_hours": "Int (optional, default 4)"}"""

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val action = (parameters["action"] as? String ?: "").lowercase().trim()
        val periodHours = when (val p = parameters["period_hours"] ?: parameters["period"]) {
            is Number -> p.toInt()
            is String -> p.filter { it.isDigit() }.toIntOrNull() ?: 4
            else -> 4
        }

        return when {
            action == "summarize_missed" || action == "summarize" || action == "what_did_i_miss" -> {
                val summary = NotificationTriageManager.summarizeMissedNotifications(periodHours)
                val formattedList = if (summary.importantItems.isEmpty()) {
                    "No critical messages captured in the last $periodHours hours."
                } else {
                    summary.importantItems.joinToString("\n") {
                        val badge = if (it.isUrgent) "🚨 [URGENT]" else "📩 [MESSAGE]"
                        "$badge ${it.sender} (${it.appName}): \"${it.text}\" • ${it.formattedTime}"
                    }
                }

                val fullOutput = "${summary.speechSummaryEn}\n\n$formattedList\n\n• Spam Filtered: ${summary.spamCount} promotional alerts suppressed."
                ToolExecutionResult(
                    success = true,
                    output = fullOutput,
                    actionTag = "SUMMARIZE_MISSED_NOTIFICATIONS",
                    metadata = mapOf(
                        "speechEn" to summary.speechSummaryEn,
                        "speechHi" to summary.speechSummaryHi,
                        "urgentCount" to summary.urgentCount,
                        "totalCount" to summary.totalCount
                    )
                )
            }

            action == "auto_dismiss_low_priority" || action == "clear_spam" || action == "dismiss_spam" -> {
                val count = NotificationTriageManager.autoDismissLowPriority()
                val msg = if (count > 0) {
                    "Dismissed $count promotional notifications from status bar."
                } else {
                    "No promotional spam notifications active in notification shade."
                }
                ToolExecutionResult(true, msg, actionTag = "DISMISS_SPAM_NOTIFICATIONS")
            }

            action == "check_urgent" || action == "get_unread" -> {
                val list = NotificationTriageManager.incomingNotifications.value
                val urgent = list.filter { it.isUrgent }
                val output = if (urgent.isEmpty()) {
                    "No urgent alerts at this moment."
                } else {
                    "🚨 ${urgent.size} Urgent Notification(s):\n" +
                            urgent.joinToString("\n") { "• ${it.sender} (${it.appName}): \"${it.text}\"" }
                }
                ToolExecutionResult(true, output, actionTag = "CHECK_URGENT_NOTIFICATIONS")
            }

            else -> ToolExecutionResult(false, "Unknown notification triage action: $action")
        }
    }
}
