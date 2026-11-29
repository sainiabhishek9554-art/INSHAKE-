package com.example.system.max.notifications

import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: read_notifications
 * Reads active and recent notifications from messaging & system apps.
 */
class MaxReadNotificationsTool : MaxTool {
    override val name: String = "read_notifications"
    override val description: String = "Read recent notifications with optional filtering by app, sender, or priority (URGENT, NORMAL, PROMOTIONAL_SPAM)."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("app_name", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional filter by application name (e.g., 'WhatsApp', 'Instagram', 'Telegram', 'Messages')")
                    })
                    put("sender", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional filter by sender name or notification title (e.g. 'Rahul', 'Mom')")
                    })
                    put("priority", JSONObject().apply {
                        put("type", "string")
                        put("enum", JSONArray(listOf("URGENT", "NORMAL", "PROMOTIONAL_SPAM")))
                        put("description", "Optional filter by priority level")
                    })
                    put("limit", JSONObject().apply {
                        put("type", "integer")
                        put("description", "Maximum number of notifications to return (default 5)")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val appName = parameters["app_name"] as? String
        val sender = parameters["sender"] as? String
        val priority = parameters["priority"] as? String
        val limit = (parameters["limit"] as? Number)?.toInt() ?: 5

        val items = MaxNotificationController.readNotifications(
            appName = appName,
            sender = sender,
            priority = priority,
            limit = limit
        )

        if (items.isEmpty()) {
            val emptyMsg = if (context.languageCode.startsWith("hi")) {
                "Koi notification nahi mila."
            } else {
                "No matching notifications found."
            }
            return MaxToolResult(
                success = true,
                output = "📭 No notifications matching criteria.",
                speechResponse = emptyMsg,
                actionTag = "READ_NOTIFICATIONS"
            )
        }

        val speech = if (context.languageCode.startsWith("hi")) {
            val first = items.first()
            "${items.size} notification mile hain. Sabse naya message ${first.sender} (${first.appName}) se hai: \"${first.text}\""
        } else {
            val first = items.first()
            "You have ${items.size} recent notifications. Latest from ${first.sender} on ${first.appName}: \"${first.text}\""
        }

        val output = buildString {
            append("### 📩 Notifications (${items.size})\n")
            for (item in items) {
                val tag = if (item.isUrgent) "🚨 [URGENT]" else "•"
                append("$tag **${item.appName}** - **${item.sender}**: \"${item.text}\" _(${item.formattedTime})_\n")
            }
        }

        return MaxToolResult(
            success = true,
            output = output,
            speechResponse = speech,
            actionTag = "READ_NOTIFICATIONS",
            data = mapOf("count" to items.size)
        )
    }
}

/**
 * Tool: summarize_notifications
 * Generates an executive summary of missed notifications from recent hours.
 */
class MaxSummarizeNotificationsTool : MaxTool {
    override val name: String = "summarize_notifications"
    override val description: String = "Generates an AI executive spoken summary of missed notifications and urgent alerts from the past N hours."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("period_hours", JSONObject().apply {
                        put("type", "integer")
                        put("description", "Number of hours in the past to summarize (default 4)")
                    })
                    put("language", JSONObject().apply {
                        put("type", "string")
                        put("enum", JSONArray(listOf("en", "hi")))
                        put("description", "Spoken summary language ('en' for English, 'hi' for Hindi)")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val period = (parameters["period_hours"] as? Number)?.toInt() ?: 4
        val lang = (parameters["language"] as? String) ?: context.languageCode
        val result = MaxNotificationController.summarizeNotifications(period, lang)

        return MaxToolResult(
            success = true,
            output = result.detailedSummary,
            speechResponse = result.speechSummary,
            actionTag = "SUMMARIZE_NOTIFICATIONS",
            data = mapOf(
                "total" to result.totalCount,
                "urgent" to result.urgentCount,
                "spam" to result.spamCount
            )
        )
    }
}

/**
 * Tool: reply_to_notification
 * Replies to a messaging notification using RemoteInput directly without opening the app.
 */
class MaxReplyNotificationTool : MaxTool {
    override val name: String = "reply_to_notification"
    override val description: String = "Reply directly to incoming WhatsApp, Telegram, Google Messages, or SMS notifications using official Android RemoteInput without launching the app."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("target", "message")))
                put("properties", JSONObject().apply {
                    put("target", JSONObject().apply {
                        put("type", "string")
                        put("description", "Sender name, app name (e.g., 'WhatsApp', 'Rahul', 'Telegram'), or notification key to reply to")
                    })
                    put("message", JSONObject().apply {
                        put("type", "string")
                        put("description", "The text message to send as reply")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val target = parameters["target"] as? String ?: ""
        val message = parameters["message"] as? String ?: ""

        if (target.isBlank() || message.isBlank()) {
            return MaxToolResult(
                success = false,
                output = "⚠️ Missing required parameters: 'target' and 'message' are required.",
                speechResponse = "Please specify who you want to reply to and the message.",
                actionTag = "REPLY_NOTIFICATION_ERROR"
            )
        }

        val result = MaxNotificationController.replyToNotification(target, message, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "REPLY_NOTIFICATION",
            data = mapOf("recipient" to result.recipient, "appName" to result.appName)
        )
    }
}

/**
 * Tool: dismiss_spam_notifications
 * Auto-dismisses promotional and spam notifications.
 */
class MaxDismissSpamNotificationsTool : MaxTool {
    override val name: String = "dismiss_spam_notifications"
    override val description: String = "Automatically dismisses promotional and spam notifications from the notification shade."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject())
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val count = MaxNotificationController.autoDismissSpam()
        val speech = if (context.languageCode.startsWith("hi")) {
            if (count > 0) "$count spam notifications hata diye gaye hain." else "Koi naya spam notification nahi mila."
        } else {
            if (count > 0) "Dismissed $count promotional spam notifications." else "No promotional spam notifications found to dismiss."
        }

        return MaxToolResult(
            success = true,
            output = "🧹 Dismissed **$count** promotional/spam notifications.",
            speechResponse = speech,
            actionTag = "DISMISS_SPAM",
            data = mapOf("dismissed_count" to count)
        )
    }
}
