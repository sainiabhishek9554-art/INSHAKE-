package com.example.system

import android.util.Log
import java.util.regex.Pattern

/**
 * FastLaneAction: Strongly-typed on-device executable actions that
 * resolve and execute locally in sub-millisecond time (< 300ms from end of speech).
 */
sealed class FastLaneAction {
    abstract val languageCode: String

    data class OpenApp(
        val app: AppIndex.CachedApp,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class CallContact(
        val contactName: String,
        val phoneNumber: String,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class SendMessage(
        val app: String, // "whatsapp" or "sms"
        val recipientName: String,
        val phoneNumber: String?,
        val messageBody: String,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class SetAlarm(
        val hour: Int,
        val minute: Int,
        val label: String,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class SetTimer(
        val seconds: Int,
        val label: String,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class ToggleSetting(
        val toggleType: ToggleType,
        val targetState: Boolean? = null,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class MediaControl(
        val mediaType: MediaType,
        val query: String? = null,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class Navigation(
        val navType: NavType,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class Dismiss(
        val isHindi: Boolean,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class Clarify(
        val question: String,
        override val languageCode: String
    ) : FastLaneAction()

    data class SeeAndAnswer(
        val question: String,
        val preferFrontCamera: Boolean,
        override val languageCode: String
    ) : FastLaneAction()

    data class AppAutomation(
        val automationType: AppAutomationType,
        val argument: String? = null,
        val feedbackText: String,
        override val languageCode: String
    ) : FastLaneAction()
}

enum class AppAutomationType {
    LIKE,
    COMMENT,
    TYPE_AND_SEND,
    CLICK,
    SCROLL_DOWN,
    SCROLL_UP,
    PRESS_SEND
}

enum class ToggleType {
    TORCH,
    WIFI,
    BLUETOOTH,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    BRIGHTNESS,
    SILENT_MODE
}

enum class MediaType {
    PLAY,
    PAUSE,
    NEXT,
    PREVIOUS,
    STOP,
    PLAY_YOUTUBE
}

enum class NavType {
    BACK,
    HOME,
    RECENTS,
    SCROLL_DOWN,
    SCROLL_UP
}

sealed class RouteResult {
    data class FastLane(val action: FastLaneAction, val matchTimeMs: Long) : RouteResult()
    data class SlowLane(val reason: String, val query: String) : RouteResult()
}

/**
 * IntentRouter: High-speed local intent matcher.
 * Routes device control, app launching, calls, direct messaging, alarms, and toggles
 * immediately to the FAST LANE without waiting for network or LLM APIs.
 */
object IntentRouter {
    private const val TAG = "IntentRouter"

    // Composition keywords that indicate the user wants generative drafting, NOT verbatim dictation
    private val compositionKeywords = listOf(
        "polite", "professional", "formal", "compose", "draft", "batao kya likhu",
        "accha sa message", "ek message banao", "email draft", "suggest", "explain",
        "why", "how", "what is", "kya hai", "kyun", "kaise", "kya matlab", "who is",
        "weather", "taaza khabar", "news", "summarize", "kavita", "shayari", "poem"
    )

    fun route(rawQuery: String): RouteResult {
        val startTime = System.currentTimeMillis()
        val query = rawQuery.trim()
        val lower = query.lowercase()

        if (lower.isBlank()) {
            return RouteResult.SlowLane("Empty input", rawQuery)
        }

        val isHindi = isHindiOrHinglish(lower)
        val lang = if (isHindi) "hi" else "en"

        // 1. Check for DISMISS / SHUT DOWN Float Mode
        val dismissMatch = matchDismiss(lower, isHindi)
        if (dismissMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched DISMISS in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(dismissMatch, duration)
        }

        // 1b. Check for VISUAL QUESTIONS ("batao maine kis color ki shirt pehni hai", "yeh kya hai", "what am I holding")
        if (CameraVisionTool.isVisualQuestion(query)) {
            val duration = System.currentTimeMillis() - startTime
            val preferFront = CameraVisionTool.preferFrontCamera(query)
            Log.i(TAG, "[LANE: FAST] Matched SEE_AND_ANSWER in ${duration}ms: \"$query\" (preferFront=$preferFront)")
            return RouteResult.FastLane(
                FastLaneAction.SeeAndAnswer(
                    question = query,
                    preferFrontCamera = preferFront,
                    languageCode = lang
                ),
                duration
            )
        }

        // 2. Check for NAVIGATION actions (Back, Home, Recents, Scroll)
        val navMatch = matchNavigation(lower, isHindi, lang)
        if (navMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched NAVIGATION (${navMatch.navType}) in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(navMatch, duration)
        }

        // 3. Check for HARDWARE & SYSTEM TOGGLES (Torch, Wifi, Bluetooth, Volume, Brightness, Silent)
        val toggleMatch = matchToggle(lower, isHindi, lang)
        if (toggleMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched TOGGLE (${toggleMatch.toggleType}) in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(toggleMatch, duration)
        }

        // 4. Check for MEDIA CONTROLS (Play, Pause, Next, Previous, Stop, YouTube Playback)
        val mediaMatch = matchMedia(lower, query, isHindi, lang)
        if (mediaMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched MEDIA (${mediaMatch.mediaType}) in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(mediaMatch, duration)
        }

        // 5. Check for ALARM / TIMER
        val alarmMatch = matchAlarmOrTimer(lower, query, isHindi, lang)
        if (alarmMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched ALARM/TIMER in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(alarmMatch, duration)
        }

        // 6. Check for CALL intent ("call Dad", "Ravi ko call karo", "phone lagao Mom")
        val callMatch = matchCall(lower, query, isHindi, lang)
        if (callMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched CALL in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(callMatch, duration)
        }

        // 7. Check for SEND MESSAGE / WHATSAPP (Dictated message vs Composed message)
        val messageMatch = matchMessage(lower, query, isHindi, lang)
        if (messageMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched SEND_MESSAGE in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(messageMatch, duration)
        }

        // 8. Check for OPEN APP ("open whatsapp", "chrome kholo", "instagram open karo")
        val appMatch = matchOpenApp(lower, query, isHindi, lang)
        if (appMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched OPEN_APP in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(appMatch, duration)
        }

        // 9. Check for ON-SCREEN APP AUTOMATION (Like, Comment, Type & Send, Click, Send)
        val automationMatch = matchAppAutomation(lower, query, isHindi, lang)
        if (automationMatch != null) {
            val duration = System.currentTimeMillis() - startTime
            Log.i(TAG, "[LANE: FAST] Matched APP_AUTOMATION (${automationMatch.automationType}) in ${duration}ms: \"$query\"")
            return RouteResult.FastLane(automationMatch, duration)
        }

        // 10. Fallthrough to SLOW LANE for reasoning, knowledge, LLM composition, conversation
        val duration = System.currentTimeMillis() - startTime
        Log.i(TAG, "[LANE: SLOW] Forwarding to API in ${duration}ms. Reason: Open query/LLM task: \"$query\"")
        return RouteResult.SlowLane("Open query / Reasoning needed", rawQuery)
    }

    private fun matchAppAutomation(lower: String, query: String, isHindi: Boolean, lang: String): FastLaneAction.AppAutomation? {
        val clean = lower.trim()

        // LIKE / HEART / UPVOTE
        val isLike = clean == "like" || clean == "like this" || clean == "like post" || clean == "like video" ||
                clean == "like it" || clean == "heart" || clean == "love this" || clean == "thumbs up" ||
                clean == "double tap" || clean == "like karo" || clean == "like kar do" || clean == "pasand karo" ||
                clean == "is post ko like karo" || clean == "video like karo" || clean == "reel like karo" ||
                clean == "like reel"

        if (isLike) {
            val fb = if (isHindi) "Post like kar raha hoon..." else "Liking post..."
            return FastLaneAction.AppAutomation(AppAutomationType.LIKE, null, fb, lang)
        }

        // COMMENT
        val isComment = clean.startsWith("comment ") || clean.startsWith("write comment ") ||
                clean.startsWith("post comment ") || clean.startsWith("comment karo ") || clean.contains("comment karo ki ") ||
                clean == "comment" || clean == "comment karo"

        if (isComment) {
            val commentText = clean
                .removePrefix("write comment that ")
                .removePrefix("write comment ")
                .removePrefix("post comment ")
                .removePrefix("comment karo ki ")
                .removePrefix("comment karo ")
                .removePrefix("comment ")
                .replace(" comment karo", "")
                .trim()
                .ifBlank { "Great post! 🔥" }
            val fb = if (isHindi) "Comment post kar raha hoon..." else "Posting comment: $commentText..."
            return FastLaneAction.AppAutomation(AppAutomationType.COMMENT, commentText, fb, lang)
        }

        // TYPE & SEND / MESSAGE
        val isTypeAndSend = (clean.startsWith("type ") && (clean.contains(" and send") || clean.contains(" aur bhejo"))) ||
                clean.startsWith("type ") || (clean.startsWith("send message ") && !clean.contains(" to ")) ||
                (clean.startsWith("message ") && !clean.contains(" to "))

        if (isTypeAndSend) {
            val msgText = clean
                .removePrefix("type ")
                .removePrefix("send message ")
                .removePrefix("message ")
                .replace(" and send", "")
                .replace(" aur bhejo", "")
                .replace(" bhejo", "")
                .trim()
                .ifBlank { "Hello!" }
            val fb = if (isHindi) "Message bhej raha hoon..." else "Sending message..."
            return FastLaneAction.AppAutomation(AppAutomationType.TYPE_AND_SEND, msgText, fb, lang)
        }

        // PRESS SEND
        if (clean == "send" || clean == "press send" || clean == "send karo" || clean == "send button dabao" || clean == "post this") {
            val fb = if (isHindi) "Send dabaya..." else "Pressing send..."
            return FastLaneAction.AppAutomation(AppAutomationType.PRESS_SEND, null, fb, lang)
        }

        // CLICK / TAP ELEMENT
        val isClick = clean.startsWith("click ") || clean.startsWith("tap ") || clean.startsWith("press ") ||
                clean.startsWith("dabao ") || clean.endsWith(" par click karo") || clean.endsWith(" dabao")

        if (isClick) {
            val target = clean
                .removePrefix("click on ")
                .removePrefix("click ")
                .removePrefix("tap on ")
                .removePrefix("tap ")
                .removePrefix("press on ")
                .removePrefix("press ")
                .removePrefix("dabao ")
                .replace(" par click karo", "")
                .replace(" click karo", "")
                .replace(" dabao", "")
                .trim()
            if (target.isNotBlank()) {
                val fb = if (isHindi) "'$target' par click kar raha hoon..." else "Clicking '$target'..."
                return FastLaneAction.AppAutomation(AppAutomationType.CLICK, target, fb, lang)
            }
        }

        return null
    }

    private fun matchDismiss(lower: String, isHindi: Boolean): FastLaneAction.Dismiss? {
        val clean = lower
            .replace(Regex("^(hey\\s+inshake|ok\\s+inshake|inshake|please|kripya|bhai|yaar|ab|zara|sun|suno)\\s+"), "")
            .replace(Regex("\\s+(inshake|please|bhai|yaar|ab|zara)$"), "")
            .trim()

        // Exclude specific targets like torch, music, alarm, wifi, bluetooth from dismissing float mode
        val hasSpecificTarget = clean.contains("torch") || clean.contains("flashlight") ||
                clean.contains("batti") || clean.contains("gaana") || clean.contains("music") ||
                clean.contains("song") || clean.contains("alarm") || clean.contains("timer") ||
                clean.contains("call") || clean.contains("bluetooth") || clean.contains("wifi") ||
                clean.contains("brightness")
        if (hasSpecificTarget) return null

        val dismissPhrases = listOf(
            // English phrases
            "shut down", "shutdown", "stop", "go away", "close this", "close",
            "turn off float mode", "turn off floating mode", "stop float mode", "stop floating mode",
            "close float mode", "exit float mode", "dismiss", "exit", "close overlay", "sleep",
            "go to sleep", "goodbye", "bye", "bye bye", "quit", "stop listening",
            // Hindi / Hinglish phrases
            "band ho jao", "band ho ja", "band karo", "band kro", "band kar do", "band kar de",
            "band kar", "band kr do", "band kr de", "band kr", "chup ho jao", "chup ho ja",
            "chup raho", "chup kar", "chup kro", "chup", "hat jao", "hat ja", "hatao", "hata do",
            "gayab ho jao", "chale jao", "alvida", "ruk jao", "bas karo", "bas kro", "bas ho gaya",
            "bas", "so jao", "tata", "khatam karo", "khatam kro", "float mode band karo",
            "float mode band kro", "overlay band karo", "overlay band kro"
        )

        val matches = dismissPhrases.any { phrase ->
            clean == phrase || clean == "$phrase na" || clean == "ab $phrase" ||
            clean.startsWith("$phrase ") || clean.endsWith(" $phrase")
        }

        if (matches) {
            val feedback = if (isHindi) "Float mode band kar raha hoon. Alvida!" else "Deactivating float mode. Goodbye!"
            return FastLaneAction.Dismiss(isHindi = isHindi, feedbackText = feedback, languageCode = if (isHindi) "hi" else "en")
        }
        return null
    }

    private fun matchNavigation(lower: String, isHindi: Boolean, lang: String): FastLaneAction.Navigation? {
        // BACK
        if (lower == "back" || lower == "go back" || lower == "back jao" || lower == "peeche jao" || lower == "back karo") {
            val fb = if (isHindi) "Peeche jaa rahe hain." else "Going back."
            return FastLaneAction.Navigation(NavType.BACK, fb, lang)
        }
        // HOME
        if (lower == "home" || lower == "go home" || lower == "home screen" || lower == "home screen par jao" || lower == "home jao") {
            val fb = if (isHindi) "Home screen par jaa rahe hain." else "Going to home screen."
            return FastLaneAction.Navigation(NavType.HOME, fb, lang)
        }
        // RECENTS
        if (lower == "recents" || lower == "recent apps" || lower == "recent apps dikhao" || lower == "recents kholo" || lower == "switch app") {
            val fb = if (isHindi) "Recent apps khol raha hoon." else "Opening recent apps."
            return FastLaneAction.Navigation(NavType.RECENTS, fb, lang)
        }
        // SCROLL
        if (lower.contains("scroll down") || lower.contains("neeche scroll") || lower.contains("scroll neeche")) {
            val fb = if (isHindi) "Neeche scroll kar raha hoon." else "Scrolling down."
            return FastLaneAction.Navigation(NavType.SCROLL_DOWN, fb, lang)
        }
        if (lower.contains("scroll up") || lower.contains("upar scroll") || lower.contains("scroll upar")) {
            val fb = if (isHindi) "Upar scroll kar raha hoon." else "Scrolling up."
            return FastLaneAction.Navigation(NavType.SCROLL_UP, fb, lang)
        }
        return null
    }

    private fun matchToggle(lower: String, isHindi: Boolean, lang: String): FastLaneAction.ToggleSetting? {
        // TORCH / FLASHLIGHT
        if (lower.contains("torch") || lower.contains("flashlight") || lower.contains("batti")) {
            val isOff = lower.contains("off") || lower.contains("band") || lower.contains("bujha") || lower.contains("bujhao")
            val target = !isOff
            val fb = if (target) {
                if (isHindi) "Torch chalu kar diya hai." else "Flashlight turned on."
            } else {
                if (isHindi) "Torch band kar diya hai." else "Flashlight turned off."
            }
            return FastLaneAction.ToggleSetting(ToggleType.TORCH, target, fb, lang)
        }

        // WIFI
        if (lower.contains("wifi") || lower.contains("wi-fi")) {
            val isOff = lower.contains("off") || lower.contains("band")
            val target = if (isOff) false else if (lower.contains("on") || lower.contains("chalu")) true else null
            val fb = if (isHindi) "Wi-Fi settings khol raha hoon." else "Opening Wi-Fi settings."
            return FastLaneAction.ToggleSetting(ToggleType.WIFI, target, fb, lang)
        }

        // BLUETOOTH
        if (lower.contains("bluetooth")) {
            val isOff = lower.contains("off") || lower.contains("band")
            val target = if (isOff) false else if (lower.contains("on") || lower.contains("chalu")) true else null
            val fb = if (isHindi) "Bluetooth settings khol raha hoon." else "Opening Bluetooth settings."
            return FastLaneAction.ToggleSetting(ToggleType.BLUETOOTH, target, fb, lang)
        }

        // VOLUME
        if (lower.contains("volume") || lower.contains("aawaz") || lower.contains("aawaaz") || lower.contains("sound")) {
            if (lower.contains("up") || lower.contains("badhao") || lower.contains("increase") || lower.contains("tez")) {
                val fb = if (isHindi) "Aawaz badha di gayi hai." else "Volume increased."
                return FastLaneAction.ToggleSetting(ToggleType.VOLUME_UP, null, fb, lang)
            }
            if (lower.contains("down") || lower.contains("kam") || lower.contains("decrease") || lower.contains("ghatao")) {
                val fb = if (isHindi) "Aawaz kam kar di gayi hai." else "Volume decreased."
                return FastLaneAction.ToggleSetting(ToggleType.VOLUME_DOWN, null, fb, lang)
            }
            if (lower.contains("mute") || lower.contains("chup") || lower.contains("silent")) {
                val fb = if (isHindi) "Phone silent kar diya hai." else "Muting audio."
                return FastLaneAction.ToggleSetting(ToggleType.VOLUME_MUTE, null, fb, lang)
            }
        }

        // SILENT / DND
        if (lower == "silent mode" || lower.contains("silent kar") || lower.contains("silent mode on") || lower.contains("do not disturb") || lower.contains("dnd on")) {
            val fb = if (isHindi) "Silent mode sakriya kar diya hai." else "Silent mode enabled."
            return FastLaneAction.ToggleSetting(ToggleType.SILENT_MODE, true, fb, lang)
        }

        // BRIGHTNESS
        if (lower.contains("brightness") || lower.contains("roshni")) {
            val fb = if (isHindi) "Display settings khol raha hoon." else "Opening display brightness settings."
            return FastLaneAction.ToggleSetting(ToggleType.BRIGHTNESS, null, fb, lang)
        }

        return null
    }

    private fun matchMedia(lower: String, query: String, isHindi: Boolean, lang: String): FastLaneAction.MediaControl? {
        // Specific YouTube playback query
        if (lower.contains("on youtube") || lower.contains("youtube par") || lower.startsWith("play ") || lower.contains("gaana bajao") || lower.contains("song bajao")) {
            if (lower.contains("pause") || lower.contains("stop") || lower.contains("roko")) {
                // Not a new play request
            } else {
                val cleaned = query
                    .replace(Regex("(?i)^(play\\s+on\\s+youtube|play\\s+youtube|play\\s+song|play\\s+bhajan|play|youtube\\s+par\\s+chalao|youtube\\s+chalao|gaana\\s+bajao|gaana\\s+chalao)"), "")
                    .replace(Regex("(?i)(on\\s+youtube|youtube\\s+par|song|gaana)$"), "")
                    .trim()
                val targetQuery = if (cleaned.isBlank()) "songs" else cleaned
                val fb = if (isHindi) "YouTube par $targetQuery chala raha hoon." else "Playing $targetQuery on YouTube."
                return FastLaneAction.MediaControl(MediaType.PLAY_YOUTUBE, targetQuery, fb, lang)
            }
        }

        // Exact playback controls
        if (lower == "pause" || lower == "pause music" || lower == "gaana roko" || lower == "music pause" || lower == "stop music") {
            val fb = if (isHindi) "Gaana rok diya gaya hai." else "Music paused."
            return FastLaneAction.MediaControl(MediaType.PAUSE, null, fb, lang)
        }
        if (lower == "play" || lower == "resume" || lower == "resume music" || lower == "gaana chalao" || lower == "music chalao") {
            val fb = if (isHindi) "Music shuru kar raha hoon." else "Resuming playback."
            return FastLaneAction.MediaControl(MediaType.PLAY, null, fb, lang)
        }
        if (lower == "next" || lower == "next song" || lower == "agla gaana" || lower == "next track") {
            val fb = if (isHindi) "Agla gaana chala raha hoon." else "Skipping to next track."
            return FastLaneAction.MediaControl(MediaType.NEXT, null, fb, lang)
        }
        if (lower == "previous" || lower == "previous song" || lower == "pichla gaana" || lower == "prev track") {
            val fb = if (isHindi) "Pichla gaana chala raha hoon." else "Playing previous track."
            return FastLaneAction.MediaControl(MediaType.PREVIOUS, null, fb, lang)
        }
        if (lower == "stop" || lower == "band karo music") {
            val fb = if (isHindi) "Playback band kar diya gaya hai." else "Playback stopped."
            return FastLaneAction.MediaControl(MediaType.STOP, null, fb, lang)
        }

        return null
    }

    private fun matchAlarmOrTimer(lower: String, query: String, isHindi: Boolean, lang: String): FastLaneAction? {
        // TIMER
        if (lower.contains("timer")) {
            val minutesMatch = Regex("(\\d+)\\s*(?:minute|min|m|mint)").find(lower)
            val secondsMatch = Regex("(\\d+)\\s*(?:second|sec|s)").find(lower)
            var totalSeconds = 0
            if (minutesMatch != null) {
                totalSeconds += (minutesMatch.groupValues[1].toIntOrNull() ?: 0) * 60
            }
            if (secondsMatch != null) {
                totalSeconds += (secondsMatch.groupValues[1].toIntOrNull() ?: 0)
            }
            if (totalSeconds == 0) {
                val justDigits = Regex("(\\d+)").find(lower)
                if (justDigits != null) {
                    totalSeconds = (justDigits.groupValues[1].toIntOrNull() ?: 5) * 60
                }
            }
            if (totalSeconds > 0) {
                val mins = totalSeconds / 60
                val fb = if (isHindi) "$mins minute ka timer laga diya hai." else "Setting timer for $mins minutes."
                return FastLaneAction.SetTimer(totalSeconds, "INSHAKE Timer", fb, lang)
            }
        }

        // ALARM
        if (lower.contains("alarm") || lower.contains("uthana") || lower.contains("utha dena")) {
            // Check time specifications
            var hour = -1
            var minute = 0

            // Match e.g. "6:30", "7:45"
            val timeColonMatch = Regex("(\\d{1,2}):(\\d{2})\\s*(am|pm)?").find(lower)
            if (timeColonMatch != null) {
                hour = timeColonMatch.groupValues[1].toIntOrNull() ?: -1
                minute = timeColonMatch.groupValues[2].toIntOrNull() ?: 0
                val ampm = timeColonMatch.groupValues[3]
                if (ampm == "pm" && hour < 12) hour += 12
                if (ampm == "am" && hour == 12) hour = 0
            } else {
                // Match e.g. "7 baje", "subah 6 baje", "8 am", "7 pm"
                val bajeMatch = Regex("(\\d{1,2})\\s*(?:baje|bje|am|pm|o'clock)").find(lower)
                if (bajeMatch != null) {
                    hour = bajeMatch.groupValues[1].toIntOrNull() ?: -1
                    if (lower.contains("shaam") || lower.contains("raat") || lower.contains("pm")) {
                        if (hour in 1..11) hour += 12
                    } else if (lower.contains("subah") || lower.contains("am")) {
                        if (hour == 12) hour = 0
                    }
                }
            }

            if (hour in 0..23) {
                val formattedTime = String.format("%02d:%02d", hour, minute)
                val fb = if (isHindi) "$formattedTime baje ka alarm laga diya gaya hai." else "Alarm set for $formattedTime."
                return FastLaneAction.SetAlarm(hour, minute, "INSHAKE Alarm", fb, lang)
            }
        }

        return null
    }

    private fun matchCall(lower: String, query: String, isHindi: Boolean, lang: String): FastLaneAction? {
        val isCallQuery = lower.startsWith("call ") || lower.startsWith("dial ") ||
                lower.contains(" ko call") || lower.contains(" ko phone") ||
                lower.endsWith(" call karo") || lower.endsWith(" phone lagao") ||
                lower.startsWith("phone lagao") || lower.startsWith("call lagao")

        if (!isCallQuery) return null

        // Extract raw contact target
        val cleaned = lower
            .replace(Regex("(?i)^(call\\s+to|call|dial|phone\\s+lagao|call\\s+lagao)\\s+"), "")
            .replace(Regex("(?i)\\s+(ko\\s+call\\s+karo|ko\\s+phone\\s+lagao|ko\\s+call|ko\\s+phone|call\\s+karo|phone\\s+lagao)$"), "")
            .trim()

        if (cleaned.isBlank()) return null

        // 1. Direct phone number
        if (cleaned.matches(Regex("^[+0-9\\-\\s]{3,}$"))) {
            val number = cleaned.replace(Regex("[^0-9+]"), "")
            val fb = if (isHindi) "$number par call lagaya ja raha hai." else "Calling $number."
            return FastLaneAction.CallContact(number, number, fb, lang)
        }

        // 2. Lookup in pre-cached ContactIndex
        val candidates = ContactIndex.findCandidates(cleaned, limit = 3)
        if (candidates.isEmpty()) {
            // Check single findContact fallback
            val (singleMatch, score) = ContactIndex.findContact(cleaned)
            if (singleMatch != null && score >= 0.70f) {
                val fb = if (isHindi) "${singleMatch.name} ko call lagaya ja raha hai." else "Calling ${singleMatch.name}."
                return FastLaneAction.CallContact(singleMatch.name, singleMatch.phoneNumber, fb, lang)
            }
            // Low confidence -> Fallthrough to slow lane
            return null
        }

        // If top 2 candidates are very close in score (e.g. "Ravi Office" vs "Ravi Personal") -> Clarify locally!
        if (candidates.size >= 2) {
            val c1 = candidates[0]
            val c2 = candidates[1]
            if (c1.second < 0.95f && Math.abs(c1.second - c2.second) < 0.12f) {
                val question = if (isHindi) {
                    "Aap ${c1.first.name} ya ${c2.first.name} ko call karna chahte hain?"
                } else {
                    "Did you mean ${c1.first.name} or ${c2.first.name}?"
                }
                return FastLaneAction.Clarify(question, lang)
            }
        }

        val best = candidates.first().first
        val fb = if (isHindi) "${best.name} ko call lagaya ja raha hai." else "Calling ${best.name}."
        return FastLaneAction.CallContact(best.name, best.phoneNumber, fb, lang)
    }

    private fun matchMessage(lower: String, query: String, isHindi: Boolean, lang: String): FastLaneAction? {
        // Check if query is about messaging
        val isMessageIntent = lower.contains("message") || lower.contains("sms") || lower.contains("whatsapp") || lower.contains("text to ")

        if (!isMessageIntent) return null

        // Check if user is asking to COMPOSE / REASON -> forward to slow lane
        if (compositionKeywords.any { lower.contains(it) }) {
            Log.i(TAG, "Message query contains composition keyword -> forwarding to slow lane")
            return null
        }

        val targetApp = if (lower.contains("whatsapp")) "whatsapp" else "sms"

        // Pattern 1: English dictated ("message Dad saying I will be late", "send message to Ravi that I reached")
        val sayingIdx = lower.indexOf("saying ")
        val thatIdx = lower.indexOf("that ")
        val msgStart = if (sayingIdx != -1) sayingIdx + 7 else if (thatIdx != -1) thatIdx + 5 else -1

        if (msgStart != -1 && msgStart < query.length) {
            val body = query.substring(msgStart).trim()
            val prefix = query.substring(0, msgStart).lowercase()
            val toIdx = prefix.indexOf("to ")
            val contactRaw = if (toIdx != -1) {
                prefix.substring(toIdx + 3).replace("saying", "").replace("that", "").trim()
            } else {
                prefix.replace(Regex("(?i)^(message|whatsapp|sms|send\\s+message\\s+to|send\\s+a\\s+message\\s+to)\\s+"), "").replace("saying", "").replace("that", "").trim()
            }

            val (contact, _) = ContactIndex.findContact(contactRaw)
            val recipientName = contact?.name ?: contactRaw
            val phone = contact?.phoneNumber

            val fb = if (isHindi) "$recipientName ko message bhej raha hoon: \"$body\"" else "Sending message to $recipientName: \"$body\""
            return FastLaneAction.SendMessage(targetApp, recipientName, phone, body, fb, lang)
        }

        // Pattern 2: Hindi/Hinglish dictated ("Ravi ko message bhejo ki main aa raha hoon", "Mom ko whatsapp karo ki pahunch gaya")
        val kiIdx = lower.indexOf(" ki ")
        val koIdx = lower.indexOf(" ko ")

        if (kiIdx != -1 && kiIdx + 4 < query.length) {
            val body = query.substring(kiIdx + 4).trim()
            val beforeKi = query.substring(0, kiIdx)

            val contactRaw = if (koIdx != -1 && koIdx < kiIdx) {
                beforeKi.substring(0, koIdx)
                    .replace(Regex("(?i)^(send|message|whatsapp|sms|text)\\s+"), "")
                    .trim()
            } else {
                beforeKi.replace(Regex("(?i)^(send\\s+message\\s+to|message|whatsapp|sms)\\s+"), "").trim()
            }

            val (contact, _) = ContactIndex.findContact(contactRaw)
            val recipientName = contact?.name ?: contactRaw
            val phone = contact?.phoneNumber

            val fb = if (isHindi) "$recipientName ko message bhej raha hoon: \"$body\"" else "Sending message to $recipientName: \"$body\""
            return FastLaneAction.SendMessage(targetApp, recipientName, phone, body, fb, lang)
        }

        // If no dictated body was found (e.g. "open whatsapp and message Ravi"), allow open app or contact chat
        if (koIdx != -1) {
            val contactRaw = query.substring(0, koIdx)
                .replace(Regex("(?i)^(send|message|whatsapp|sms|text)\\s+"), "")
                .trim()
            val (contact, score) = ContactIndex.findContact(contactRaw)
            if (contact != null && score >= 0.70f) {
                val fb = if (isHindi) "${contact.name} ke liye message tayar kar raha hoon." else "Drafting message for ${contact.name}."
                return FastLaneAction.SendMessage(targetApp, contact.name, contact.phoneNumber, "", fb, lang)
            }
        }

        return null
    }

    private fun matchOpenApp(lower: String, query: String, isHindi: Boolean, lang: String): FastLaneAction.OpenApp? {
        val isOpenPattern = lower.startsWith("open ") || lower.startsWith("launch ") || lower.startsWith("start ") ||
                lower.startsWith("kholo ") || lower.startsWith("chalao ") ||
                lower.endsWith(" kholo") || lower.endsWith(" open karo") || lower.endsWith(" open kar do") ||
                lower.endsWith(" chalao") || lower.contains(" app kholo") || lower.contains(" app open karo")

        if (!isOpenPattern) return null

        val (app, score) = AppIndex.findApp(lower)
        if (app != null && score >= 0.70f) {
            val fb = if (isHindi) "${app.label} khol raha hoon." else "Opening ${app.label}."
            return FastLaneAction.OpenApp(app, fb, lang)
        }

        return null
    }

    fun isHindiOrHinglish(text: String): Boolean {
        if (text.any { it in '\u0900'..'\u097F' }) return true
        val hindiMarkers = listOf(
            "kholo", "chalao", "bhejo", "lagao", "karo", "karna", "batao", "sunao", "suno",
            "kaise", "kya", "kyun", "kab", "kahan", "hai", "hain", "tha", "mera", "meri", "mere",
            "nahi", "haan", "theek", "shukriya", "dhanyawad", "namaste", "aap", "tum", "mujhe",
            "band", "chalu", "batti", "gaana", "aawaz", "uthana", "ghadi", "hukum", "ladley",
            "yaar", "bhai", "isko", "iska", "ye", "yeh", "woh", "ab", "kardo", "baat", "cheez",
            "dekh", "bolo", "bolna", "raha", "rahe", "rahi"
        )
        val tokens = text.lowercase().split(Regex("\\s+"))
        return tokens.any { hindiMarkers.contains(it) }
    }
}
