package com.example.system

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * Data structure storing an active notification and its reply-capable action.
 */
data class MaxActiveNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val sender: String,
    val title: String,
    val text: String,
    val subText: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val replyAction: Notification.Action? = null,
    val remoteInput: RemoteInput? = null,
    val rawNotification: Notification? = null
)

/**
 * InshakeNotificationListenerService: Android notification listener that captures
 * incoming notifications from messaging & social apps (WhatsApp, SMS, Instagram, Telegram)
 * and enables direct background RemoteInput replies without opening the target app.
 */
class InshakeNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "InshakeNotifListener"

        var instance: InshakeNotificationListenerService? = null
            private set

        // In-memory cache of active notifications mapped by key
        val activeNotificationCache = ConcurrentHashMap<String, MaxActiveNotification>()

        /**
         * Cancels a notification by its notification key.
         */
        fun cancelNotificationByKey(key: String): Boolean {
            return try {
                instance?.cancelNotification(key)
                activeNotificationCache.remove(key)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel notification: ${e.message}")
                false
            }
        }

        /**
         * Sends a direct background reply to a notification using Android RemoteInput.
         * Works for WhatsApp, Telegram, Google Messages, Signal, etc. without launching the app!
         */
        fun sendDirectReply(key: String, replyText: String, context: Context): Boolean {
            val item = activeNotificationCache[key]
            if (item == null) {
                Log.w(TAG, "Notification with key $key not found in cache")
                return false
            }

            val action = item.replyAction
            val remoteInput = item.remoteInput
            if (action == null || action.actionIntent == null) {
                Log.w(TAG, "No reply action available for notification: $key")
                return false
            }

            return try {
                val intent = Intent()
                val bundle = Bundle()

                if (remoteInput != null) {
                    bundle.putCharSequence(remoteInput.resultKey, replyText)
                    RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, bundle)
                } else {
                    // Fallback to standard quick-response key
                    bundle.putCharSequence("extra_text", replyText)
                    bundle.putCharSequence("android.intent.extra.TEXT", replyText)
                }

                // Send pending intent directly with background flags
                action.actionIntent.send(context, 0, intent)
                Log.i(TAG, "Successfully sent direct background RemoteInput reply to ${item.appName} (${item.sender}): \"$replyText\"")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error sending direct reply via RemoteInput: ${e.message}", e)
                false
            }
        }

        /**
         * Finds the latest notification matching app name or sender and sends a direct reply.
         */
        fun sendDirectReplyByQuery(query: String, replyText: String, context: Context): Boolean {
            val cleanQuery = query.lowercase().trim()
            val candidate = activeNotificationCache.values
                .filter { it.replyAction != null }
                .sortedByDescending { it.timestamp }
                .firstOrNull {
                    it.appName.lowercase().contains(cleanQuery) ||
                    it.sender.lowercase().contains(cleanQuery) ||
                    it.packageName.lowercase().contains(cleanQuery)
                }

            return if (candidate != null) {
                sendDirectReply(candidate.key, replyText, context)
            } else {
                Log.w(TAG, "No active reply-capable notification found matching query: $query")
                false
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        try {
            val packageName = sbn.packageName ?: return
            val notification = sbn.notification ?: return
            val extras = notification.extras ?: return
            val key = sbn.key ?: sbn.id.toString()

            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: ""
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

            val appName = NotificationTriageManager.getAppNameForPackage(packageName)

            // Extract reply Action and RemoteInput for inline messaging replies
            val (replyAction, remoteInput) = extractReplyAction(notification)

            val activeItem = MaxActiveNotification(
                key = key,
                packageName = packageName,
                appName = appName,
                sender = if (title.isNotBlank()) title else appName,
                title = title,
                text = text,
                subText = subText,
                timestamp = sbn.postTime,
                replyAction = replyAction,
                remoteInput = remoteInput,
                rawNotification = notification
            )

            activeNotificationCache[key] = activeItem

            if (text.isNotBlank() || title.isNotBlank()) {
                NotificationTriageManager.onNotificationReceived(
                    context = applicationContext,
                    packageName = packageName,
                    title = title,
                    text = text,
                    subText = subText,
                    notificationKey = key
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing notification: ${e.message}")
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return
        val key = sbn.key ?: sbn.id.toString()
        activeNotificationCache.remove(key)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        Log.d(TAG, "Notification Listener Service Connected successfully")
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance == this) {
            instance = null
        }
        Log.d(TAG, "Notification Listener Service Disconnected")
    }

    /**
     * Inspects active notifications on connect and loads them into memory cache.
     */
    fun refreshActiveNotifications() {
        try {
            val active = activeNotifications ?: return
            for (sbn in active) {
                onNotificationPosted(sbn)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not refresh active notifications: ${e.message}")
        }
    }

    /**
     * Extracts direct reply action and associated RemoteInput from notification.
     */
    private fun extractReplyAction(notification: Notification): Pair<Notification.Action?, RemoteInput?> {
        val actions = notification.actions ?: return Pair(null, null)

        // 1. Look for an action that has RemoteInput attached
        for (action in actions) {
            val remoteInputs = action.remoteInputs
            if (!remoteInputs.isNullOrEmpty()) {
                val input = remoteInputs.firstOrNull { it.resultKey != null } ?: remoteInputs[0]
                return Pair(action, input)
            }
        }

        // 2. Look for action title keywords like Reply, Jawab, Send
        val replyKeywords = listOf("reply", "respond", "उत्तर दें", "जवाब", "send")
        for (action in actions) {
            val titleStr = action.title?.toString()?.lowercase() ?: ""
            if (replyKeywords.any { titleStr.contains(it) }) {
                val input = action.remoteInputs?.firstOrNull()
                return Pair(action, input)
            }
        }

        return Pair(null, null)
    }
}
