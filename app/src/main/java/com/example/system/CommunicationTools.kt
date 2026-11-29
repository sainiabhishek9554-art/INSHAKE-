package com.example.system

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import java.net.URLEncoder

/**
 * Helper object for resolving phone contacts from Android Contacts Provider.
 */
object ContactResolverHelper {

    fun resolveContact(context: Context, nameOrNumber: String): Pair<String, String> {
        val query = nameOrNumber.trim()
            .removePrefix("call to ")
            .removePrefix("call ")
            .removePrefix("dial ")
            .removePrefix("to ")
            .replace(" ko", "")
            .replace("ko", "")
            .trim()

        if (query.isBlank()) return Pair("Unknown", "")

        // If it looks like a direct phone number (e.g. +919876543210, 9876543210, 100, 112, 101, 102)
        if (query.matches(Regex("^[+0-9\\-\\s()]{3,}$"))) {
            val cleaned = query.replace(Regex("[^0-9+]"), "")
            return Pair(query, cleaned)
        }

        // Check READ_CONTACTS permission
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return Pair(query, query)
        }

        return try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )

            var bestName = query
            var bestNumber = ""

            // 1. Try exact or prefix match first
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$query%")

            context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor: Cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    if (nameIndex >= 0 && numberIndex >= 0) {
                        bestName = cursor.getString(nameIndex) ?: query
                        bestNumber = cursor.getString(numberIndex) ?: ""
                    }
                }
            }

            // 2. Try word-by-word token match if nothing found (e.g. searching "abhishek" for "Abhishek Saini")
            if (bestNumber.isBlank()) {
                val tokens = query.split(Regex("\\s+")).filter { it.length >= 3 }
                for (token in tokens) {
                    val tokenSelection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
                    val tokenArgs = arrayOf("%$token%")
                    context.contentResolver.query(uri, projection, tokenSelection, tokenArgs, null)?.use { cursor: Cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (nameIndex >= 0 && numberIndex >= 0) {
                                bestName = cursor.getString(nameIndex) ?: query
                                bestNumber = cursor.getString(numberIndex) ?: ""
                                return@use
                            }
                        }
                    }
                    if (bestNumber.isNotBlank()) break
                }
            }

            // 3. Common Hindi/Family alias resolution
            if (bestNumber.isBlank()) {
                val alias = when (query.lowercase()) {
                    "mom", "mummy", "maa", "mataji" -> "mother"
                    "dad", "papa", "pitaji", "bapu" -> "father"
                    "bhai", "bro" -> "brother"
                    "behen", "didi" -> "sister"
                    else -> null
                }
                if (alias != null) {
                    val aliasArgs = arrayOf("%$alias%")
                    context.contentResolver.query(uri, projection, selection, aliasArgs, null)?.use { cursor: Cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (nameIndex >= 0 && numberIndex >= 0) {
                                bestName = cursor.getString(nameIndex) ?: query
                                bestNumber = cursor.getString(numberIndex) ?: ""
                            }
                        }
                    }
                }
            }

            Pair(bestName, bestNumber.replace(Regex("[^0-9+]"), ""))
        } catch (e: Exception) {
            Log.e("ContactResolver", "Error querying contacts: ${e.message}")
            Pair(query, query)
        }
    }
}

/**
 * CallContactTool: Resolves contacts and executes direct phone calling or pre-filled dialer.
 */
class CallContactTool(private val context: Context) : AgentTool {
    override val name: String = "call_contact"
    override val description: String =
        "Resolves a contact name or phone number and directly places the phone call or opens the dialer."
    override val parameterSchema: String =
        """{"name_or_number": "String", "direct_call": "Boolean (default: true)"}"""

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val target = parameters["name_or_number"] as? String ?: parameters["contact"] as? String ?: ""
        // Default to true for voice commands
        val directCall = (parameters["direct_call"] as? Boolean) ?: true

        if (target.isBlank()) {
            return ToolExecutionResult(false, "Please specify a contact name or phone number to call.")
        }

        val (displayName, phoneNumber) = ContactResolverHelper.resolveContact(context, target)
        val validNumber = if (phoneNumber.isNotBlank() && phoneNumber.any { it.isDigit() }) phoneNumber else target.filter { it.isDigit() || it == '+' }

        return try {
            val phoneUri = if (validNumber.isNotBlank()) {
                Uri.parse("tel:$validNumber")
            } else {
                Uri.parse("tel:")
            }

            val hasCallPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

            if (directCall && hasCallPerm && validNumber.isNotBlank()) {
                val callIntent = Intent(Intent.ACTION_CALL, phoneUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(callIntent)
                BackgroundActivityLogManager.logActivity(
                    title = "📞 Direct Call Placed",
                    description = "Calling $displayName ($validNumber)",
                    category = "CALL",
                    appSource = "Phone"
                )
                ToolExecutionResult(
                    success = true,
                    output = "Calling $displayName ($validNumber)...",
                    actionTag = "ACTION_CALL",
                    metadata = mapOf("contact" to displayName, "number" to validNumber)
                )
            } else {
                val dialIntent = Intent(Intent.ACTION_DIAL, phoneUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(dialIntent)
                BackgroundActivityLogManager.logActivity(
                    title = "📞 Dialer Opened",
                    description = "Prepared call for $displayName ($validNumber)",
                    category = "CALL",
                    appSource = "Dialer"
                )
                ToolExecutionResult(
                    success = true,
                    output = "Dialer opened for $displayName ($validNumber).",
                    actionTag = "ACTION_DIAL",
                    metadata = mapOf("contact" to displayName, "number" to validNumber)
                )
            }
        } catch (e: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallbackIntent)
                ToolExecutionResult(true, "Opening dialer for $displayName.")
            } catch (e2: Exception) {
                ToolExecutionResult(false, "Failed to place call: ${e.message}")
            }
        }
    }
}

/**
 * SendMessageTool: Handles message dispatch via SMS, WhatsApp, and Telegram with pre-filled written text.
 */
class SendMessageTool(private val context: Context) : AgentTool {
    override val name: String = "send_message"
    override val description: String =
        "Prepares and sends a message to a contact via SMS or WhatsApp with pre-filled content."
    override val parameterSchema: String =
        """{"app": "String ('sms' | 'whatsapp' | 'telegram')", "contact": "String (name or number)", "text": "String"}"""

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val app = (parameters["app"] as? String ?: "whatsapp").lowercase().trim()
        val contactQuery = parameters["contact"] as? String ?: ""
        val messageText = parameters["text"] as? String ?: parameters["message"] as? String ?: ""

        if (messageText.isBlank()) {
            return ToolExecutionResult(false, "Message text cannot be empty.")
        }

        val (displayName, phoneNumber) = if (contactQuery.isNotBlank()) {
            ContactResolverHelper.resolveContact(context, contactQuery)
        } else {
            Pair("Recipient", "")
        }
        val cleanedNumber = phoneNumber.replace(Regex("[^0-9+]"), "")

        return when (app) {
            "sms", "messages", "message", "text" -> {
                try {
                    val smsUri = if (cleanedNumber.isNotBlank()) Uri.parse("smsto:$cleanedNumber") else Uri.parse("smsto:")
                    val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                        putExtra("sms_body", messageText)
                        putExtra(Intent.EXTRA_TEXT, messageText)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(smsIntent)
                    BackgroundActivityLogManager.logActivity(
                        title = "💬 SMS Prepared",
                        description = "To $displayName: \"$messageText\"",
                        category = "MESSAGE",
                        appSource = "SMS"
                    )
                    ToolExecutionResult(
                        success = true,
                        output = "SMS draft ready for $displayName: \"$messageText\". Tap send to dispatch.",
                        actionTag = "SEND_SMS",
                        metadata = mapOf("app" to "SMS", "contact" to displayName, "number" to cleanedNumber, "text" to messageText)
                    )
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open SMS app: ${e.message}")
                }
            }

            "whatsapp", "wa" -> {
                try {
                    val encodedText = URLEncoder.encode(messageText, "UTF-8")
                    val waUri = if (cleanedNumber.isNotBlank() && cleanedNumber.any { it.isDigit() }) {
                        val numForWa = if (cleanedNumber.startsWith("+")) cleanedNumber.substring(1) else cleanedNumber
                        Uri.parse("https://wa.me/$numForWa?text=$encodedText")
                    } else {
                        Uri.parse("https://wa.me/?text=$encodedText")
                    }

                    val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                        setPackage("com.whatsapp")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }

                    try {
                        context.startActivity(waIntent)
                    } catch (eWa: Exception) {
                        // Try WhatsApp Business or generic intent
                        val genericIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        context.startActivity(genericIntent)
                    }

                    BackgroundActivityLogManager.logActivity(
                        title = "🟢 WhatsApp Prepared",
                        description = "To $displayName: \"$messageText\"",
                        category = "MESSAGE",
                        appSource = "WhatsApp"
                    )

                    ToolExecutionResult(
                        success = true,
                        output = "WhatsApp opened for $displayName with message: \"$messageText\".",
                        actionTag = "SEND_WHATSAPP",
                        metadata = mapOf("app" to "WhatsApp", "contact" to displayName, "number" to cleanedNumber, "text" to messageText)
                    )
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open WhatsApp: ${e.message}")
                }
            }

            "telegram", "tg" -> {
                try {
                    val encodedText = URLEncoder.encode(messageText, "UTF-8")
                    val tgUri = Uri.parse("tg://msg?text=$encodedText")
                    val tgIntent = Intent(Intent.ACTION_VIEW, tgUri).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(tgIntent)
                    ToolExecutionResult(true, "Telegram opened with message draft.")
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open Telegram: ${e.message}")
                }
            }

            "instagram", "insta", "ig" -> {
                try {
                    val encodedText = URLEncoder.encode(messageText, "UTF-8")
                    val targetName = if (displayName.isNotBlank() && displayName != "Recipient") displayName else contactQuery
                    
                    val instaIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, messageText)
                        setPackage("com.instagram.android")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }

                    try {
                        context.startActivity(instaIntent)
                    } catch (_: Exception) {
                        val instaDirectUri = Uri.parse("https://instagram.com/direct/inbox/")
                        val webIntent = Intent(Intent.ACTION_VIEW, instaDirectUri).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        context.startActivity(webIntent)
                    }

                    BackgroundActivityLogManager.logActivity(
                        title = "📸 Instagram Prepared",
                        description = "To $targetName: \"$messageText\"",
                        category = "MESSAGE",
                        appSource = "Instagram"
                    )

                    ToolExecutionResult(
                        success = true,
                        output = "Instagram opened for $targetName with message: \"$messageText\".",
                        actionTag = "SEND_INSTAGRAM",
                        metadata = mapOf("app" to "Instagram", "contact" to targetName, "text" to messageText)
                    )
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open Instagram: ${e.message}")
                }
            }

            else -> ToolExecutionResult(false, "Unsupported messaging app '$app'. Please choose SMS, WhatsApp, or Instagram.")
        }
    }
}

/**
 * WebSearchTool: Launches Google / default browser web search.
 */
class WebSearchTool(private val context: Context) : AgentTool {
    override val name: String = "web_search"
    override val description: String = "Performs a live web search using Android Web Search Intent or Chrome browser."
    override val parameterSchema: String = """{"query": "String"}"""

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val query = parameters["query"] as? String ?: ""
        if (query.isBlank()) {
            return ToolExecutionResult(false, "Search query cannot be empty.")
        }

        return try {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, query)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)

            BackgroundActivityLogManager.logActivity(
                title = "🌐 Web Search",
                description = "Searched: \"$query\"",
                category = "SYSTEM",
                appSource = "Browser"
            )

            ToolExecutionResult(
                success = true,
                output = "Web search opened for: '$query'",
                actionTag = "WEB_SEARCH",
                metadata = mapOf("query" to query)
            )
        } catch (e: Exception) {
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${URLEncoder.encode(query, "UTF-8")}")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(browserIntent)
                ToolExecutionResult(true, "Browser search opened for: '$query'")
            } catch (e2: Exception) {
                ToolExecutionResult(false, "Failed to launch search: ${e2.message}")
            }
        }
    }
}

/**
 * PhoneSettingsControlTool: Manages alarms, apps, WiFi, Bluetooth, and settings screens.
 */
class PhoneSettingsControlTool(private val context: Context) : AgentTool {
    override val name: String = "control_phone_setting"
    override val description: String =
        "Controls phone settings, launches installed apps, toggles WiFi/Bluetooth panels, and opens device settings."
    override val parameterSchema: String =
        """{"action": "String ('open_app' | 'open_setting' | 'set_alarm' | 'toggle_wifi' | 'toggle_bluetooth')", "target": "String"}"""

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val action = (parameters["action"] as? String ?: "").lowercase().trim()
        val target = (parameters["target"] as? String ?: "").trim()

        return when (action) {
            "open_app" -> {
                val phoneController = PhoneSystemController(context)
                phoneController.launchGenericApp(target)
                ToolExecutionResult(true, "Launching application '$target'...", actionTag = "OPEN_APP")
            }

            "open_setting" -> {
                val intentAction = when (target.lowercase()) {
                    "wifi", "wi-fi", "internet" -> Settings.ACTION_WIFI_SETTINGS
                    "bluetooth", "bt" -> Settings.ACTION_BLUETOOTH_SETTINGS
                    "display", "screen", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS
                    "sound", "volume", "audio" -> Settings.ACTION_SOUND_SETTINGS
                    "battery", "power" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                    "apps", "applications" -> Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS
                    "security", "privacy" -> Settings.ACTION_SECURITY_SETTINGS
                    "location", "gps" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
                    "notifications", "notification" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                    "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
                    else -> Settings.ACTION_SETTINGS
                }
                try {
                    val intent = Intent(intentAction).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                    context.startActivity(intent)
                    ToolExecutionResult(true, "Opened $target settings.", actionTag = "OPEN_SETTING")
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open $target settings: ${e.message}")
                }
            }

            "toggle_wifi" -> {
                try {
                    val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                    context.startActivity(intent)
                    ToolExecutionResult(true, "Opened Wi-Fi settings control.", actionTag = "TOGGLE_WIFI")
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open Wi-Fi settings.")
                }
            }

            "toggle_bluetooth" -> {
                try {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                    context.startActivity(intent)
                    ToolExecutionResult(true, "Opened Bluetooth settings control.", actionTag = "TOGGLE_BLUETOOTH")
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to open Bluetooth settings.")
                }
            }

            "set_alarm" -> {
                try {
                    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_MESSAGE, if (target.isNotBlank()) target else "INSHAKE Alarm")
                        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    ToolExecutionResult(true, "Alarm setup opened.", actionTag = "SET_ALARM")
                } catch (e: Exception) {
                    ToolExecutionResult(false, "Failed to launch alarm clock: ${e.message}")
                }
            }

            else -> ToolExecutionResult(false, "Unknown phone control action: $action")
        }
    }
}
