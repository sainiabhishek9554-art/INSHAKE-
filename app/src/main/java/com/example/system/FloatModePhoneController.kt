package com.example.system

import android.content.Context
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.example.system.max.accessibility.MaxAccessibilityNodeLookupEngine
import com.example.system.max.accessibility.MaxNodeLookupRequest
import com.example.system.max.accessibility.MaxScreenActionDriver
import com.example.system.max.accessibility.MaxScreenReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Result of an app automation action triggered via Float Mode.
 */
data class FloatControlResult(
    val success: Boolean,
    val action: String,
    val feedbackText: String,
    val targetApp: String,
    val speechText: String
)

/**
 * FloatModePhoneController:
 * Core automation engine that drives hands-free interaction with ANY Android app
 * running beneath the floating overlay (Instagram, WhatsApp, YouTube, Telegram, Twitter/X, Chrome, etc.).
 *
 * Provides specialized, robust execution for:
 * - ❤️ Liking / Favoriting / Thumbs-up
 * - 💬 Commenting on posts, reels, and videos
 * - ✉️ Typing and sending messages / chats
 * - 🎯 Clicking buttons, links, and UI elements by natural commands
 * - 📜 Scrolling feeds and pages
 * - 🚀 Pressing Send / Post / Share
 */
class FloatModePhoneController(private val context: Context) {

    companion object {
        private const val TAG = "FloatModePhoneCtrl"

        @Volatile
        private var instance: FloatModePhoneController? = null

        fun getInstance(context: Context): FloatModePhoneController {
            return instance ?: synchronized(this) {
                instance ?: FloatModePhoneController(context.applicationContext).also { instance = it }
            }
        }
    }

    /**
     * Resolves human-readable name of foreground app based on package.
     */
    fun getForegroundAppName(): String {
        val pkg = InshakeAccessibilityService.currentScreenContext.value.packageName
        if (pkg.isBlank()) return "Active App"
        return when {
            pkg.contains("instagram", ignoreCase = true) -> "Instagram"
            pkg.contains("whatsapp", ignoreCase = true) -> "WhatsApp"
            pkg.contains("youtube", ignoreCase = true) -> "YouTube"
            pkg.contains("telegram", ignoreCase = true) -> "Telegram"
            pkg.contains("twitter", ignoreCase = true) || pkg.contains("x.android", ignoreCase = true) -> "Twitter / X"
            pkg.contains("chrome", ignoreCase = true) -> "Chrome"
            pkg.contains("facebook", ignoreCase = true) -> "Facebook"
            pkg.contains("reddit", ignoreCase = true) -> "Reddit"
            pkg.contains("messaging", ignoreCase = true) || pkg.contains("mms", ignoreCase = true) -> "Messages"
            pkg.contains("spotify", ignoreCase = true) -> "Spotify"
            pkg.contains("linkedin", ignoreCase = true) -> "LinkedIn"
            pkg.contains("snapchat", ignoreCase = true) -> "Snapchat"
            pkg.contains("tiktok", ignoreCase = true) -> "TikTok"
            pkg.contains("settings", ignoreCase = true) -> "Settings"
            else -> {
                try {
                    val pm = context.packageManager
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                } catch (_: Exception) {
                    pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                }
            }
        }
    }

    /**
     * Verifies that Accessibility Service is currently active.
     */
    fun isAccessibilityActive(): Boolean {
        return InshakeAccessibilityService.instance != null
    }

    /**
     * 1. LIKE / HEART / THUMBS-UP
     * Clicks the like/heart button or dispatches a double-tap gesture on video/feed.
     */
    suspend fun likeCurrentPost(isHindi: Boolean = false): FloatControlResult = withContext(Dispatchers.Default) {
        val appName = getForegroundAppName()
        val service = InshakeAccessibilityService.instance

        if (service == null) {
            val speech = if (isHindi) {
                "Apps ko like karne ke liye pehle Accessibility permission enable kijiye."
            } else {
                "Please enable Accessibility permission to like posts on $appName."
            }
            InshakeAccessibilityService.openAccessibilitySettings(context)
            return@withContext FloatControlResult(
                success = false,
                action = "LIKE",
                feedbackText = "⚠️ Accessibility Permission Required",
                targetApp = appName,
                speechText = speech
            )
        }

        val root = try { service.rootInActiveWindow } catch (e: Exception) { null }

        // Strategy A: Scan for like / heart / favorite / upvote nodes
        var targetLikeNode: AccessibilityNodeInfo? = null

        fun searchLike(node: AccessibilityNodeInfo?) {
            if (node == null || targetLikeNode != null) return
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val id = node.viewIdResourceName?.lowercase() ?: ""
            val text = node.text?.toString()?.lowercase() ?: ""

            val isLikeTarget = desc.contains("like") || desc.contains("heart") ||
                    desc.contains("thumbs up") || desc.contains("upvote") || desc.contains("favorite") ||
                    desc.contains("love") || desc.contains("pasand") ||
                    id.contains("like") || id.contains("heart") || id.contains("thumb_up") || id.contains("upvote") ||
                    (text == "like" || text == "liked" || text == "heart")

            if (isLikeTarget && (node.isClickable || node.parent?.isClickable == true)) {
                targetLikeNode = if (node.isClickable) node else node.parent
                return
            }

            for (i in 0 until node.childCount) {
                searchLike(node.getChild(i))
            }
        }

        if (root != null) {
            searchLike(root)
        }

        if (targetLikeNode != null) {
            val clicked = InshakeAccessibilityService.clickNodePaced(targetLikeNode)
            if (clicked) {
                val fb = "❤️ Liked post on $appName"
                val speech = if (isHindi) "$appName par post like kar diya." else "Liked post on $appName."
                return@withContext FloatControlResult(true, "LIKE", fb, appName, speech)
            }
        }

        // Strategy B: If button not found, perform centered double-tap (universal like for Reels / Shorts / Feed)
        val doubleTapped = InshakeAccessibilityService.performCenterDoubleTap()
        if (doubleTapped) {
            delay(300)
            val fb = "❤️ Double-tapped to like on $appName"
            val speech = if (isHindi) "$appName par double-tap karke like kar diya." else "Double-tapped to like on $appName."
            return@withContext FloatControlResult(true, "LIKE", fb, appName, speech)
        }

        return@withContext FloatControlResult(
            success = false,
            action = "LIKE",
            feedbackText = "Could not locate like button on $appName",
            targetApp = appName,
            speechText = if (isHindi) "$appName par like button nahi mila." else "Could not find like button on $appName."
        )
    }

    /**
     * 2. COMMENT ON POST / VIDEO
     * Locates comment icon/field, types comment text, and clicks post/send.
     */
    suspend fun postComment(commentText: String, isHindi: Boolean = false): FloatControlResult = withContext(Dispatchers.Default) {
        val appName = getForegroundAppName()
        val service = InshakeAccessibilityService.instance

        if (service == null) {
            val speech = if (isHindi) "Comment karne ke liye Accessibility permission grant karein." else "Please enable Accessibility permission to comment on $appName."
            InshakeAccessibilityService.openAccessibilitySettings(context)
            return@withContext FloatControlResult(false, "COMMENT", "⚠️ Accessibility Required", appName, speech)
        }

        val root = try { service.rootInActiveWindow } catch (e: Exception) { null }

        // Step 1: Check if editable comment field is already open
        var editableNode = InshakeAccessibilityService.findFirstEditableNode(root)

        // Step 2: If not open, search for comment button to open comments bottom sheet
        if (editableNode == null && root != null) {
            var commentBtn: AccessibilityNodeInfo? = null

            fun searchCommentBtn(node: AccessibilityNodeInfo?) {
                if (node == null || commentBtn != null) return
                val desc = node.contentDescription?.toString()?.lowercase() ?: ""
                val id = node.viewIdResourceName?.lowercase() ?: ""
                val text = node.text?.toString()?.lowercase() ?: ""

                val isCommentTarget = (desc.contains("comment") || desc.contains("add a comment") || desc.contains("tippani")) ||
                        (id.contains("comment") || id.contains("btn_comment")) ||
                        (text.contains("comment") || text.contains("add a comment"))

                if (isCommentTarget && (node.isClickable || node.parent?.isClickable == true)) {
                    commentBtn = if (node.isClickable) node else node.parent
                    return
                }

                for (i in 0 until node.childCount) {
                    searchCommentBtn(node.getChild(i))
                }
            }

            searchCommentBtn(root)

            if (commentBtn != null) {
                InshakeAccessibilityService.clickNodePaced(commentBtn)
                delay(650) // Allow comments panel/bottomsheet to slide in
            } else {
                // Try scrolling once forward
                InshakeAccessibilityService.scrollPaced(forward = true)
                delay(400)
            }

            val refreshedRoot = try { service.rootInActiveWindow } catch (e: Exception) { null }
            editableNode = InshakeAccessibilityService.findFirstEditableNode(refreshedRoot)
        }

        if (editableNode == null) {
            return@withContext FloatControlResult(
                success = false,
                action = "COMMENT",
                feedbackText = "Comment box not found on $appName",
                targetApp = appName,
                speechText = if (isHindi) "Comment box nahi mila." else "Could not find comment box on $appName."
            )
        }

        // Step 3: Type comment text into the field
        val typed = InshakeAccessibilityService.setTextOnNodePaced(editableNode, commentText)
        if (!typed) {
            return@withContext FloatControlResult(
                success = false,
                action = "COMMENT",
                feedbackText = "Failed to input comment text",
                targetApp = appName,
                speechText = "Could not type comment."
            )
        }

        delay(400)

        // Step 4: Locate Post / Send button and dispatch
        val sendRoot = try { service.rootInActiveWindow } catch (e: Exception) { null }
        var postBtn: AccessibilityNodeInfo? = null

        fun searchPostBtn(node: AccessibilityNodeInfo?) {
            if (node == null || postBtn != null) return
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val id = node.viewIdResourceName?.lowercase() ?: ""
            val text = node.text?.toString()?.lowercase() ?: ""

            val isPostTarget = desc.contains("post") || desc.contains("send") || desc.contains("publish") ||
                    desc.contains("submit") || id.contains("post") || id.contains("send") ||
                    text.equals("post", ignoreCase = true) || text.equals("send", ignoreCase = true)

            if (isPostTarget && (node.isClickable || node.parent?.isClickable == true)) {
                postBtn = if (node.isClickable) node else node.parent
                return
            }

            for (i in 0 until node.childCount) {
                searchPostBtn(node.getChild(i))
            }
        }

        if (sendRoot != null) {
            searchPostBtn(sendRoot)
        }

        if (postBtn != null) {
            InshakeAccessibilityService.clickNodePaced(postBtn)
            val fb = "💬 Posted comment on $appName: \"$commentText\""
            val speech = if (isHindi) "$appName par comment post kar diya: $commentText" else "Posted comment: $commentText."
            return@withContext FloatControlResult(true, "COMMENT", fb, appName, speech)
        } else {
            val fb = "💬 Typed comment: \"$commentText\". Tap Post to confirm."
            val speech = if (isHindi) "Comment type kar diya hai. Post button dabayein." else "Typed comment in $appName. Please tap Post to confirm."
            return@withContext FloatControlResult(true, "COMMENT", fb, appName, speech)
        }
    }

    /**
     * 3. MESSAGE / CHAT / TYPE AND SEND
     * Enters text into active chat input and clicks send.
     */
    suspend fun typeAndSendMessage(messageText: String, targetContact: String? = null, isHindi: Boolean = false): FloatControlResult = withContext(Dispatchers.Default) {
        val appName = getForegroundAppName()
        val service = InshakeAccessibilityService.instance

        if (service == null) {
            val speech = if (isHindi) "Message bhejne ke liye Accessibility permission zaroori hai." else "Please enable Accessibility permission to message on $appName."
            InshakeAccessibilityService.openAccessibilitySettings(context)
            return@withContext FloatControlResult(false, "MESSAGE", "⚠️ Accessibility Required", appName, speech)
        }

        val root = try { service.rootInActiveWindow } catch (e: Exception) { null }

        // If contact specified and on chat list, try clicking contact
        if (!targetContact.isNullOrBlank() && root != null) {
            val contactNode = InshakeAccessibilityService.findNodeByText(root, targetContact)
            if (contactNode != null) {
                InshakeAccessibilityService.clickNodePaced(contactNode)
                delay(600)
            }
        }

        val activeRoot = try { service.rootInActiveWindow } catch (e: Exception) { null }
        val editNode = InshakeAccessibilityService.findFirstEditableNode(activeRoot)

        if (editNode == null) {
            return@withContext FloatControlResult(
                success = false,
                action = "MESSAGE",
                feedbackText = "No message input field found on $appName",
                targetApp = appName,
                speechText = if (isHindi) "Message likhne ki jagah nahi mili." else "Could not find message input field on $appName."
            )
        }

        // Type message text
        val typed = InshakeAccessibilityService.setTextOnNodePaced(editNode, messageText)
        if (!typed) {
            return@withContext FloatControlResult(false, "MESSAGE", "Failed to type message", appName, "Failed to enter text.")
        }

        delay(400)

        // Find and tap Send button
        val postRoot = try { service.rootInActiveWindow } catch (e: Exception) { null }
        var sendBtn: AccessibilityNodeInfo? = null

        fun searchSend(node: AccessibilityNodeInfo?) {
            if (node == null || sendBtn != null) return
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val id = node.viewIdResourceName?.lowercase() ?: ""
            val text = node.text?.toString()?.lowercase() ?: ""

            val isSend = desc.contains("send") || desc.contains("bhejo") ||
                    id.contains("send") || id.contains("btn_send") ||
                    text.equals("send", ignoreCase = true) || text.equals("bhejo", ignoreCase = true)

            if (isSend && (node.isClickable || node.parent?.isClickable == true)) {
                sendBtn = if (node.isClickable) node else node.parent
                return
            }

            for (i in 0 until node.childCount) {
                searchSend(node.getChild(i))
            }
        }

        if (postRoot != null) {
            searchSend(postRoot)
        }

        if (sendBtn != null) {
            InshakeAccessibilityService.clickNodePaced(sendBtn)
            val fb = "✉️ Sent message: \"$messageText\""
            val speech = if (isHindi) "Message bhej diya: $messageText" else "Message sent."
            return@withContext FloatControlResult(true, "MESSAGE", fb, appName, speech)
        } else {
            val fb = "✉️ Typed \"$messageText\". Tap Send to dispatch."
            val speech = if (isHindi) "Message type kar diya hai." else "Typed message in $appName."
            return@withContext FloatControlResult(true, "MESSAGE", fb, appName, speech)
        }
    }

    /**
     * 4. CLICK / TAP ELEMENT BY TARGET NAME OR TEXT
     * Clicks "Subscribe", "Follow", "Share", "Next", "Search", "Download", "Install", etc.
     */
    suspend fun clickElement(target: String, isHindi: Boolean = false): FloatControlResult = withContext(Dispatchers.Default) {
        val appName = getForegroundAppName()
        val service = InshakeAccessibilityService.instance

        if (service == null) {
            InshakeAccessibilityService.openAccessibilitySettings(context)
            return@withContext FloatControlResult(false, "CLICK", "⚠️ Accessibility Required", appName, "Please enable Accessibility permission.")
        }

        val root = try { service.rootInActiveWindow } catch (e: Exception) { null }
        if (root == null) {
            return@withContext FloatControlResult(false, "CLICK", "Screen not readable", appName, "Screen is currently not readable.")
        }

        val targetNode = InshakeAccessibilityService.findNodeByText(root, target)
            ?: InshakeAccessibilityService.findNodeByContentDescription(root, target)

        if (targetNode != null) {
            val clicked = InshakeAccessibilityService.clickNodePaced(targetNode)
            if (clicked) {
                val fb = "🎯 Clicked '$target' on $appName"
                val speech = if (isHindi) "$appName par '$target' par click kar diya." else "Clicked '$target' on $appName."
                return@withContext FloatControlResult(true, "CLICK", fb, appName, speech)
            }
        }

        // Fallback: MaxAccessibilityNodeLookupEngine multi-tier fallback
        val lookupRes = MaxAccessibilityNodeLookupEngine.resolveNodeWithFallback(
            MaxNodeLookupRequest(text = target, contentDescription = target)
        )
        if (lookupRes.node != null) {
            val clicked = InshakeAccessibilityService.clickNodePaced(lookupRes.node)
            if (clicked) {
                val fb = "🎯 Tapped '$target' on $appName"
                val speech = if (isHindi) "'$target' par click ho gaya." else "Tapped '$target'."
                return@withContext FloatControlResult(true, "CLICK", fb, appName, speech)
            }
        }

        return@withContext FloatControlResult(
            success = false,
            action = "CLICK",
            feedbackText = "Could not find '$target' on screen",
            targetApp = appName,
            speechText = if (isHindi) "Screen par '$target' nahi mila." else "Could not find '$target' on screen."
        )
    }

    /**
     * 5. SCROLL SCREEN
     */
    suspend fun scrollScreen(direction: String = "down", isHindi: Boolean = false): FloatControlResult = withContext(Dispatchers.Default) {
        val appName = getForegroundAppName()
        val isForward = direction.lowercase() == "down" || direction.lowercase() == "forward"
        val scrolled = InshakeAccessibilityService.scrollPaced(forward = isForward)

        val dirText = if (isForward) "down" else "up"
        val fb = if (scrolled) "📜 Scrolled $dirText on $appName" else "Could not scroll $appName"
        val speech = if (scrolled) {
            if (isHindi) "$appName par ${if (isForward) "neeche" else "upar"} scroll kar diya." else "Scrolled $dirText."
        } else {
            "Could not scroll screen."
        }
        return@withContext FloatControlResult(scrolled, "SCROLL", fb, appName, speech)
    }

    /**
     * 6. PRESS SEND / POST / SUBMIT BUTTON
     */
    suspend fun pressSend(isHindi: Boolean = false): FloatControlResult = withContext(Dispatchers.Default) {
        val appName = getForegroundAppName()
        val service = InshakeAccessibilityService.instance

        if (service == null) {
            InshakeAccessibilityService.openAccessibilitySettings(context)
            return@withContext FloatControlResult(false, "SEND", "⚠️ Accessibility Required", appName, "Please enable Accessibility permission.")
        }

        val root = try { service.rootInActiveWindow } catch (e: Exception) { null }
        var sendBtn: AccessibilityNodeInfo? = null

        fun searchSend(node: AccessibilityNodeInfo?) {
            if (node == null || sendBtn != null) return
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val id = node.viewIdResourceName?.lowercase() ?: ""
            val text = node.text?.toString()?.lowercase() ?: ""

            val isSend = desc.contains("send") || desc.contains("post") || desc.contains("submit") ||
                    desc.contains("share") || id.contains("send") || id.contains("post") ||
                    text.equals("send", ignoreCase = true) || text.equals("post", ignoreCase = true)

            if (isSend && (node.isClickable || node.parent?.isClickable == true)) {
                sendBtn = if (node.isClickable) node else node.parent
                return
            }

            for (i in 0 until node.childCount) {
                searchSend(node.getChild(i))
            }
        }

        if (root != null) {
            searchSend(root)
        }

        if (sendBtn != null) {
            val clicked = InshakeAccessibilityService.clickNodePaced(sendBtn)
            val fb = "🚀 Tapped Send on $appName"
            val speech = if (isHindi) "$appName par send kar diya." else "Tapped Send on $appName."
            return@withContext FloatControlResult(clicked, "SEND", fb, appName, speech)
        }

        return@withContext FloatControlResult(false, "SEND", "Send button not found on $appName", appName, "Send button not found.")
    }

    /**
     * 7. MASTER NATURAL COMMAND DISPATCHER
     * Parses spoken or typed commands in English or Hindi/Hinglish and executes app actions immediately.
     */
    suspend fun executeAppCommand(rawCommand: String): FloatControlResult = withContext(Dispatchers.Default) {
        val q = rawCommand.lowercase().trim()
        val isHindi = IntentRouter.isHindiOrHinglish(q)

        // 1. LIKE commands
        val isLikeCommand = q == "like" || q == "like this" || q == "like post" || q == "like video" ||
                q == "like it" || q == "heart" || q == "love this" || q == "thumbs up" ||
                q == "double tap" || q == "like karo" || q == "like kar do" || q == "pasand karo" ||
                q.startsWith("like ") || q.endsWith(" like karo")

        if (isLikeCommand) {
            return@withContext likeCurrentPost(isHindi)
        }

        // 2. COMMENT commands
        val isCommentCommand = q.startsWith("comment ") || q.startsWith("write comment ") ||
                q.startsWith("post comment ") || q.startsWith("comment karo ") || q.contains("comment karo ki ") ||
                q.startsWith("add comment ") || q == "comment" || q == "comment karo"

        if (isCommentCommand) {
            val commentText = q
                .removePrefix("write comment that ")
                .removePrefix("write comment ")
                .removePrefix("post comment ")
                .removePrefix("add comment ")
                .removePrefix("comment karo ki ")
                .removePrefix("comment karo ")
                .removePrefix("comment ")
                .replace(" comment karo", "")
                .trim()
                .ifBlank { "Great post! 🔥" }
            return@withContext postComment(commentText, isHindi)
        }

        // 3. SEND / MESSAGE / CHAT commands
        val isTypeAndSend = (q.startsWith("type ") && (q.contains(" and send") || q.contains(" aur bhejo"))) ||
                q.startsWith("message ") || q.startsWith("send message ") || q.startsWith("send ") ||
                q.startsWith("chat ") || q.contains("ko message karo") || q.contains("ko likho")

        if (isTypeAndSend) {
            var msgText = q
                .removePrefix("type ")
                .removePrefix("send message that ")
                .removePrefix("send message ")
                .removePrefix("send ")
                .removePrefix("message ")
                .removePrefix("chat ")
                .replace(" and send", "")
                .replace(" aur bhejo", "")
                .replace(" bhejo", "")
                .trim()
                .ifBlank { "Hello!" }

            // Extract contact if formatted "Ravi ko hello bhejo"
            var contact: String? = null
            if (q.contains(" ko ")) {
                val parts = q.split(" ko ", limit = 2)
                contact = parts[0].replace(Regex("(?i)^(send|message|chat)\\s+"), "").trim()
                msgText = parts[1].replace(Regex("(?i)^(message|bhejo|likho|ki)\\s+"), "").trim()
            }

            return@withContext typeAndSendMessage(msgText, contact, isHindi)
        }

        // 4. CLICK / TAP commands
        val isClickCommand = q.startsWith("click ") || q.startsWith("tap ") || q.startsWith("press ") ||
                q.startsWith("dabao ") || q.endsWith(" par click karo") || q.endsWith(" dabao")

        if (isClickCommand) {
            val target = q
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
                return@withContext clickElement(target, isHindi)
            }
        }

        // 5. SCROLL commands
        if (q.contains("scroll down") || q.contains("neeche scroll") || q.contains("scroll neeche") || q == "scroll") {
            return@withContext scrollScreen("down", isHindi)
        }
        if (q.contains("scroll up") || q.contains("upar scroll") || q.contains("scroll upar")) {
            return@withContext scrollScreen("up", isHindi)
        }

        // 6. PRESS SEND command
        if (q == "send" || q == "press send" || q == "send karo" || q == "post" || q == "submit") {
            return@withContext pressSend(isHindi)
        }

        // 7. GLOBAL BACK / HOME
        if (q == "back" || q == "go back" || q == "peeche jao") {
            val success = InshakeAccessibilityService.performGlobalBack()
            return@withContext FloatControlResult(success, "BACK", "Peeche jaa rahe hain", getForegroundAppName(), "Going back.")
        }
        if (q == "home" || q == "go home" || q == "home screen") {
            val success = InshakeAccessibilityService.performGlobalHome()
            return@withContext FloatControlResult(success, "HOME", "Home screen", getForegroundAppName(), "Going to home screen.")
        }

        // Fallback: Try clicking target if single word command (e.g. "Subscribe", "Share", "Follow")
        return@withContext clickElement(rawCommand, isHindi)
    }
}
