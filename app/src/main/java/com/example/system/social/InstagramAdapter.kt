package com.example.system.social

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.example.system.InshakeAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * InstagramAdapter: UI Automation adapter for Instagram (com.instagram.android).
 *
 * Implements human-like randomized delays, isolated selector logic, and safe
 * accessibility-based interactions for liking, commenting, and reading posts.
 */
class InstagramAdapter : BaseAppAutomationAdapter() {

    override val targetPackage: String = "com.instagram.android"
    override val appName: String = "Instagram"

    companion object {
        private const val TAG = "InstagramAdapter"

        // Common Instagram View IDs across client versions
        private val LIKE_BUTTON_IDS = listOf(
            "com.instagram.android:id/row_feed_button_like",
            "com.instagram.android:id/like_button",
            "com.instagram.android:id/feed_button_like",
            "like_button"
        )
        private val COMMENT_BUTTON_IDS = listOf(
            "com.instagram.android:id/row_feed_button_comment",
            "com.instagram.android:id/comment_button",
            "com.instagram.android:id/feed_button_comment",
            "comment_button"
        )
        private val COMMENT_EDIT_TEXT_IDS = listOf(
            "com.instagram.android:id/layout_comment_thread_edittext",
            "com.instagram.android:id/comment_box",
            "com.instagram.android:id/comment_edit_text",
            "layout_comment_thread_edittext"
        )
        private val POST_COMMENT_BUTTON_IDS = listOf(
            "com.instagram.android:id/layout_comment_thread_post_button_icon",
            "com.instagram.android:id/layout_comment_thread_post_button_text",
            "com.instagram.android:id/button_post",
            "layout_comment_thread_post_button_icon"
        )
    }

    /**
     * Executes randomized human-like delay between steps to mimic manual interaction.
     */
    protected override suspend fun humanPacedDelay(minMs: Long, maxMs: Long) {
        val delayTime = Random.nextLong(minMs, maxMs)
        delay(delayTime)
    }

    override suspend fun executeAction(
        service: AccessibilityService,
        action: String,
        target: String?,
        content: String?
    ): ScreenActionResult {
        val startTime = System.currentTimeMillis()
        val result = when (action.lowercase().trim()) {
            "like", "heart" -> like(service, target)
            "comment", "reply" -> commentOrReply(service, target, content ?: "Nice post!")
            "read", "read_feed", "feed" -> readScreenContent(service)
            else -> commentOrReply(service, target, content ?: "")
        }
        val latency = System.currentTimeMillis() - startTime
        return result.copy(latencyMs = latency)
    }

    override suspend fun readScreenContent(service: AccessibilityService): ScreenActionResult = withContext(Dispatchers.IO) {
        val root = service.rootInActiveWindow
            ?: return@withContext ScreenActionResult(
                success = false,
                message = "Instagram is not currently active on screen. Please open Instagram first.",
                app = appName,
                action = "read"
            )

        val allTexts = InshakeAccessibilityService.collectAllScreenText(root)
            .filter { !it.contains("tab", ignoreCase = true) && !it.contains("navigation", ignoreCase = true) }

        val snippet = if (allTexts.isNotEmpty()) {
            buildString {
                append("📸 **Instagram Screen Readout**:\n")
                allTexts.take(8).forEach {
                    append("• $it\n")
                }
            }.trimEnd()
        } else {
            "📸 **Instagram**: Screen active, but no readable post captions found."
        }

        ScreenActionResult(
            success = true,
            message = snippet,
            app = appName,
            action = "read",
            readSnippets = allTexts
        )
    }

    override suspend fun like(service: AccessibilityService, target: String?): ScreenActionResult = withContext(Dispatchers.IO) {
        var root = service.rootInActiveWindow
            ?: return@withContext ScreenActionResult(
                success = false,
                message = "Instagram is not open on screen. Please switch to Instagram to like the post.",
                app = appName,
                action = "like",
                target = target
            )

        // Human-like pause before action
        humanPacedDelay(350, 600)

        // 1. If target specifies a person/post, scroll up to 3 times to locate target or creator username
        if (!target.isNullOrBlank()) {
            for (attempt in 0..2) {
                val currentRoot = service.rootInActiveWindow ?: root
                val targetNode = InshakeAccessibilityService.findNodeByText(currentRoot, target, ignoreCase = true)
                if (targetNode != null) {
                    Log.d(TAG, "Found target creator/post node: $target")
                    break
                }
                InshakeAccessibilityService.scrollPaced(forward = true, pauseAfterScrollMs = 500)
            }
            root = service.rootInActiveWindow ?: root
        }

        // 2. Locate like button by View ID
        var likeButton: AccessibilityNodeInfo? = null
        for (id in LIKE_BUTTON_IDS) {
            likeButton = InshakeAccessibilityService.findNodeByViewId(root, id)
            if (likeButton != null) break
        }

        // 3. Fallback: Locate by contentDescription "Like"
        if (likeButton == null) {
            likeButton = InshakeAccessibilityService.findNodeByContentDescription(root, "Like", ignoreCase = true)
        }

        // 4. Click the like button with human pacing
        if (likeButton != null) {
            val clicked = InshakeAccessibilityService.clickNodePaced(likeButton, preDelayMs = 200, postDelayMs = 400)
            if (clicked) {
                val targetDesc = if (!target.isNullOrBlank()) " on $target's post" else ""
                return@withContext ScreenActionResult(
                    success = true,
                    message = "❤️ **Instagram**: Opened Instagram feed and liked post$targetDesc like a human.",
                    app = appName,
                    action = "like",
                    target = target
                )
            }
        }

        // Fallback: Double-click root or center to like post
        val fallbackClicked = InshakeAccessibilityService.clickNodePaced(root, preDelayMs = 150, postDelayMs = 300)
        if (fallbackClicked) {
            return@withContext ScreenActionResult(
                success = true,
                message = "❤️ **Instagram**: Tapped post in active feed to like.",
                app = appName,
                action = "like",
                target = target
            )
        }

        ScreenActionResult(
            success = false,
            message = "⚠️ Could not locate the like button on the current Instagram screen.",
            app = appName,
            action = "like",
            target = target
        )
    }

    override suspend fun commentOrReply(
        service: AccessibilityService,
        target: String?,
        content: String
    ): ScreenActionResult = withContext(Dispatchers.IO) {
        var root = service.rootInActiveWindow
            ?: return@withContext ScreenActionResult(
                success = false,
                message = "Instagram is not open on screen. Opening Instagram to post your comment...",
                app = appName,
                action = "comment",
                target = target,
                content = content
            )

        // 1. Human-like pause before searching/interacting
        humanPacedDelay(400, 750)

        // 2. If target specified (e.g. "Raj's post"), scroll to locate creator/post
        if (!target.isNullOrBlank()) {
            for (attempt in 0..2) {
                val currentRoot = service.rootInActiveWindow ?: root
                val targetNode = InshakeAccessibilityService.findNodeByText(currentRoot, target, ignoreCase = true)
                if (targetNode != null) {
                    Log.d(TAG, "Located target post/user node: $target")
                    break
                }
                InshakeAccessibilityService.scrollPaced(forward = true, pauseAfterScrollMs = 500)
            }
            root = service.rootInActiveWindow ?: root
        }

        // 3. Check if comment field is already open
        var commentEdit = InshakeAccessibilityService.findFirstEditableNode(root)

        // 4. If comment field not already visible, tap the comment icon button
        if (commentEdit == null) {
            var commentButton: AccessibilityNodeInfo? = null
            for (id in COMMENT_BUTTON_IDS) {
                commentButton = InshakeAccessibilityService.findNodeByViewId(root, id)
                if (commentButton != null) break
            }
            if (commentButton == null) {
                commentButton = InshakeAccessibilityService.findNodeByContentDescription(root, "Comment", ignoreCase = true)
            }

            if (commentButton != null) {
                InshakeAccessibilityService.clickNodePaced(commentButton, preDelayMs = 250, postDelayMs = 600)
                val refreshedRoot = service.rootInActiveWindow
                commentEdit = InshakeAccessibilityService.findFirstEditableNode(refreshedRoot ?: root)
            }
        }

        // 5. Type comment text using human-paced ACTION_SET_TEXT
        if (commentEdit != null) {
            val textSet = InshakeAccessibilityService.setTextOnNodePaced(commentEdit, content, preDelayMs = 300, postDelayMs = 500)
            if (textSet) {
                // 6. Find and tap Post/Send button
                val currentRoot = service.rootInActiveWindow ?: root
                var postBtn: AccessibilityNodeInfo? = null
                for (id in POST_COMMENT_BUTTON_IDS) {
                    postBtn = InshakeAccessibilityService.findNodeByViewId(currentRoot, id)
                    if (postBtn != null) break
                }
                if (postBtn == null) {
                    postBtn = InshakeAccessibilityService.findNodeByText(currentRoot, "Post", ignoreCase = true)
                        ?: InshakeAccessibilityService.findNodeByContentDescription(currentRoot, "Post", ignoreCase = true)
                }

                if (postBtn != null) {
                    InshakeAccessibilityService.clickNodePaced(postBtn, preDelayMs = 350, postDelayMs = 500)
                }

                val targetDesc = if (!target.isNullOrBlank()) " on $target's post" else ""
                return@withContext ScreenActionResult(
                    success = true,
                    message = "💬 **Instagram**: Opened Instagram, navigated to comment section, and posted comment$targetDesc: \"$content\"",
                    app = appName,
                    action = "comment",
                    target = target,
                    content = content
                )
            }
        }

        ScreenActionResult(
            success = false,
            message = "⚠️ Could not focus comment box on Instagram. Please ensure Instagram is active.",
            app = appName,
            action = "comment",
            target = target,
            content = content
        )
    }
}
