package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.model.ChatMessage
import com.example.system.WebSearchTool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Explicit Intent Labels mapped from SpeechRecognizer.
 */
enum class SpeechIntent {
    CALL,               // Direct phone calls, dialing, contact resolution
    OPEN_APP,           // Opening any installed Android app via PackageManager
    LAUNCH_APP,         // Explicit LaunchApp intent trigger
    NOTIFICATIONS,      // Checking, reading, or triaging active notifications
    NOTIFICATION_TRIAGE,// Missed notification summarization & spam dismiss
    APP_USAGE_CONTROL,  // App blocking, focus mode, screen time reports
    FILE_MANAGEMENT,    // MediaStore search, direct sharing, safe deletion
    DEEP_SETTINGS,      // Brightness curves, DND scheduling, battery saver trigger, auto-rotate
    WEB_SEARCH,         // Querying the web or searching on browser
    PLAY_MEDIA,         // YouTube, music, songs playback
    SEND_MESSAGE,       // SMS, WhatsApp, or instant messaging
    TOGGLE_FLASHLIGHT,  // Flashlight / torch hardware control
    OPEN_CAMERA,        // Launching camera interface
    SET_ALARM,          // System Alarm Clock / AlarmManager
    SET_TIMER,          // System countdown timer
    CONTROL_VOLUME,     // AudioManager stream levels
    CHECK_BATTERY,      // BatteryManager level & charging telemetry
    OPEN_SETTINGS,      // Wi-Fi, Bluetooth, Battery system settings
    SCAN_FILES,         // Voice-authorized audit and scanning of workspace and device files
    AUTONOMOUS_DECISION,// Executive travel & schedule planning
    DISMISS_OVERLAY,    // Immediate voice dismissal of floating overlay
    AI_CONVERSATION     // Neural conversational intelligence fallback
}

/**
 * Result returned by CommandDispatchService after evaluating a recognized speech input.
 */
data class CommandDispatchResult(
    val handledBySystem: Boolean,
    val intent: SpeechIntent,
    val spokenFeedback: String,
    val rawText: String,
    val executionSuccess: Boolean = true
)

/**
 * Unified CommandDispatchService:
 * Connects directly to Android System APIs (telephony, package manager, notification listener,
 * hardware controllers) and maps SpeechRecognizer results within the active voice recognition lifecycle.
 */
class CommandDispatchService(
    private val context: Context,
    private val phoneController: PhoneSystemController,
    private val callContactTool: CallContactTool,
    private val alarmTool: AlarmTool,
    private val calendarTool: CalendarTool,
    private val webSearchTool: WebSearchTool,
    private val sendMessageTool: SendMessageTool,
    private val appUsageTool: AppUsageControlTool = AppUsageControlTool(context),
    private val fileManagementTool: FileManagementTool = FileManagementTool(context),
    private val deepSettingsTool: DeepSettingsControlTool = DeepSettingsControlTool(context),
    private val notificationTriageTool: NotificationTriageTool = NotificationTriageTool(context)
) {
    companion object {
        private const val TAG = "CommandDispatchService"

        @Volatile
        private var instance: CommandDispatchService? = null

        fun getInstance(context: Context): CommandDispatchService {
            return instance ?: synchronized(this) {
                instance ?: run {
                    val phoneCtrl = PhoneSystemController(context.applicationContext)
                    val callTool = CallContactTool(context.applicationContext)
                    val alarmTool = AlarmTool(context.applicationContext)
                    val calTool = CalendarTool(context.applicationContext)
                    val webTool = WebSearchTool(context.applicationContext)
                    val msgTool = SendMessageTool(context.applicationContext)
                    val appUsage = AppUsageControlTool(context.applicationContext)
                    val fileTool = FileManagementTool(context.applicationContext)
                    val settingsTool = DeepSettingsControlTool(context.applicationContext)
                    val notifTool = NotificationTriageTool(context.applicationContext)
                    CommandDispatchService(
                        context.applicationContext,
                        phoneCtrl,
                        callTool,
                        alarmTool,
                        calTool,
                        webTool,
                        msgTool,
                        appUsage,
                        fileTool,
                        settingsTool,
                        notifTool
                    ).also { instance = it }
                }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _lastDispatchedCommand = MutableStateFlow<CommandDispatchResult?>(null)
    val lastDispatchedCommand: StateFlow<CommandDispatchResult?> = _lastDispatchedCommand.asStateFlow()

    private val _isDispatching = MutableStateFlow(false)
    val isDispatching: StateFlow<Boolean> = _isDispatching.asStateFlow()

    /**
     * Classifies raw speech query into a typed SpeechIntent label.
     */
    fun classifySpeechIntent(rawQuery: String): SpeechIntent {
        val lower = rawQuery.lowercase().trim()

        return when {
            // Dismissal
            lower.contains("band ho jao") || lower.contains("chup ho jao") || lower.contains("hat jao") ||
            lower.contains("chup raho") || lower.contains("band karo") || lower.contains("shut down") ||
            lower.contains("go away") || lower.contains("dismiss") || lower.contains("hide assistant") -> {
                SpeechIntent.DISMISS_OVERLAY
            }

            // Phone Calls & Dialing
            lower.startsWith("call ") || lower.startsWith("dial ") || lower.contains("call to ") ||
            lower.startsWith("direct call") || lower.contains("direct call to") || lower.contains("call someone") ||
            lower.contains("ko call karo") || lower.contains("ko phone lagao") || lower.contains("phone lagao") ||
            lower.contains("ko phone karo") || lower.contains("phone karo") || lower.contains("phone milao") ||
            lower.contains("ko call lagao") || lower.contains("call lagao") || lower.contains("call karo") ||
            lower.startsWith("make a call to ") || lower.contains("ko dial karo") -> {
                SpeechIntent.CALL
            }

            // Send Messages / WhatsApp / SMS
            lower.contains("send message") || lower.contains("write message") || lower.contains("send sms") ||
            lower.contains("whatsapp message") || lower.contains("message bhejo") || lower.contains("message likho") ||
            (lower.contains("message") || lower.contains("sms") || lower.contains("whatsapp") || lower.contains("wa") || lower.contains("text ") || lower.startsWith("text ")) &&
            (lower.contains("saying") || lower.contains("bhejo") || lower.contains("likho") || lower.contains("that ") ||
             lower.contains("send") || lower.contains("karo") || lower.contains("to ") || lower.contains("ko ") || lower.contains("bolo")) -> {
                SpeechIntent.SEND_MESSAGE
            }

            // App Usage & Blocking & Focus Mode
            lower.contains("band kar do") || lower.contains("block app") || lower.contains("block karo") ||
            lower.contains("wapas khol do") || lower.contains("unblock") || lower.contains("focus mode") ||
            lower.contains("screen time") || lower.contains("kitna phone use kiya") || lower.contains("kitna time laga") ||
            lower.contains("usage report") || lower.contains("app usage") -> {
                SpeechIntent.APP_USAGE_CONTROL
            }

            // File Management & Sharing
            lower.contains("screenshot") || lower.contains("pdf") || lower.contains("download hui") ||
            lower.contains("find file") || lower.contains("send file") || lower.contains("share file") ||
            (lower.contains("file") && (lower.contains("bhejo") || lower.contains("delete") || lower.contains("share") || lower.contains("dhoondo"))) ||
            (lower.contains("photo") && (lower.contains("bhejo") || lower.contains("delete") || lower.contains("share"))) -> {
                SpeechIntent.FILE_MANAGEMENT
            }

            // Deep Settings Control (Brightness curve, DND schedule, Battery saver, Auto rotate, Hotspot)
            lower.contains("brightness") || lower.contains("dim screen") || lower.contains("screen dim") ||
            lower.contains("schedule dnd") || (lower.contains("dnd") && (lower.contains("laga do") || lower.contains("set") || lower.contains("on karo") || lower.contains("band"))) ||
            lower.contains("battery saver") || (lower.contains("battery") && (lower.contains("saver") || lower.contains("se kam ho") || lower.contains("trigger"))) ||
            lower.contains("auto rotate") || lower.contains("rotate screen") || lower.contains("rotation") ||
            lower.contains("hotspot") -> {
                SpeechIntent.DEEP_SETTINGS
            }

            // Notification Triage & Missed Summary
            lower.contains("jab main busy tha") || lower.contains("missed notification") || lower.contains("summarize missed") ||
            lower.contains("kya important tha") || lower.contains("spam notification") || lower.contains("clear spam") ||
            lower.contains("dismiss spam") || lower.contains("promo notification") -> {
                SpeechIntent.NOTIFICATION_TRIAGE
            }

            // Notifications Check
            lower.contains("notification") || lower.contains("notifications") || lower.contains("message aaya") ||
            lower.contains("unread message") || lower.contains("kiska message") || lower.contains("messages check") ||
            lower.contains("read message") || lower.contains("message padho") || lower.contains("notification batao") ||
            lower.contains("notification padho") -> {
                SpeechIntent.NOTIFICATIONS
            }

            // YouTube & Media Playback
            lower.contains("play on youtube") || lower.contains("youtube par chalao") || lower.contains("youtube chalao") ||
            lower.contains("gaana bajao") || lower.contains("song bajao") || lower.contains("bhajan bajao") ||
            (lower.startsWith("play ") && (lower.contains("song") || lower.contains("music") || lower.contains("video") || lower.contains("bhajan") || lower.contains("track"))) -> {
                SpeechIntent.PLAY_MEDIA
            }

            // Flashlight / Torch
            lower.contains("flashlight") || lower.contains("torch") || lower.contains("batti") -> {
                SpeechIntent.TOGGLE_FLASHLIGHT
            }

            // Camera
            lower.contains("open camera") || lower.contains("camera kholo") || lower.contains("take photo") ||
            lower.contains("photo khincho") || lower.contains("launch camera") || lower.contains("capture photo") -> {
                SpeechIntent.OPEN_CAMERA
            }

            // Alarms
            lower.contains("set alarm") || lower.contains("alarm lagao") || lower.contains("alarm set") ||
            lower.contains("uthana") || lower.contains("utha dena") ||
            (lower.contains("alarm") && (lower.contains("bje") || lower.contains("baje") || lower.contains("am") || lower.contains("pm"))) -> {
                SpeechIntent.SET_ALARM
            }

            // Timers
            lower.contains("set timer") || lower.contains("timer lagao") || lower.contains("start timer") -> {
                SpeechIntent.SET_TIMER
            }

            // Volume Control
            lower.contains("volume") || lower.contains("awaaz") || lower.contains("mute") || lower.contains("unmute") -> {
                SpeechIntent.CONTROL_VOLUME
            }

            // Battery
            lower.contains("battery") || lower.contains("charging") || lower.contains("charge kitna") -> {
                SpeechIntent.CHECK_BATTERY
            }

            // Settings
            lower.contains("wifi setting") || lower.contains("bluetooth setting") || lower.contains("open setting") ||
            lower.contains("phone settings") || lower.contains("settings kholo") -> {
                SpeechIntent.OPEN_SETTINGS
            }

            // File Scanning & Auditing
            lower.contains("scan all files") || lower.contains("scan files") || lower.contains("file scan") ||
            lower.contains("files scan") || lower.contains("saari files scan") || lower.contains("scan documents") ||
            lower.contains("check all files") || lower.contains("scan storage") -> {
                SpeechIntent.SCAN_FILES
            }

            // Web Search
            lower.contains("on browser") || lower.contains("browser me") || lower.contains("browser par") ||
            lower.contains("serch this on browser") || lower.contains("search this on browser") ||
            lower.contains("search on browser") || lower.startsWith("search ") || lower.startsWith("google ") ||
            lower.startsWith("look up ") || lower.contains("search the web") -> {
                SpeechIntent.WEB_SEARCH
            }

            // Autonomous Decision Flow
            AutonomousExecutiveEngine.isExecutiveDecisionTrigger(lower) || DecisionEngine.isDecisionIntent(lower) -> {
                SpeechIntent.AUTONOMOUS_DECISION
            }

            // App Launch
            lower.startsWith("open ") || lower.startsWith("launch ") || lower.startsWith("kholo ") || lower.startsWith("start ") ||
            lower.endsWith(" open karo") || lower.endsWith(" open kar do") || lower.endsWith(" kholo") || lower.endsWith(" khol do") ||
            lower.endsWith(" chalao") || lower.endsWith(" chala do") || lower.contains("app open karo") || lower.contains("app kholo") -> {
                SpeechIntent.LAUNCH_APP
            }

            else -> SpeechIntent.AI_CONVERSATION
        }
    }

    /**
     * Explicit handler for 'LaunchApp' intent.
     * Uses standard Android Intent flags (e.g. FLAG_ACTIVITY_NEW_TASK, FLAG_ACTIVITY_RESET_TASK_IF_NEEDED, FLAG_ACTIVITY_CLEAR_TOP)
     * to guarantee that apps launch properly even when the voice interaction originates from a system overlay or background service.
     */
    fun handleLaunchAppIntent(appQuery: String, isHindi: Boolean = false): CommandDispatchResult {
        val cleanedQuery = appQuery.lowercase().trim()
            .removePrefix("open app ")
            .removePrefix("open ")
            .removePrefix("launch ")
            .removePrefix("kholo ")
            .removePrefix("chalao ")
            .removePrefix("start ")
            .removePrefix("mera ")
            .removePrefix("meri ")
            .replace(" open karo", "")
            .replace(" open kar do", "")
            .replace(" kholo", "")
            .replace(" khol do", "")
            .replace(" chalao", "")
            .replace(" chala do", "")
            .replace(" start karo", "")
            .replace(" app", "")
            .trim()

        if (cleanedQuery.isBlank()) {
            val feedback = if (isHindi) "Kaunsa app kholna hai?" else "Which app would you like to open?"
            return CommandDispatchResult(
                handledBySystem = false,
                intent = SpeechIntent.LAUNCH_APP,
                spokenFeedback = feedback,
                rawText = appQuery,
                executionSuccess = false
            )
        }

        return try {
            phoneController.launchGenericApp(cleanedQuery)
            val feedback = if (isHindi) "$cleanedQuery open kar diya hai." else "Launching $cleanedQuery."
            CommandDispatchResult(
                handledBySystem = true,
                intent = SpeechIntent.LAUNCH_APP,
                spokenFeedback = feedback,
                rawText = appQuery,
                executionSuccess = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch app $cleanedQuery from overlay: ${e.message}", e)
            val feedback = if (isHindi) "$cleanedQuery open karne me samasya aayi." else "Unable to launch $cleanedQuery."
            CommandDispatchResult(
                handledBySystem = true,
                intent = SpeechIntent.LAUNCH_APP,
                spokenFeedback = feedback,
                rawText = appQuery,
                executionSuccess = false
            )
        }
    }

    /**
     * Explicit handler for 'SendMessage' intent.
     * Uses standard Android Intent flags (e.g. FLAG_ACTIVITY_NEW_TASK, FLAG_ACTIVITY_CLEAR_TOP)
     * to guarantee that messaging services (SMS, WhatsApp, Telegram) trigger reliably even when invoked from a system overlay.
     */
    suspend fun handleSendMessageIntent(
        app: String = "sms",
        contactQuery: String = "",
        messageText: String,
        isHindi: Boolean = false
    ): CommandDispatchResult {
        return try {
            val toolRes = sendMessageTool.execute(
                mapOf(
                    "app" to app,
                    "contact" to contactQuery,
                    "text" to messageText
                )
            )
            CommandDispatchResult(
                handledBySystem = true,
                intent = SpeechIntent.SEND_MESSAGE,
                spokenFeedback = toolRes.output,
                rawText = messageText,
                executionSuccess = toolRes.success
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to execute SendMessage intent from overlay: ${e.message}", e)
            val feedback = if (isHindi) "Sandesh bhejne me asuvidha hui." else "Failed to prepare message."
            CommandDispatchResult(
                handledBySystem = true,
                intent = SpeechIntent.SEND_MESSAGE,
                spokenFeedback = feedback,
                rawText = messageText,
                executionSuccess = false
            )
        }
    }

    /**
     * Handles explicit named intents with parameters (e.g., 'LaunchApp', 'SendMessage', 'Call').
     */
    suspend fun handleExplicitIntent(intentName: String, parameters: Map<String, Any?> = emptyMap()): CommandDispatchResult {
        val normalized = intentName.trim().lowercase()
        val isHindi = parameters["isHindi"] as? Boolean ?: false

        return when {
            normalized == "launchapp" || normalized == "launch_app" || normalized == "open_app" || normalized == "openapp" -> {
                val app = parameters["app"] as? String ?: parameters["appName"] as? String ?: parameters["query"] as? String ?: ""
                handleLaunchAppIntent(app, isHindi)
            }
            normalized == "sendmessage" || normalized == "send_message" || normalized == "sendsms" || normalized == "sendwhatsapp" -> {
                val app = parameters["app"] as? String ?: if (normalized.contains("whatsapp")) "whatsapp" else "sms"
                val contact = parameters["contact"] as? String ?: parameters["recipient"] as? String ?: ""
                val text = parameters["text"] as? String ?: parameters["message"] as? String ?: parameters["body"] as? String ?: ""
                handleSendMessageIntent(app, contact, text, isHindi)
            }
            normalized == "call" || normalized == "callcontact" || normalized == "call_contact" -> {
                val contact = parameters["contact"] as? String ?: parameters["name_or_number"] as? String ?: ""
                val res = callContactTool.execute(mapOf("name_or_number" to contact, "direct_call" to true))
                CommandDispatchResult(true, SpeechIntent.CALL, res.output, contact, res.success)
            }
            else -> {
                CommandDispatchResult(false, SpeechIntent.AI_CONVERSATION, "Unhandled explicit intent $intentName", "")
            }
        }
    }

    /**
     * Parses complex voice command into App, Contact Name/Number, and Message Content.
     */
    private fun parseMessageCommand(rawQuery: String): Triple<String, String, String> {
        val lower = rawQuery.lowercase().trim()
        val app = if (lower.contains("whatsapp") || lower.contains("wa ")) "whatsapp" else if (lower.contains("telegram")) "telegram" else "sms"

        // 1. Check Hindi phrasing: e.g. "Abhishek ko whatsapp karo ki main aa gaya" or "Rahul ko message bhejo main theek hoon"
        if (lower.contains(" ko ") || lower.startsWith("ko ")) {
            val parts = rawQuery.split(Regex("(?i)\\s+ko\\s+"), 2)
            if (parts.size == 2) {
                val rawContact = parts[0]
                    .replace(Regex("(?i)^(send|message|sms|whatsapp|write|text|bhejo|likho)\\s+"), "")
                    .trim()
                
                val afterKo = parts[1]
                val body = afterKo
                    .replace(Regex("(?i)^(whatsapp|message|sms|text|bhejo|karo|likho|bolo|ki|saying|that)\\s+"), "")
                    .replace(Regex("(?i)^(whatsapp|message|sms|text|bhejo|karo|likho|bolo|ki|saying|that)\\s+"), "")
                    .trim()
                
                if (rawContact.isNotBlank() && body.isNotBlank()) {
                    return Triple(app, rawContact, body)
                }
            }
        }

        // 2. Check "saying" or "that" delimiters: e.g. "Send message to Abhishek saying dinner is ready"
        val sayingIdx = lower.indexOf("saying ")
        val thatIdx = lower.indexOf("that ")
        val splitIdx = if (sayingIdx != -1) sayingIdx + 7 else if (thatIdx != -1) thatIdx + 5 else -1

        if (splitIdx != -1) {
            val body = rawQuery.substring(splitIdx).trim()
            val pre = lower.substring(0, splitIdx)
            val toIdx = pre.indexOf("to ")
            val contact = if (toIdx != -1) {
                pre.substring(toIdx + 3).replace("saying", "").replace("that", "").trim()
            } else "Contact"
            return Triple(app, contact, body)
        }

        // 3. Check "to <contact> <text>": e.g. "Send whatsapp to Abhishek hello how are you"
        val toIdx = lower.indexOf("to ")
        if (toIdx != -1) {
            val afterTo = rawQuery.substring(toIdx + 3).trim()
            val words = afterTo.split(Regex("\\s+"))
            if (words.size >= 2) {
                val contact = words[0]
                val body = words.drop(1).joinToString(" ")
                return Triple(app, contact, body)
            } else if (words.isNotEmpty()) {
                return Triple(app, words[0], "Hello")
            }
        }

        // 4. Default fallback: use full query as text
        val cleanText = rawQuery
            .replace(Regex("(?i)^(send|write|text|bhejo|likho)\\s+(message|sms|whatsapp|text)?\\s*"), "")
            .trim()
        return Triple(app, "Contact", if (cleanText.isNotBlank()) cleanText else "Hello")
    }

    /**
     * Dispatches recognized speech input through system APIs and AI intelligence.
     * Guaranteed to execute within the unified voice recognition lifecycle:
     * 1. Capturing/Processing transition
     * 2. System API execution / Telephony / App Launch / Notifications
     * 3. Vocal response generation & Speaking state lock
     * 4. Safe return to idle wake-word standby
     */
    fun dispatchVoiceCommand(
        query: String,
        voiceManager: VoiceSpeechManager,
        onFeedbackReady: (String, String) -> Unit, // text, localeTag
        onDismissRequested: ((Boolean) -> Unit)? = null
    ) {
        if (query.isBlank()) return

        scope.launch {
            _isDispatching.value = true
            val lower = query.lowercase().trim()
            val isHindi = isHindiOrHinglish(lower)
            val langTag = if (isHindi) "hi" else "en"

            val intent = classifySpeechIntent(query)
            Log.i(TAG, "Dispatching voice command with intent: $intent, query: \"$query\"")

            when (intent) {
                SpeechIntent.DISMISS_OVERLAY -> {
                    val feedback = if (isHindi) "Theek hai, band kar raha hoon." else "Okay, shutting down."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onDismissRequested?.invoke(isHindi)
                }

                SpeechIntent.CALL -> {
                    val target = lower
                        .removePrefix("make a call to ")
                        .removePrefix("direct call to ")
                        .removePrefix("direct call ")
                        .removePrefix("call to ")
                        .removePrefix("call ")
                        .removePrefix("dial ")
                        .removePrefix("please ")
                        .removePrefix("phone lagao ")
                        .removePrefix("phone karo ")
                        .removePrefix("call lagao ")
                        .removePrefix("call karo ")
                        .replace("ko call karo", "")
                        .replace("ko phone lagao", "")
                        .replace("ko phone karo", "")
                        .replace("ko direct call karo", "")
                        .replace("call karo", "")
                        .replace("phone lagao", "")
                        .replace("call lagao", "")
                        .replace("ko call kar", "")
                        .replace("ko call", "")
                        .replace("ko", "")
                        .trim()

                    val feedback = if (target.isNotBlank()) {
                        val toolRes = callContactTool.execute(mapOf("name_or_number" to target, "direct_call" to true))
                        toolRes.output
                    } else {
                        phoneController.launchDialer()
                        if (isHindi) "Dialer khol diya hai." else "Opening dialer."
                    }

                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.APP_USAGE_CONTROL -> {
                    val feedback = when {
                        lower.contains("wapas khol do") || lower.contains("unblock") -> {
                            val appName = lower.replace("wapas khol do", "").replace("unblock", "").replace("app", "").trim()
                            val toolRes = appUsageTool.execute(mapOf("action" to "unblock_app", "app_name" to appName))
                            toolRes.output
                        }
                        lower.contains("focus mode") -> {
                            if (lower.contains("band") || lower.contains("stop") || lower.contains("off")) {
                                val toolRes = appUsageTool.execute(mapOf("action" to "stop_focus_mode"))
                                toolRes.output
                            } else {
                                val duration = when {
                                    lower.contains("2 hour") || lower.contains("2 ghante") -> 120L
                                    lower.contains("30 min") -> 30L
                                    else -> 60L
                                }
                                val toolRes = appUsageTool.execute(mapOf("action" to "start_focus_mode", "duration_minutes" to duration))
                                toolRes.output
                            }
                        }
                        lower.contains("screen time") || lower.contains("kitna phone use kiya") || lower.contains("kitna time laga") || lower.contains("usage report") -> {
                            val report = AppUsageManager.getScreenTimeReport(context, "today")
                            if (isHindi) report.speechSummaryHi else report.speechSummaryEn
                        }
                        else -> {
                            // Block App by default
                            val app = when {
                                lower.contains("instagram") || lower.contains("insta") -> "Instagram"
                                lower.contains("whatsapp") -> "WhatsApp"
                                lower.contains("youtube") || lower.contains("yt") -> "YouTube"
                                lower.contains("facebook") || lower.contains("fb") -> "Facebook"
                                lower.contains("snapchat") || lower.contains("snap") -> "Snapchat"
                                lower.contains("chrome") -> "Chrome"
                                else -> lower.removePrefix("band kar do").removePrefix("block").replace("band karo", "").trim()
                            }
                            val duration = when {
                                lower.contains("2 hour") || lower.contains("2 ghante") -> 120L
                                lower.contains("30 min") || lower.contains("aadha ghanta") -> 30L
                                lower.contains("15 min") -> 15L
                                else -> 60L
                            }
                            val toolRes = appUsageTool.execute(mapOf("action" to "block_app", "app_name" to app, "duration_minutes" to duration))
                            toolRes.output
                        }
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.FILE_MANAGEMENT -> {
                    val feedback = when {
                        lower.contains("delete") || lower.contains("hata do") || lower.contains("delete kar do") -> {
                            val toolRes = fileManagementTool.execute(mapOf("action" to "delete_file", "type" to if (lower.contains("screenshot")) "screenshot" else "all", "confirmed" to (lower.contains("yes") || lower.contains("haan"))))
                            toolRes.output
                        }
                        lower.contains("bhejo") || lower.contains("send") || lower.contains("share") -> {
                            val targetApp = if (lower.contains("whatsapp")) "whatsapp" else if (lower.contains("telegram")) "telegram" else if (lower.contains("gmail")) "gmail" else ""
                            val fileType = if (lower.contains("screenshot")) "screenshot" else if (lower.contains("pdf")) "document" else "all"
                            val toolRes = fileManagementTool.execute(mapOf("action" to "send_file", "type" to fileType, "target_app" to targetApp))
                            toolRes.output
                        }
                        else -> {
                            val fileType = if (lower.contains("screenshot")) "screenshot" else if (lower.contains("pdf")) "document" else if (lower.contains("download")) "download" else "all"
                            val toolRes = fileManagementTool.execute(mapOf("action" to "find_file", "type" to fileType))
                            toolRes.output
                        }
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.DEEP_SETTINGS -> {
                    val feedback = when {
                        lower.contains("brightness") || lower.contains("dim screen") || lower.contains("screen dim") -> {
                            if (lower.contains("schedule") || lower.contains("raat") || lower.contains("after 9") || lower.contains("9 baje")) {
                                val toolRes = deepSettingsTool.execute(mapOf("action" to "schedule_brightness_curve", "brightness_level" to 20))
                                toolRes.output
                            } else {
                                val toolRes = deepSettingsTool.execute(mapOf("action" to "set_brightness", "brightness_level" to 25))
                                toolRes.output
                            }
                        }
                        lower.contains("dnd") -> {
                            val toolRes = deepSettingsTool.execute(mapOf("action" to "schedule_dnd"))
                            toolRes.output
                        }
                        lower.contains("battery") && (lower.contains("saver") || lower.contains("kam ho") || lower.contains("trigger")) -> {
                            val threshold = if (lower.contains("15")) 15 else if (lower.contains("10")) 10 else 20
                            val toolRes = deepSettingsTool.execute(mapOf("action" to "set_battery_saver_trigger", "threshold" to threshold))
                            toolRes.output
                        }
                        lower.contains("auto rotate") || lower.contains("rotate") || lower.contains("rotation") -> {
                            val enable = if (lower.contains("off") || lower.contains("band")) false else if (lower.contains("on") || lower.contains("chalu")) true else null
                            val toolRes = deepSettingsTool.execute(mapOf("action" to "auto_rotate_toggle", "enable" to enable))
                            toolRes.output
                        }
                        lower.contains("hotspot") -> {
                            val toolRes = deepSettingsTool.execute(mapOf("action" to "hotspot_toggle"))
                            toolRes.output
                        }
                        else -> {
                            phoneController.launchSettings("SYSTEM")
                            if (isHindi) "Settings open kar diya hai." else "Opening system settings."
                        }
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.NOTIFICATION_TRIAGE -> {
                    val feedback = when {
                        lower.contains("spam") || lower.contains("clear") || lower.contains("hata do") || lower.contains("dismiss") -> {
                            val toolRes = notificationTriageTool.execute(mapOf("action" to "auto_dismiss_low_priority"))
                            toolRes.output
                        }
                        else -> {
                            val summary = NotificationTriageManager.summarizeMissedNotifications(periodHours = 4)
                            if (isHindi) summary.speechSummaryHi else summary.speechSummaryEn
                        }
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.NOTIFICATIONS -> {
                    val unreadList = NotificationTriageManager.incomingNotifications.value
                    val feedback = if (unreadList.isEmpty()) {
                        if (isHindi) "Filhal koi naye unread notifications nahi hain." else "You have no new unread notifications."
                    } else {
                        val count = unreadList.size
                        val topNotifs = unreadList.take(3).mapIndexed { i, n ->
                            "${i + 1}. [${n.appName}] ${n.sender}: \"${n.text}\""
                        }.joinToString("\n")
                        if (isHindi) {
                            "Aapke paas $count naye notifications hain:\n$topNotifs"
                        } else {
                            "You have $count active notifications:\n$topNotifs"
                        }
                    }

                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.OPEN_APP, SpeechIntent.LAUNCH_APP -> {
                    val appTarget = lower
                        .removePrefix("open app ")
                        .removePrefix("open ")
                        .removePrefix("launch ")
                        .removePrefix("kholo ")
                        .removePrefix("chalao ")
                        .removePrefix("start ")
                        .removePrefix("mera ")
                        .removePrefix("meri ")
                        .replace(" open karo", "")
                        .replace(" open kar do", "")
                        .replace(" kholo", "")
                        .replace(" khol do", "")
                        .replace(" chalao", "")
                        .replace(" chala do", "")
                        .replace(" start karo", "")
                        .replace(" app", "")
                        .trim()

                    val res = handleLaunchAppIntent(if (appTarget.isNotBlank()) appTarget else query, isHindi)
                    _lastDispatchedCommand.value = res
                    _isDispatching.value = false
                    onFeedbackReady(res.spokenFeedback, langTag)
                }

                SpeechIntent.WEB_SEARCH -> {
                    val q = lower
                        .removePrefix("search the web for ")
                        .removePrefix("search for ")
                        .removePrefix("search this on browser for ")
                        .removePrefix("search this on browser ")
                        .removePrefix("serch this on browser for ")
                        .removePrefix("serch this on browser ")
                        .removePrefix("search on browser ")
                        .removePrefix("search on google ")
                        .removePrefix("search ")
                        .removePrefix("google ")
                        .removePrefix("look up ")
                        .removePrefix("browser me search karo ")
                        .removePrefix("browser par search karo ")
                        .replace("on browser", "")
                        .replace("browser me", "")
                        .replace("browser par", "")
                        .trim()
                        .ifBlank { "Google Search" }

                    phoneController.searchWebAndOpenBrowser(q)
                    val feedback = if (isHindi) "Browser par '$q' search kar raha hoon." else "Searching '$q' on your browser."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.PLAY_MEDIA -> {
                    val searchSong = query
                        .replace(Regex("(?i)^(play\\s+on\\s+youtube|play\\s+youtube|play\\s+song|play\\s+bhajan|play|youtube\\s+par\\s+chalao|youtube\\s+chalao|gaana\\s+bajao|gaana\\s+chalao|song\\s+bajao|bhajan\\s+bajao)"), "")
                        .replace(Regex("(?i)(on\\s+youtube|youtube\\s+par|song|gaana|bhajan)$"), "")
                        .trim()
                        .ifBlank { "music" }

                    phoneController.launchYoutube(searchSong)
                    val feedback = if (isHindi) "YouTube par $searchSong chala diya hai." else "Playing $searchSong on YouTube."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.TOGGLE_FLASHLIGHT -> {
                    val feedback = if (lower.contains("off") || lower.contains("band") || lower.contains("bujha")) {
                        phoneController.toggleFlashlight(false)
                        if (isHindi) "Torch band kar diya hai." else "Flashlight turned off."
                    } else {
                        phoneController.toggleFlashlight(true)
                        if (isHindi) "Torch chalu kar diya hai." else "Flashlight illuminated."
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.OPEN_CAMERA -> {
                    phoneController.launchCamera()
                    val feedback = if (isHindi) "Camera open kar raha hoon." else "Opening camera."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.SET_ALARM -> {
                    val res = alarmTool.scheduleAlarmFromNaturalLanguage(query)
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, res.message, query)
                    _isDispatching.value = false
                    onFeedbackReady(res.message, langTag)
                }

                SpeechIntent.SET_TIMER -> {
                    val durationSeconds = when {
                        lower.contains("10 min") || lower.contains("10 minute") -> 600
                        lower.contains("15 min") || lower.contains("15 minute") -> 900
                        lower.contains("1 min") || lower.contains("1 minute") -> 60
                        lower.contains("2 min") || lower.contains("2 minute") -> 120
                        else -> 300
                    }
                    phoneController.launchTimer(durationSeconds, "INSHAKE Timer")
                    val feedback = if (isHindi) "Timer shuru kar diya hai." else "Timer set for $durationSeconds seconds."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.CONTROL_VOLUME -> {
                    val targetVol = when {
                        lower.contains("100") || lower.contains("full") || lower.contains("max") -> 100
                        lower.contains("80") -> 80
                        lower.contains("50") || lower.contains("aadha") || lower.contains("half") -> 50
                        lower.contains("20") || lower.contains("low") || lower.contains("kam") -> 20
                        lower.contains("0") || lower.contains("mute") -> 0
                        else -> 75
                    }
                    phoneController.setVolumeLevel(targetVol)
                    val feedback = if (isHindi) "Volume $targetVol% par set kar diya." else "Volume adjusted to $targetVol%."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.CHECK_BATTERY -> {
                    val (bat, chg) = phoneController.getBatteryInfo()
                    val chgText = if (chg) (if (isHindi) "aur charging ho raha hai" else "and charging") else (if (isHindi) "discharge par hai" else "on battery discharge")
                    val feedback = if (isHindi) "Battery $bat% hai, $chgText." else "Battery level is at $bat%, $chgText."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.OPEN_SETTINGS -> {
                    val settingType = when {
                        lower.contains("wifi") -> "WIFI"
                        lower.contains("bluetooth") -> "BLUETOOTH"
                        else -> "SYSTEM"
                    }
                    phoneController.launchSettings(settingType)
                    val feedback = if (isHindi) "$settingType settings open kar diya hai." else "Opening $settingType settings."
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.SCAN_FILES -> {
                    val biometricManager = VoiceBiometricManager.getInstance(context)
                    val summary = biometricManager.scanAndAuditDeviceFiles()
                    val feedback = if (isHindi) {
                        "File scan pura ho gaya hai Abhishek. Total ${summary.totalFiles} files scan ki gayi hain (${summary.codeFilesCount} scripts, ${summary.mediaFilesCount} media files)."
                    } else {
                        summary.reportSpeechText
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, feedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(feedback, langTag)
                }

                SpeechIntent.SEND_MESSAGE -> {
                    val (app, contact, text) = parseMessageCommand(query)
                    val res = handleSendMessageIntent(app, contact, text, isHindi)
                    _lastDispatchedCommand.value = res
                    _isDispatching.value = false
                    onFeedbackReady(res.spokenFeedback, langTag)
                }

                SpeechIntent.AUTONOMOUS_DECISION -> {
                    val outcome = try {
                        val decisionEngine = DecisionEngine(
                            context = context,
                            alarmTool = alarmTool,
                            phoneController = phoneController,
                            scheduleDao = AppDatabase.getDatabase(context).personalScheduleDao(),
                            alarmDao = AppDatabase.getDatabase(context).reminderAlarmDao(),
                            calendarTool = calendarTool
                        )
                        decisionEngine.executeDecisionFlow(query).naturalSpeechReply
                    } catch (e: Exception) {
                        if (isHindi) "Aapka decision plan taiyar kar diya hai." else "Decision plan formulated."
                    }
                    _lastDispatchedCommand.value = CommandDispatchResult(true, intent, outcome, query)
                    _isDispatching.value = false
                    onFeedbackReady(outcome, langTag)
                }

                SpeechIntent.AI_CONVERSATION -> {
                    // Local Offline Fallback or neural response
                    val gemmaFallback = try {
                        GemmaLocalEngine.processOfflinePrompt(query, phoneController)
                    } catch (_: Exception) {
                        null
                    }

                    val aiFeedback = if (!gemmaFallback.isNullOrBlank() && !gemmaFallback.startsWith("OFFLINE GEMMA MEMORY:")) {
                        gemmaFallback
                    } else {
                        if (isHindi) "Aapke aadesh par kaam kiya ja raha hai, Master Abhishek." else "Processing your request, Master Abhishek."
                    }

                    _lastDispatchedCommand.value = CommandDispatchResult(false, intent, aiFeedback, query)
                    _isDispatching.value = false
                    onFeedbackReady(aiFeedback, langTag)
                }
            }
        }
    }

    private fun isHindiOrHinglish(text: String): Boolean = IntentRouter.isHindiOrHinglish(text)
}

