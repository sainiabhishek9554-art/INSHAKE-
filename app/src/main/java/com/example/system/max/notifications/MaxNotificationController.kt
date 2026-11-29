package com.example.system.max.notifications

import android.content.Context
import android.util.Log
import com.example.system.IncomingNotificationItem
import com.example.system.InshakeNotificationListenerService
import com.example.system.MaxActiveNotification
import com.example.system.NotificationPriority
import com.example.system.NotificationTriageManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * Result of summarizing missed or current notifications.
 */
data class MaxNotificationSummaryResult(
    val totalCount: Int,
    val urgentCount: Int,
    val spamCount: Int,
    val normalCount: Int,
    val speechSummary: String,
    val detailedSummary: String,
    val topSenders: List<String>,
    val notificationsJson: JSONArray
)

/**
 * Result of replying to a notification via RemoteInput.
 */
data class MaxNotificationReplyResult(
    val success: Boolean,
    val appName: String,
    val recipient: String,
    val replyText: String,
    val message: String,
    val speechResponse: String
)

/**
 * MaxNotificationController: Central controller for notification queries,
 * intelligent triaging, spam auto-clearing, and direct RemoteInput message replying.
 */
object MaxNotificationController {
    private const val TAG = "MaxNotifController"

    /**
     * Reads and filters active or recent notifications based on app, sender, or priority.
     */
    fun readNotifications(
        appName: String? = null,
        sender: String? = null,
        priority: String? = null,
        limit: Int = 10
    ): List<IncomingNotificationItem> {
        val list = NotificationTriageManager.incomingNotifications.value
        return list.filter { item ->
            val matchApp = appName.isNullOrBlank() || item.appName.contains(appName, ignoreCase = true) || item.packageName.contains(appName, ignoreCase = true)
            val matchSender = sender.isNullOrBlank() || item.sender.contains(sender, ignoreCase = true) || item.title.contains(sender, ignoreCase = true)
            val matchPriority = priority.isNullOrBlank() || item.priority.equals(priority, ignoreCase = true)
            matchApp && matchSender && matchPriority
        }.take(limit)
    }

    /**
     * Returns structured executive summary of recent notifications.
     */
    fun summarizeNotifications(periodHours: Int = 4, language: String = "en"): MaxNotificationSummaryResult {
        val summary = NotificationTriageManager.summarizeMissedNotifications(periodHours)
        val notifications = NotificationTriageManager.incomingNotifications.value
        val cutoff = System.currentTimeMillis() - (periodHours * 3600 * 1000L)
        val recentItems = notifications.filter { it.timestamp >= cutoff }

        val isHindi = language.startsWith("hi", ignoreCase = true)
        val speech = if (isHindi) summary.speechSummaryHi else summary.speechSummaryEn

        val jsonArray = JSONArray()
        for (item in summary.importantItems) {
            val obj = JSONObject().apply {
                put("app", item.appName)
                put("sender", item.sender)
                put("title", item.title)
                put("text", item.text)
                put("time", item.formattedTime)
                put("priority", item.priority)
                put("isUrgent", item.isUrgent)
            }
            jsonArray.put(obj)
        }

        val topSenders = summary.importantItems.map { it.sender }.distinct()
        val details = buildString {
            append("### 📩 Notification Summary (Past ${periodHours}h)\n")
            append("- **Total Received:** ${summary.totalCount}\n")
            append("- **🚨 Urgent Alerts:** ${summary.urgentCount}\n")
            append("- **📢 Spam Blocked/Flagged:** ${summary.spamCount}\n\n")
            if (summary.importantItems.isNotEmpty()) {
                append("**Important Messages:**\n")
                for (item in summary.importantItems) {
                    val priorityTag = if (item.isUrgent) "🚨 [URGENT]" else "📩"
                    append("- $priorityTag **${item.appName}** (${item.sender}): \"${item.text}\" _(${item.formattedTime})_\n")
                }
            } else {
                append("_No urgent or priority messages received._\n")
            }
        }

        return MaxNotificationSummaryResult(
            totalCount = summary.totalCount,
            urgentCount = summary.urgentCount,
            spamCount = summary.spamCount,
            normalCount = summary.totalCount - summary.urgentCount - summary.spamCount,
            speechSummary = speech,
            detailedSummary = details,
            topSenders = topSenders,
            notificationsJson = jsonArray
        )
    }

    /**
     * Sends a direct reply to a notification using Android RemoteInput without opening the app.
     */
    fun replyToNotification(
        target: String,
        replyMessage: String,
        context: Context
    ): MaxNotificationReplyResult {
        if (replyMessage.isBlank()) {
            return MaxNotificationReplyResult(
                success = false,
                appName = "",
                recipient = target,
                replyText = "",
                message = "Reply message cannot be empty.",
                speechResponse = "Please provide the message you want to reply with."
            )
        }

        // 1. First search by exact notification key if provided
        var success = InshakeNotificationListenerService.sendDirectReply(target, replyMessage, context)
        var matchedApp = ""
        var matchedSender = target

        if (!success) {
            // 2. Search by sender or app name query in active cache
            val active = InshakeNotificationListenerService.activeNotificationCache.values
                .filter { it.replyAction != null }
                .sortedByDescending { it.timestamp }
                .firstOrNull {
                    it.sender.contains(target, ignoreCase = true) ||
                    it.appName.contains(target, ignoreCase = true) ||
                    it.title.contains(target, ignoreCase = true)
                }

            if (active != null) {
                matchedApp = active.appName
                matchedSender = active.sender
                success = InshakeNotificationListenerService.sendDirectReply(active.key, replyMessage, context)
            } else {
                // 3. Fallback search by generic query
                success = InshakeNotificationListenerService.sendDirectReplyByQuery(target, replyMessage, context)
            }
        }

        return if (success) {
            val appLabel = if (matchedApp.isNotBlank()) " on $matchedApp" else ""
            MaxNotificationReplyResult(
                success = true,
                appName = matchedApp,
                recipient = matchedSender,
                replyText = replyMessage,
                message = "✅ Replied to **$matchedSender**$appLabel: \"$replyMessage\"",
                speechResponse = "Replied to $matchedSender: $replyMessage."
            )
        } else {
            MaxNotificationReplyResult(
                success = false,
                appName = matchedApp,
                recipient = matchedSender,
                replyText = replyMessage,
                message = "⚠️ Could not reply to \"$target\". No active reply action or notification found.",
                speechResponse = "Could not send reply to $target. The notification might have already been dismissed."
            )
        }
    }

    /**
     * Dismisses promotional/spam notifications automatically.
     */
    fun autoDismissSpam(): Int {
        return NotificationTriageManager.autoDismissLowPriority()
    }

    /**
     * Dismisses a specific notification by key.
     */
    fun dismissNotification(key: String): Boolean {
        return InshakeNotificationListenerService.cancelNotificationByKey(key)
    }

    /**
     * Returns count of active notifications.
     */
    fun getActiveNotificationsCount(): Int {
        return InshakeNotificationListenerService.activeNotificationCache.size
    }
}
