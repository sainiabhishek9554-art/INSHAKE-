package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Priority classification level for notifications.
 */
enum class NotificationPriority {
    URGENT,
    NORMAL,
    PROMOTIONAL_SPAM
}

@JsonClass(generateAdapter = true)
data class IncomingNotificationItem(
    val id: String = System.currentTimeMillis().toString(),
    val packageName: String,
    val appName: String,
    val sender: String,
    val title: String,
    val text: String,
    val subText: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val notificationKey: String = "",
    val priority: String = NotificationPriority.NORMAL.name,
    val isDismissed: Boolean = false
) {
    val formattedTime: String
        get() = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))

    val isUrgent: Boolean
        get() = priority == NotificationPriority.URGENT.name

    val isSpam: Boolean
        get() = priority == NotificationPriority.PROMOTIONAL_SPAM.name
}

@JsonClass(generateAdapter = true)
data class SuggestedReplyCardData(
    val id: String = System.currentTimeMillis().toString(),
    val notificationId: String,
    val appName: String,
    val sender: String,
    val incomingMessage: String,
    val suggestedReply: String,
    val topicCategory: String = "CONVERSATION", // "WORK", "URGENT", "PERSONAL", "DELIVERY", "SOCIAL", "SPAM"
    val timestamp: Long = System.currentTimeMillis(),
    val isDismissed: Boolean = false
) {
    val formattedTime: String
        get() = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))
}

/**
 * Structured summary of missed notifications over a time period.
 */
data class MissedNotificationsSummary(
    val totalCount: Int,
    val urgentCount: Int,
    val spamCount: Int,
    val speechSummaryEn: String,
    val speechSummaryHi: String,
    val importantItems: List<IncomingNotificationItem>
)

/**
 * NotificationTriageManager: Singleton engine that captures notification events,
 * triages priorities (Urgent vs Normal vs Spam), auto-dismisses low priority noise,
 * and generates AI executive summaries.
 */
object NotificationTriageManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _incomingNotifications = MutableStateFlow<List<IncomingNotificationItem>>(emptyList())
    val incomingNotifications: StateFlow<List<IncomingNotificationItem>> = _incomingNotifications.asStateFlow()

    private val _suggestedReplies = MutableStateFlow<List<SuggestedReplyCardData>>(emptyList())
    val suggestedReplies: StateFlow<List<SuggestedReplyCardData>> = _suggestedReplies.asStateFlow()

    // Supported messaging & social app packages
    private val recognizedMessagingPackages = mapOf(
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "com.google.android.apps.messaging" to "Google Messages",
        "com.android.mms" to "SMS Messages",
        "com.samsung.android.messaging" to "Samsung Messages",
        "com.instagram.android" to "Instagram",
        "org.telegram.messenger" to "Telegram",
        "com.facebook.orca" to "Messenger",
        "com.snapchat.android" to "Snapchat",
        "com.google.android.gm" to "Gmail",
        "com.microsoft.office.outlook" to "Outlook",
        "com.slack" to "Slack",
        "com.discord" to "Discord"
    )

    fun isRelevantMessagingApp(packageName: String): Boolean {
        return recognizedMessagingPackages.containsKey(packageName)
    }

    fun getAppNameForPackage(packageName: String): String {
        return recognizedMessagingPackages[packageName] ?: packageName.substringAfterLast('.')
    }

    fun onNotificationReceived(
        context: Context,
        packageName: String,
        title: String,
        text: String,
        subText: String?,
        notificationKey: String = ""
    ) {
        if (!isRelevantMessagingApp(packageName)) return
        if (text.isBlank() && title.isBlank()) return

        val appName = getAppNameForPackage(packageName)
        val sender = if (title.isNotBlank()) title else appName
        val priority = classifyNotificationPriority(title, text, appName)

        val notification = IncomingNotificationItem(
            packageName = packageName,
            appName = appName,
            sender = sender,
            title = title,
            text = text,
            subText = subText,
            notificationKey = notificationKey,
            priority = priority.name
        )

        val updatedList = _incomingNotifications.value.toMutableList()
        updatedList.add(0, notification)

        // Rolling buffer: max 100 items, auto-purging items older than 48 hours
        val cutoff = System.currentTimeMillis() - (48 * 3600 * 1000L)
        _incomingNotifications.value = updatedList.filter { it.timestamp > cutoff }.take(100)

        // Log into Background Activity
        val icon = when (priority) {
            NotificationPriority.URGENT -> "🚨 URGENT Notification"
            NotificationPriority.PROMOTIONAL_SPAM -> "📢 Promo Notification"
            else -> "📩 Incoming Message"
        }
        BackgroundActivityLogManager.logActivity(
            title = "$icon from $sender",
            description = "[$appName] \"$text\"",
            category = "MESSAGE",
            appSource = appName,
            actionPayload = text
        )

        // Auto-dismiss promotional spam if option is enabled
        if (priority == NotificationPriority.PROMOTIONAL_SPAM && notificationKey.isNotBlank()) {
            InshakeNotificationListenerService.cancelNotificationByKey(notificationKey)
        }

        // Generate Suggested Reply
        generateSuggestedReplyDraft(notification)
    }

    /**
     * Classifies notification content into Urgent, Normal, or Promotional Spam.
     */
    fun classifyNotificationPriority(title: String, text: String, appName: String): NotificationPriority {
        val combined = "$title $text $appName".lowercase()

        // 1. Promotional / Spam keywords
        val spamKeywords = listOf(
            "offer", "discount", "cashback", "flat 50%", "sale live", "coupon",
            "free delivery", "win cash", "lottery", "claim your", "deal of the day",
            "festive offer", "loan approved", "credit card limit", "mega sale", "exclusive offer"
        )
        if (spamKeywords.any { combined.contains(it) }) {
            return NotificationPriority.PROMOTIONAL_SPAM
        }

        // 2. Urgent / Time-sensitive keywords
        val urgentKeywords = listOf(
            "urgent", "emergency", "asap", "jaldi", "otp", "verification code",
            "security alert", "bank alert", "debited", "credited", "call me now",
            "ambulance", "doctor", "hospital", "flight", "boarding", "meeting starting"
        )
        if (urgentKeywords.any { combined.contains(it) }) {
            return NotificationPriority.URGENT
        }

        return NotificationPriority.NORMAL
    }

    /**
     * Summarizes missed messages from the last N hours.
     */
    fun summarizeMissedNotifications(periodHours: Int = 4): MissedNotificationsSummary {
        val cutoff = System.currentTimeMillis() - (periodHours * 3600 * 1000L)
        val recent = _incomingNotifications.value.filter { it.timestamp >= cutoff }

        val urgentList = recent.filter { it.isUrgent }
        val normalList = recent.filter { !it.isUrgent && !it.isSpam }
        val spamList = recent.filter { it.isSpam }

        val importantList = (urgentList + normalList).take(5)

        val speechEn = if (importantList.isEmpty()) {
            "While you were away, you had no urgent or critical messages."
        } else {
            val urgentPart = if (urgentList.isNotEmpty()) "${urgentList.size} urgent alert${if (urgentList.size > 1) "s" else ""}" else ""
            val normalPart = if (normalList.isNotEmpty()) "${normalList.size} message${if (normalList.size > 1) "s" else ""}" else ""
            val joinPart = listOf(urgentPart, normalPart).filter { it.isNotBlank() }.joinToString(" and ")
            val topSenders = importantList.take(3).joinToString(", ") { "${it.sender} on ${it.appName}" }
            "You received $joinPart while busy, including updates from $topSenders."
        }

        val speechHi = if (importantList.isEmpty()) {
            "Jab aap busy the tab koi urgent ya zaroori messages nahi aaye."
        } else {
            val topSenders = importantList.take(2).joinToString(" aur ") { "${it.sender} (${it.appName})" }
            "Jab aap busy the, aapke paas ${importantList.size} important messages aaye, mukhya roop se $topSenders se."
        }

        return MissedNotificationsSummary(
            totalCount = recent.size,
            urgentCount = urgentList.size,
            spamCount = spamList.size,
            speechSummaryEn = speechEn,
            speechSummaryHi = speechHi,
            importantItems = importantList
        )
    }

    /**
     * Clears all low-priority/promotional notifications currently active.
     */
    fun autoDismissLowPriority(): Int {
        var count = 0
        val spams = _incomingNotifications.value.filter { it.isSpam && it.notificationKey.isNotBlank() }
        for (spam in spams) {
            if (InshakeNotificationListenerService.cancelNotificationByKey(spam.notificationKey)) {
                count++
            }
        }
        return count
    }

    private fun generateSuggestedReplyDraft(notification: IncomingNotificationItem) {
        scope.launch {
            val text = notification.text.trim()
            val lower = text.lowercase()

            val (topic, draft) = when {
                lower.contains("meeting") || lower.contains("call") || lower.contains("zoom") || lower.contains("google meet") -> {
                    Pair("WORK / MEETING", "Sounds good! I am available. Let me know the time or share the link.")
                }
                lower.contains("urgent") || lower.contains("emergency") || lower.contains("asap") || lower.contains("jaldi") -> {
                    Pair("URGENT", "Got it! Looking into this right away. Will update you in 5 minutes.")
                }
                lower.contains("kahan") || lower.contains("where are you") || lower.contains("location") || lower.contains("reach") -> {
                    Pair("LOCATION / STATUS", "On my way! Should be there in around 15-20 minutes.")
                }
                lower.contains("kab") || lower.contains("when") || lower.contains("free") || lower.contains("time") -> {
                    Pair("SCHEDULING", "Checking my schedule and getting back to you shortly!")
                }
                lower.contains("thanks") || lower.contains("thank you") || lower.contains("dhanyawad") || lower.contains("shukriya") -> {
                    Pair("SOCIAL", "You're very welcome! Glad I could help.")
                }
                lower.contains("otp") || lower.contains("code") || lower.contains("verification") -> {
                    Pair("SECURITY", "") // Do not suggest reply for OTPs
                }
                lower.contains("offer") || lower.contains("win") || lower.contains("discount") || lower.contains("lottery") -> {
                    Pair("PROMO / SPAM", "")
                }
                else -> {
                    Pair("CONVERSATION", "Received! I will check and reply shortly.")
                }
            }

            if (draft.isNotBlank()) {
                val replyCard = SuggestedReplyCardData(
                    notificationId = notification.id,
                    appName = notification.appName,
                    sender = notification.sender,
                    incomingMessage = notification.text,
                    suggestedReply = draft,
                    topicCategory = topic
                )
                val currentCards = _suggestedReplies.value.toMutableList()
                currentCards.add(0, replyCard)
                _suggestedReplies.value = currentCards.take(20)
            }
        }
    }

    fun dismissSuggestedReply(id: String) {
        _suggestedReplies.value = _suggestedReplies.value.filter { it.id != id }
    }

    fun clearAll() {
        _incomingNotifications.value = emptyList()
        _suggestedReplies.value = emptyList()
    }
}
