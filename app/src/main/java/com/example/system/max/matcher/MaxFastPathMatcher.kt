package com.example.system.max.matcher

import android.util.Log

/**
 * Result of the fast-path local intent matcher.
 */
data class MaxFastPathResult(
    val matched: Boolean,
    val intentType: MaxFastIntentType = MaxFastIntentType.NONE,
    val target: String? = null,
    val value: String? = null,
    val secondaryValue: String? = null,
    val directSpeechReply: String? = null,
    val actionTag: String = "FAST_PATH",
    val latencyMs: Long = 0L
)

enum class MaxFastIntentType {
    NONE,
    LAUNCH_APP,
    PHONE_CALL,
    CALL_ANSWER,
    CALL_REJECT,
    CALL_SPEAKER_ON,
    CALL_SPEAKER_OFF,
    CALL_MUTE,
    CALL_UNMUTE,
    SUMMARIZE_NOTIFICATIONS,
    DISMISS_SPAM_NOTIFICATIONS,
    READ_NOTIFICATIONS,
    SET_ALARM,
    SET_TIMER,
    NAVIGATE,
    PLAY_MUSIC,
    SEND_WHATSAPP,
    SEND_SMS,
    SEND_EMAIL,
    READ_SCREEN,
    SCREEN_SCROLL_DOWN,
    SCREEN_SCROLL_UP,
    SCREEN_LIKE_POST,
    SCREEN_POST_COMMENT,
    SCREEN_SEND_WHATSAPP,
    CANCEL_AUTOMATION,
    TORCH_ON,
    TORCH_OFF,
    WIFI_ON,
    WIFI_OFF,
    BLUETOOTH_ON,
    BLUETOOTH_OFF,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    VOLUME_MAX,
    BRIGHTNESS_UP,
    BRIGHTNESS_DOWN,
    SILENT_MODE,
    VIBRATE_MODE,
    NORMAL_SOUND_MODE,
    ENABLE_VOICE_LOCK,
    DISABLE_VOICE_LOCK,
    SPEAK_FASTER,
    SPEAK_SLOWER,
    GET_VOICE_STATUS,
    START_FOCUS_MODE,
    STOP_FOCUS_MODE,
    SCREEN_TIME_REPORT,
    SHARE_LAST_SCREENSHOT,
    CAMERA_VISION_QUERY,
    ORCHESTRATE_IMAGE,
    ORCHESTRATE_CODE,
    ORCHESTRATE_VIDEO,
    ENABLE_RECEPTIONIST,
    DISABLE_RECEPTIONIST,
    EMERGENCY_STOP,
    QUERY_TIME,
    QUERY_BATTERY,
    SHOW_AUDIT_LOG
}

/**
 * High-speed Multilingual Fast-Path Local Intent Matcher.
 * Matches spoken Hindi, English, and Hinglish commands in < 5ms without remote API calls.
 */
object MaxFastPathMatcher {
    private const val TAG = "MaxFastPathMatcher"

    // App name mapping for Hindi/English aliases
    private val APP_ALIASES = mapOf(
        "whatsapp" to listOf("whatsapp", "व्हाट्सएप", "व्हाट्सऐप", "watsp", "watsap", "wa"),
        "instagram" to listOf("instagram", "इंस्टाग्राम", "insta", "इंस्टा"),
        "youtube" to listOf("youtube", "यूट्यूब", "yt"),
        "camera" to listOf("camera", "कैमरा", "cam", "photo"),
        "spotify" to listOf("spotify", "स्पॉटिफ़ाई", "गाना", "music", "songs"),
        "chrome" to listOf("chrome", "क्रोम", "browser", "गूगल क्रोम"),
        "calculator" to listOf("calculator", "कैलकुलेटर", "calc"),
        "maps" to listOf("maps", "गूगल मैप्स", "navigation", "map"),
        "settings" to listOf("settings", "सेटिंग्स", "phone settings"),
        "gallery" to listOf("gallery", "गैलरी", "photos", "फ़ोटो"),
        "telegram" to listOf("telegram", "टेलीग्राम", "tg"),
        "contacts" to listOf("contacts", "कॉन्टैक्ट्स", "phonebook")
    )

    fun match(rawPrompt: String): MaxFastPathResult {
        val startTime = System.currentTimeMillis()
        val text = rawPrompt.lowercase().trim()

        if (text.isBlank()) {
            return MaxFastPathResult(matched = false)
        }

        // 1. EMERGENCY STOP / KILL SWITCH
        if (matchesAny(text, listOf("stop all", "cancel all", "ruko", "रुको", "band ho jao", "बंद हो जाओ", "shut down", "emergency stop", "cancel everything", "abort", "chup ho jao", "stop listening"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.EMERGENCY_STOP,
                directSpeechReply = "All operations stopped immediately.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 2. INCOMING CALL COMMANDS
        if (matchesAny(text, listOf("pick up", "answer", "answer call", "phone uthao", "फोन उठाओ", "call uthao", "call receive karo", "pick call", "receive call", "accept call"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CALL_ANSWER,
                directSpeechReply = "Answering call.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("reject", "reject call", "decline", "call kaat do", "कॉल काट दो", "phone kaato", "cut call", "disconnect", "call disconnect karo", "drop call"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CALL_REJECT,
                directSpeechReply = "Call rejected.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("speaker on", "speaker chalu karo", "speaker par dalo", "put on speaker", "turn on speaker", "speakerphone on"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CALL_SPEAKER_ON,
                directSpeechReply = "Speaker turned on.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("speaker off", "speaker band karo", "turn off speaker", "speakerphone off"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CALL_SPEAKER_OFF,
                directSpeechReply = "Speaker turned off.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("mute mic", "mute karo", "mute call", "mute my microphone", "awaz band karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CALL_MUTE,
                directSpeechReply = "Microphone muted.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("unmute mic", "unmute karo", "unmute call", "unmute my microphone", "awaz chalu karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CALL_UNMUTE,
                directSpeechReply = "Microphone unmuted.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 3. SCREEN PERCEPTION & AUTOMATION (Read Screen, Scroll, Like, Comment, WhatsApp/Instagram loop)
        if (matchesAny(text, listOf("read screen", "screen padho", "स्क्रीन पढ़ो", "kya dikh raha hai", "what is on screen", "describe screen", "screen readout", "screen pe kya hai", "screen scan karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.READ_SCREEN,
                directSpeechReply = "Scanning active screen elements.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("scroll down", "neeche scroll karo", "neeche karo", "scroll karo", "page down", "scroll forward"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SCREEN_SCROLL_DOWN,
                directSpeechReply = "Scrolling down.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("scroll up", "upar scroll karo", "upar karo", "page up", "scroll backward"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SCREEN_SCROLL_UP,
                directSpeechReply = "Scrolling up.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("like post", "like this", "like karo", "heart post", "instagram like", "like reel", "like status"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SCREEN_LIKE_POST,
                target = "instagram",
                directSpeechReply = "Liking post.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("cancel automation", "stop automation", "automation roko", "screen automation cancel", "cancel screen action"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CANCEL_AUTOMATION,
                directSpeechReply = "Cancelling all screen automations.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 4. NOTIFICATION COMMANDS (Summarize, Read, Clear Spam)
        if (matchesAny(text, listOf("summarize notifications", "missed messages", "notification summary", "kiske notification aaye", "kiske message aaye", "batao kiske message aaye", "kya notification hai", "check notifications", "read my notifications", "unread notifications"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SUMMARIZE_NOTIFICATIONS,
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("clear spam", "dismiss spam", "spam notifications hatao", "spam clear karo", "remove spam notifications", "delete spam notifications"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.DISMISS_SPAM_NOTIFICATIONS,
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 4. NAVIGATION COMMANDS ("navigate to connaught place", "mumbai ka rasta dikhao", "directions to airport")
        val navDest = extractNavigationDestination(text)
        if (navDest != null) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.NAVIGATE,
                target = navDest,
                directSpeechReply = "Starting navigation to $navDest.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 5. TIMER COMMANDS ("set timer for 5 minutes", "10 minute ka timer lagao")
        val timerSeconds = extractTimerSeconds(text)
        if (timerSeconds != null) {
            val mins = timerSeconds / 60
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SET_TIMER,
                value = timerSeconds.toString(),
                directSpeechReply = "Timer set for $mins minutes.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 6. ALARM COMMANDS ("set alarm for 7 am", "subah 6 baje ka alarm lagao")
        val alarmTime = extractAlarmTime(text)
        if (alarmTime != null) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SET_ALARM,
                value = "${alarmTime.first}:${alarmTime.second}",
                directSpeechReply = "Alarm set for ${String.format("%02d:%02d", alarmTime.first, alarmTime.second)}.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 7. MUSIC PLAYBACK ("play arijit singh on spotify", "play songs on youtube", "gaana bajao")
        val musicQuery = extractMusicQuery(text)
        if (musicQuery != null) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.PLAY_MUSIC,
                target = musicQuery.first,
                value = musicQuery.second, // "spotify" or "youtube" or "auto"
                directSpeechReply = "Playing ${musicQuery.first}.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 8. OUTGOING PHONE CALL (e.g. "call rahul", "rahul ko call lagao", "call mom")
        val callTarget = extractCallTarget(text)
        if (callTarget != null) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.PHONE_CALL,
                target = callTarget,
                directSpeechReply = "Calling $callTarget now.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 9. HARDWARE TORCH / FLASHLIGHT
        if (matchesAny(text, listOf("torch on", "torch on karo", "torch jalao", "टॉर्च जलाओ", "turn on torch", "turn on the torch", "turn torch on", "switch on torch", "turn on flashlight", "switch on flashlight", "flashlight on", "flashlight chalu karo", "batti jalao", "batti on", "torch", "flashlight"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.TORCH_ON,
                directSpeechReply = "Flashlight turned on.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("torch off", "torch band karo", "torch bujhao", "टॉर्च बंद करो", "turn off torch", "turn off the torch", "turn torch off", "switch off torch", "turn off flashlight", "switch off flashlight", "flashlight off", "flashlight band karo", "batti bujhao", "batti band"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.TORCH_OFF,
                directSpeechReply = "Flashlight turned off.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 10. HARDWARE WI-FI & BLUETOOTH
        if (matchesAny(text, listOf("wifi on", "wifi on karo", "wifi chalu karo", "turn on wifi", "enable wifi"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.WIFI_ON,
                directSpeechReply = "Turning Wi-Fi on.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("wifi off", "wifi band karo", "turn off wifi", "disable wifi"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.WIFI_OFF,
                directSpeechReply = "Turning Wi-Fi off.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("bluetooth on", "bluetooth on karo", "bluetooth chalu karo", "turn on bluetooth"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.BLUETOOTH_ON,
                directSpeechReply = "Turning Bluetooth on.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("bluetooth off", "bluetooth band karo", "turn off bluetooth"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.BLUETOOTH_OFF,
                directSpeechReply = "Turning Bluetooth off.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 11. VOLUME CONTROLS
        if (matchesAny(text, listOf("volume up", "volume badhao", "आवाज बढ़ाओ", "sound badhao", "increase volume", "louder"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.VOLUME_UP,
                directSpeechReply = "Volume increased.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("volume down", "volume kam karo", "आवाज कम करो", "sound kam karo", "decrease volume", "lower volume"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.VOLUME_DOWN,
                directSpeechReply = "Volume decreased.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("mute volume", "sound band karo", "mute audio", "silence audio"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.VOLUME_MUTE,
                directSpeechReply = "Volume muted.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("volume full", "full volume", "max volume", "volume 100", "sound full karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.VOLUME_MAX,
                directSpeechReply = "Volume set to maximum.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 12. SOUND MODES
        if (matchesAny(text, listOf("silent mode", "silent karo", "phone silent karo", "put on silent", "mute ringer"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SILENT_MODE,
                directSpeechReply = "Phone switched to Silent mode.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("vibrate mode", "vibration mode", "vibrate karo", "put on vibrate"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.VIBRATE_MODE,
                directSpeechReply = "Phone switched to Vibrate mode.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("normal mode", "ringer on", "sound mode on", "silent hatao"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.NORMAL_SOUND_MODE,
                directSpeechReply = "Phone switched to Normal sound mode.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 13. VOICE-LOCK & VOICE EXPERIENCE
        if (matchesAny(text, listOf("enable voice lock", "voice lock on karo", "voice lock chalu karo", "turn on voice lock", "voice lock enable karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.ENABLE_VOICE_LOCK,
                directSpeechReply = "Voice-Lock enabled. Only your enrolled voice will trigger phone actions.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("disable voice lock", "voice lock off karo", "voice lock band karo", "turn off voice lock", "voice lock disable karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.DISABLE_VOICE_LOCK,
                directSpeechReply = "Voice-Lock disabled. Open access mode active.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("speak faster", "tez bolo", "jaldi bolo", "increase speech speed", "speed badhao"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SPEAK_FASTER,
                directSpeechReply = "I will speak faster from now on.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("speak slower", "dhire bolo", "aaram se bolo", "decrease speech speed", "speed kam karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SPEAK_SLOWER,
                directSpeechReply = "I will speak more slowly.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("voice status", "wake word kya hai", "voice lock status", "check voice settings"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.GET_VOICE_STATUS,
                directSpeechReply = "Checking voice status.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 14. FOCUS MODE & SCREEN TIME
        if (matchesAny(text, listOf("stop focus mode", "focus mode off", "focus mode band karo", "turn off focus mode", "end focus mode", "focus mode roko"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.STOP_FOCUS_MODE,
                directSpeechReply = "Focus mode turned off.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("focus mode", "focus mode on", "focus mode chalu karo", "start focus mode", "turn on focus mode"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.START_FOCUS_MODE,
                value = "30",
                directSpeechReply = "Starting 30-minute Focus Mode.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("screen time report", "screen time kitna hua", "aaj kitna phone chalaya", "usage stats", "screen time batao"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SCREEN_TIME_REPORT,
                directSpeechReply = "Generating screen time report.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 15. VOICE FILE MANAGEMENT ("send my last screenshot on WhatsApp")
        if (matchesAny(text, listOf("send my last screenshot on whatsapp", "last screenshot bhejo", "screenshot share karo", "whatsapp pe screenshot bhejo", "send latest screenshot"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SHARE_LAST_SCREENSHOT,
                target = "whatsapp",
                directSpeechReply = "Locating latest screenshot to share on WhatsApp.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 16. CAMERA AS EYES (Vision queries)
        if (matchesAny(text, listOf("what color shirt am i wearing", "what am i wearing", "what is in front of me", "what do you see", "camera se dekho", "dekho samne kya hai", "read this", "ye kya likha hai"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.CAMERA_VISION_QUERY,
                target = text,
                directSpeechReply = "Looking through camera.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 17. SUB-AI ORCHESTRATION (Image, Code)
        if (text.startsWith("generate an image of ") || text.startsWith("generate image of ") || text.startsWith("photo banao ") || text.startsWith("image banao ")) {
            val prompt = text
                .replace(Regex("^(generate an image of |generate image of |photo banao |image banao )"), "")
                .trim()
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.ORCHESTRATE_IMAGE,
                target = prompt,
                directSpeechReply = "Generating image inline: $prompt.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (text.startsWith("write code for ") || text.startsWith("generate code for ") || text.startsWith("code likho ")) {
            val idea = text
                .replace(Regex("^(write code for |generate code for |code likho )"), "")
                .trim()
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.ORCHESTRATE_CODE,
                target = idea,
                directSpeechReply = "Architecting and writing code for: $idea.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (text.startsWith("banao ek video ") || text.startsWith("ek video banao ") || text.startsWith("video banao ") ||
            text.startsWith("create a video about ") || text.startsWith("create a video on ") || text.startsWith("make a video about ") ||
            text.startsWith("generate video for ") || text.startsWith("generate a video of ")) {
            val topic = text
                .replace(Regex("^(banao ek video |ek video banao |video banao |create a video about |create a video on |make a video about |generate video for |generate a video of )"), "")
                .replace(Regex("(\\ske baare me|\\ske liye)$"), "")
                .trim()
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.ORCHESTRATE_VIDEO,
                target = topic,
                directSpeechReply = "Scene-by-scene video plan generate kar raha hoon for $topic.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 18. AI RECEPTIONIST TOGGLES
        if (matchesAny(text, listOf("turn on ai receptionist", "enable ai receptionist", "ai receptionist on karo", "ai receptionist chalu karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.ENABLE_RECEPTIONIST,
                directSpeechReply = "Enabling AI Receptionist mode.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("turn off ai receptionist", "disable ai receptionist", "ai receptionist off karo", "ai receptionist band karo"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.DISABLE_RECEPTIONIST,
                directSpeechReply = "Disabling AI Receptionist mode.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 19. QUICK SYSTEM QUERIES
        if (matchesAny(text, listOf("show audit log", "action log", "audit log", "security log", "view audit log", "audit ledger", "show log"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.SHOW_AUDIT_LOG,
                directSpeechReply = "Opening Action Audit Log.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("time kya hua", "time kya hua hai", "time batao", "what time is it", "current time", "samay kya hua"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.QUERY_TIME,
                directSpeechReply = "Checking current time.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
        if (matchesAny(text, listOf("battery kitni hai", "battery status", "battery percentage", "check battery", "battery kitna hai"))) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.QUERY_BATTERY,
                directSpeechReply = "Checking battery level.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // 14. APP LAUNCHING (e.g. "open youtube", "instagram chalao", "whatsapp kholo")
        val appToLaunch = extractAppToLaunch(text)
        if (appToLaunch != null) {
            return MaxFastPathResult(
                matched = true,
                intentType = MaxFastIntentType.LAUNCH_APP,
                target = appToLaunch,
                directSpeechReply = "Opening $appToLaunch.",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }

        // Not a fast-path command -> Route to Claude Tool Calling Brain
        return MaxFastPathResult(
            matched = false,
            latencyMs = System.currentTimeMillis() - startTime
        )
    }

    private fun matchesAny(text: String, patterns: List<String>): Boolean {
        for (pattern in patterns) {
            if (text == pattern || text.startsWith("$pattern ") || text.endsWith(" $pattern") || text.contains(" $pattern ")) {
                return true
            }
        }
        return false
    }

    private fun extractCallTarget(text: String): String? {
        val callPrefixes = listOf("call ", "phone ", "dial ", "make a call to ")
        for (prefix in callPrefixes) {
            if (text.startsWith(prefix)) {
                val target = text.removePrefix(prefix).trim()
                if (target.isNotBlank() && !isControlWord(target)) {
                    return target
                }
            }
        }

        val hindiCallRegex = Regex("""^(.+?)\s+ko\s+(?:call|phone)\s+(?:karo|lagao|milao)""")
        val match = hindiCallRegex.find(text)
        if (match != null) {
            val name = match.groupValues[1].trim()
            if (name.isNotBlank() && !isControlWord(name)) {
                return name
            }
        }

        return null
    }

    private fun extractNavigationDestination(text: String): String? {
        val prefixes = listOf("navigate to ", "directions to ", "take me to ", "route to ", "navigation to ")
        for (p in prefixes) {
            if (text.startsWith(p)) {
                val dest = text.removePrefix(p).trim()
                if (dest.isNotBlank()) return dest
            }
        }

        val hindiRegex = Regex("""^(.+?)\s+(?:ka rasta|ka route|chalo|chalna hai|chalo rasta dikhao)""")
        val match = hindiRegex.find(text)
        if (match != null) {
            val dest = match.groupValues[1].trim()
            if (dest.isNotBlank()) return dest
        }

        return null
    }

    private fun extractTimerSeconds(text: String): Int? {
        if (!text.contains("timer")) return null
        val minMatch = Regex("(\\d+)\\s*(?:minute|min|m|mint)").find(text)
        val secMatch = Regex("(\\d+)\\s*(?:second|sec|s)").find(text)
        var total = 0
        if (minMatch != null) {
            total += (minMatch.groupValues[1].toIntOrNull() ?: 0) * 60
        }
        if (secMatch != null) {
            total += (secMatch.groupValues[1].toIntOrNull() ?: 0)
        }
        if (total == 0) {
            val justDigits = Regex("(\\d+)").find(text)
            if (justDigits != null) {
                total = (justDigits.groupValues[1].toIntOrNull() ?: 5) * 60
            }
        }
        return if (total > 0) total else null
    }

    private fun extractAlarmTime(text: String): Pair<Int, Int>? {
        if (!text.contains("alarm") && !text.contains("uthana") && !text.contains("utha dena")) return null

        val timeColonMatch = Regex("(\\d{1,2}):(\\d{2})\\s*(am|pm)?").find(text)
        if (timeColonMatch != null) {
            var hour = timeColonMatch.groupValues[1].toIntOrNull() ?: return null
            val min = timeColonMatch.groupValues[2].toIntOrNull() ?: 0
            val ampm = timeColonMatch.groupValues[3]
            if (ampm == "pm" && hour < 12) hour += 12
            if (ampm == "am" && hour == 12) hour = 0
            return Pair(hour, min)
        }

        val bajeMatch = Regex("(\\d{1,2})\\s*(?:baje|bje|am|pm|o'clock)").find(text)
        if (bajeMatch != null) {
            var hour = bajeMatch.groupValues[1].toIntOrNull() ?: return null
            if (text.contains("shaam") || text.contains("raat") || text.contains("pm")) {
                if (hour in 1..11) hour += 12
            } else if (text.contains("subah") || text.contains("am")) {
                if (hour == 12) hour = 0
            }
            return Pair(hour, 0)
        }

        return null
    }

    private fun extractMusicQuery(text: String): Pair<String, String>? {
        if (!text.startsWith("play ") && !text.contains("gaana bajao") && !text.contains("song bajao") && !text.contains("music chalao") && !text.contains("chala do gaana")) {
            return null
        }

        val isSpotify = text.contains("spotify")
        val isYouTube = text.contains("youtube")
        val service = if (isSpotify) "spotify" else if (isYouTube) "youtube" else "auto"

        val cleaned = text
            .replace(Regex("(?i)^(play\\s+on\\s+spotify|play\\s+on\\s+youtube|play\\s+spotify|play\\s+youtube|play\\s+song|play\\s+music|play|gaana\\s+bajao|gaana\\s+chalao)"), "")
            .replace(Regex("(?i)(on\\s+spotify|on\\s+youtube|spotify\\s+par|youtube\\s+par|song|gaana)$"), "")
            .trim()

        val query = if (cleaned.isBlank()) "top songs" else cleaned
        return Pair(query, service)
    }

    private fun extractAppToLaunch(text: String): String? {
        val launchVerbs = listOf("open ", "launch ", "start ", "chalao ", "kholo ")

        for ((standardName, aliases) in APP_ALIASES) {
            for (alias in aliases) {
                for (verb in listOf("open ", "launch ", "start ")) {
                    if (text.startsWith("$verb$alias") || text == "$verb$alias") {
                        return standardName
                    }
                }
                for (suffix in listOf(" kholo", " chalao", " open karo", " start karo")) {
                    if (text.endsWith("$alias$suffix") || text == "$alias$suffix") {
                        return standardName
                    }
                }
                if (text == alias || text == "open $alias") {
                    return standardName
                }
            }
        }
        return null
    }

    private fun isControlWord(target: String): Boolean {
        val controls = listOf("cut", "reject", "answer", "back", "speaker", "mute", "off", "on")
        return controls.contains(target)
    }
}
