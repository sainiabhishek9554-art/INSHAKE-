package com.example.system

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveScreenContext(
    val packageName: String = "",
    val windowTitle: String = "",
    val textSnippet: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * InshakeAccessibilityService / ScreenAutomationService:
 * Provides scoped assistive context reading and hands-free UI automation
 * (focus fields, input text via ACTION_SET_TEXT, tap buttons, scroll to read more).
 */
typealias ScreenAutomationService = InshakeAccessibilityService

class InshakeAccessibilityService : AccessibilityService() {

    companion object {
        var instance: InshakeAccessibilityService? = null
            private set

        private val _currentScreenContext = MutableStateFlow(ActiveScreenContext())
        val currentScreenContext: StateFlow<ActiveScreenContext> = _currentScreenContext.asStateFlow()

        private val _isServiceActive = MutableStateFlow(false)
        val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

        fun isAccessibilityEnabled(context: Context): Boolean {
            if (instance != null) return true
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabledServices.contains(context.packageName, ignoreCase = true)
        }

        fun openAccessibilitySettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun performTap(x: Float, y: Float): Boolean {
            val service = instance ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val path = Path().apply { moveTo(x, y) }
                val stroke = GestureDescription.StrokeDescription(path, 0, 50)
                val gesture = GestureDescription.Builder().addStroke(stroke).build()
                return service.dispatchGesture(gesture, null, null)
            }
            return false
        }

        fun performDoubleTap(x: Float, y: Float): Boolean {
            val service = instance ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val path = Path().apply { moveTo(x, y) }
                val stroke1 = GestureDescription.StrokeDescription(path, 0, 40)
                val stroke2 = GestureDescription.StrokeDescription(path, 90, 40)
                val gesture = GestureDescription.Builder().addStroke(stroke1).addStroke(stroke2).build()
                return service.dispatchGesture(gesture, null, null)
            }
            return false
        }

        fun performCenterDoubleTap(): Boolean {
            val metrics = instance?.resources?.displayMetrics ?: return false
            val cx = metrics.widthPixels / 2f
            val cy = metrics.heightPixels / 2f
            return performDoubleTap(cx, cy)
        }

        fun performGlobalBack(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false
        }

        fun performGlobalHome(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false
        }

        fun performGlobalRecents(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false
        }

        fun performScrollForward(): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            return try {
                root.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            } catch (e: Exception) {
                false
            }
        }

        fun performScrollBackward(): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            return try {
                root.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            } catch (e: Exception) {
                false
            }
        }

        fun findNodeByText(root: android.view.accessibility.AccessibilityNodeInfo?, text: String, ignoreCase: Boolean = true): android.view.accessibility.AccessibilityNodeInfo? {
            if (root == null) return null
            if (root.text != null && root.text.toString().contains(text, ignoreCase = ignoreCase)) {
                return root
            }
            for (i in 0 until root.childCount) {
                val child = root.getChild(i)
                val found = findNodeByText(child, text, ignoreCase)
                if (found != null) return found
            }
            return null
        }

        fun findNodeByContentDescription(root: android.view.accessibility.AccessibilityNodeInfo?, desc: String, ignoreCase: Boolean = true): android.view.accessibility.AccessibilityNodeInfo? {
            if (root == null) return null
            if (root.contentDescription != null && root.contentDescription.toString().contains(desc, ignoreCase = ignoreCase)) {
                return root
            }
            for (i in 0 until root.childCount) {
                val child = root.getChild(i)
                val found = findNodeByContentDescription(child, desc, ignoreCase)
                if (found != null) return found
            }
            return null
        }

        fun findNodeByViewId(root: android.view.accessibility.AccessibilityNodeInfo?, viewId: String): android.view.accessibility.AccessibilityNodeInfo? {
            if (root == null) return null
            val matches = root.findAccessibilityNodeInfosByViewId(viewId)
            if (!matches.isNullOrEmpty()) {
                return matches.firstOrNull()
            }
            // Fallback recursive search if viewId is a partial or unqualified suffix
            if (root.viewIdResourceName != null && root.viewIdResourceName.endsWith(viewId)) {
                return root
            }
            for (i in 0 until root.childCount) {
                val child = root.getChild(i)
                val found = findNodeByViewId(child, viewId)
                if (found != null) return found
            }
            return null
        }

        fun findFirstEditableNode(root: android.view.accessibility.AccessibilityNodeInfo?): android.view.accessibility.AccessibilityNodeInfo? {
            if (root == null) return null
            if (root.isEditable || root.className?.toString()?.contains("EditText", ignoreCase = true) == true) {
                return root
            }
            for (i in 0 until root.childCount) {
                val child = root.getChild(i)
                val found = findFirstEditableNode(child)
                if (found != null) return found
            }
            return null
        }

        fun clickNode(node: android.view.accessibility.AccessibilityNodeInfo?): Boolean {
            if (node == null) return false
            var current: android.view.accessibility.AccessibilityNodeInfo? = node
            while (current != null) {
                if (current.isClickable) {
                    val clicked = current.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
                    if (clicked) return true
                }
                current = current.parent
            }
            // Fallback attempt direct click even if isClickable is false
            return node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
        }

        fun setTextOnNode(node: android.view.accessibility.AccessibilityNodeInfo?, text: String): Boolean {
            if (node == null) return false
            node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_FOCUS)
            val args = android.os.Bundle().apply {
                putCharSequence(
                    android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    text
                )
            }
            return node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        }

        fun collectAllScreenText(root: android.view.accessibility.AccessibilityNodeInfo?): List<String> {
            val list = mutableListOf<String>()
            fun traverse(node: android.view.accessibility.AccessibilityNodeInfo?) {
                if (node == null) return
                val t = node.text?.toString()?.trim()
                if (!t.isNullOrBlank() && t.length > 1 && !list.contains(t)) {
                    list.add(t)
                }
                val cd = node.contentDescription?.toString()?.trim()
                if (!cd.isNullOrBlank() && cd.length > 1 && !list.contains(cd)) {
                    list.add("[$cd]")
                }
                for (i in 0 until node.childCount) {
                    traverse(node.getChild(i))
                }
            }
            traverse(root)
            return list
        }

        /**
         * Suspends execution for a randomized duration to simulate human reading/thinking/pacing.
         */
        suspend fun humanPacedDelay(minMs: Long = 350L, maxMs: Long = 750L) {
            val delayMs = kotlin.random.Random.nextLong(minMs, maxMs)
            kotlinx.coroutines.delay(delayMs)
        }

        /**
         * Performs a click with human-like pre- and post-delays between UI interaction steps.
         */
        suspend fun clickNodePaced(
            node: android.view.accessibility.AccessibilityNodeInfo?,
            preDelayMs: Long = 250L,
            postDelayMs: Long = 450L
        ): Boolean {
            if (node == null) return false
            humanPacedDelay(preDelayMs, preDelayMs + 200L)
            val result = clickNode(node)
            humanPacedDelay(postDelayMs, postDelayMs + 300L)
            return result
        }

        /**
         * Types text into an editable node with human-like randomized delays before typing and after typing.
         */
        suspend fun setTextOnNodePaced(
            node: android.view.accessibility.AccessibilityNodeInfo?,
            text: String,
            preDelayMs: Long = 300L,
            postDelayMs: Long = 500L
        ): Boolean {
            if (node == null) return false
            humanPacedDelay(preDelayMs, preDelayMs + 200L)
            val result = setTextOnNode(node, text)
            humanPacedDelay(postDelayMs, postDelayMs + 300L)
            return result
        }

        /**
         * Scrolls forward or backward, pauses naturally to allow screen settlement, then returns status.
         */
        suspend fun scrollPaced(
            forward: Boolean = true,
            pauseAfterScrollMs: Long = 600L
        ): Boolean {
            val scrolled = if (forward) performScrollForward() else performScrollBackward()
            if (scrolled) {
                humanPacedDelay(pauseAfterScrollMs, pauseAfterScrollMs + 400L)
            }
            return scrolled
        }

        /**
         * Executes a sequence of automated actions with randomized human pacing between each step (e.g. scroll -> delay -> click).
         */
        suspend fun executeSequence(
            vararg actions: suspend () -> Boolean,
            interStepDelayMinMs: Long = 300L,
            interStepDelayMaxMs: Long = 700L
        ): Boolean {
            for (action in actions) {
                val success = action.invoke()
                if (!success) return false
                humanPacedDelay(interStepDelayMinMs, interStepDelayMaxMs)
            }
            return true
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceActive.value = true
        Log.d("InshakeAccessibility", "Accessibility Service Connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        try {
            val pkgName = event.packageName?.toString() ?: ""
            if (pkgName.isNotBlank() && pkgName != packageName) {
                val textContent = event.text?.joinToString(" ") ?: ""
                _currentScreenContext.value = ActiveScreenContext(
                    packageName = pkgName,
                    windowTitle = event.className?.toString() ?: "",
                    textSnippet = textContent.take(250)
                )

                // App Blocking Intercept
                val (isBlocked, rule) = AppUsageManager.isAppBlocked(applicationContext, pkgName)
                if (isBlocked && rule != null) {
                    performGlobalHome()
                    val blockIntent = android.content.Intent(applicationContext, AppBlockInterstitialActivity::class.java).apply {
                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("EXTRA_APP_NAME", rule.appName)
                        putExtra("EXTRA_PACKAGE_NAME", rule.packageName)
                        putExtra("EXTRA_REMAINING_MINUTES", rule.remainingMinutes)
                        putExtra("EXTRA_IS_FOCUS_MODE", rule.isFocusMode)
                    }
                    startActivity(blockIntent)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onInterrupt() {
        Log.d("InshakeAccessibility", "Accessibility Service Interrupted")
    }

    private var lastVolumeDownTime = 0L

    override fun onKeyEvent(event: android.view.KeyEvent?): Boolean {
        if (event == null) return false

        // Detect rapid double-press of Volume Down as physical Emergency Kill Switch
        if (event.keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN && event.action == android.view.KeyEvent.ACTION_DOWN) {
            val now = System.currentTimeMillis()
            if (now - lastVolumeDownTime < 500L) {
                Log.w("InshakeAccessibility", "Rapid double-click on Volume Down -> Triggering Hardware Kill Switch")
                com.example.system.max.security.MaxEmergencyKillSwitch.executeKillSwitch(
                    applicationContext,
                    source = "HARDWARE_VOLUME_DOWN_DOUBLE_CLICK"
                )
                lastVolumeDownTime = 0L
                return true // Consume event
            }
            lastVolumeDownTime = now
        }

        return super.onKeyEvent(event)
    }

    override fun onDestroy() {
        if (instance == this) {
            instance = null
        }
        super.onDestroy()
        _isServiceActive.value = false
    }
}
