package com.example.system.max.accessibility

import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.example.system.InshakeAccessibilityService
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Screen Perception Engine for MAX.
 * Captures live accessibility node hierarchy and formats it into compact JSON schemas
 * with deterministic node IDs mapped to active AccessibilityNodeInfo references.
 */
object MaxScreenReader {
    private const val TAG = "MaxScreenReader"

    // Ephemeral cache of active node references mapped by generated ID (e.g., "node_0", "node_1")
    private val activeNodeRegistry = ConcurrentHashMap<String, WeakReference<AccessibilityNodeInfo>>()

    /**
     * Captures the current visible active window hierarchy.
     */
    fun captureScreen(compact: Boolean = true): MaxScreenSnapshot {
        val service = InshakeAccessibilityService.instance
        if (service == null) {
            Log.w(TAG, "Accessibility service not connected")
            return MaxScreenSnapshot(
                isAccessibilityActive = false,
                packageName = "system.accessibility.disabled",
                activityTitle = "Accessibility Service Not Active"
            )
        }

        val root = try {
            service.rootInActiveWindow
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get root in active window: ${e.message}")
            null
        }

        if (root == null) {
            val activeCtx = InshakeAccessibilityService.currentScreenContext.value
            return MaxScreenSnapshot(
                isAccessibilityActive = true,
                packageName = activeCtx.packageName,
                activityTitle = activeCtx.windowTitle,
                totalNodes = 0,
                nodes = emptyList()
            )
        }

        // Clear previous transient node handles
        activeNodeRegistry.clear()

        val parsedNodes = mutableListOf<MaxScreenNode>()
        val packageName = root.packageName?.toString() ?: ""
        val windowTitle = InshakeAccessibilityService.currentScreenContext.value.windowTitle

        var nodeIndexCounter = 0

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null) return

            val currentId = "node_$nodeIndexCounter"
            nodeIndexCounter++

            // Cache weak reference for subsequent action dispatching
            activeNodeRegistry[currentId] = WeakReference(node)

            val text = node.text?.toString()?.trim()
            val contentDescription = node.contentDescription?.toString()?.trim()
            val viewId = node.viewIdResourceName
            val className = node.className?.toString() ?: ""
            val role = determineRole(node, className)

            val boundsRect = Rect()
            node.getBoundsInScreen(boundsRect)
            val boundsStr = "[${boundsRect.left},${boundsRect.top}][${boundsRect.right},${boundsRect.bottom}]"

            val isInformative = node.isClickable ||
                    node.isEditable ||
                    node.isScrollable ||
                    node.isCheckable ||
                    !text.isNullOrBlank() ||
                    !contentDescription.isNullOrBlank() ||
                    role in listOf("Button", "EditText", "Switch", "CheckBox", "SeekBar")

            if (!compact || isInformative) {
                parsedNodes.add(
                    MaxScreenNode(
                        nodeId = currentId,
                        viewId = viewId,
                        text = text,
                        contentDescription = contentDescription,
                        role = role,
                        clickable = node.isClickable,
                        editable = node.isEditable,
                        scrollable = node.isScrollable,
                        focused = node.isFocused,
                        enabled = node.isEnabled,
                        bounds = boundsStr,
                        depth = depth,
                        packageName = node.packageName?.toString() ?: packageName,
                        className = className
                    )
                )
            }

            for (i in 0 until node.childCount) {
                try {
                    val child = node.getChild(i)
                    traverse(child, depth + 1)
                } catch (e: Exception) {
                    Log.w(TAG, "Error traversing child $i of node $currentId: ${e.message}")
                }
            }
        }

        traverse(root, depth = 0)

        return MaxScreenSnapshot(
            timestamp = System.currentTimeMillis(),
            packageName = packageName,
            activityTitle = windowTitle,
            totalNodes = parsedNodes.size,
            nodes = parsedNodes,
            isAccessibilityActive = true
        )
    }

    /**
     * Resolves an active node reference by its generated ID.
     */
    fun getNodeById(nodeId: String): AccessibilityNodeInfo? {
        val weakRef = activeNodeRegistry[nodeId] ?: return null
        val node = weakRef.get()
        if (node == null) {
            Log.w(TAG, "Node reference for $nodeId was garbage collected or invalid")
        }
        return node
    }

    /**
     * Determines high-level semantic UI role from node attributes and class names.
     */
    private fun determineRole(node: AccessibilityNodeInfo, className: String): String {
        return when {
            node.isEditable || className.contains("EditText", ignoreCase = true) -> "EditText"
            className.contains("Button", ignoreCase = true) -> "Button"
            className.contains("ImageButton", ignoreCase = true) -> "ImageButton"
            className.contains("ImageView", ignoreCase = true) -> "ImageView"
            className.contains("CheckBox", ignoreCase = true) -> "CheckBox"
            className.contains("Switch", ignoreCase = true) || className.contains("ToggleButton", ignoreCase = true) -> "Switch"
            className.contains("SeekBar", ignoreCase = true) || className.contains("Slider", ignoreCase = true) -> "SeekBar"
            className.contains("RecyclerView", ignoreCase = true) || className.contains("ListView", ignoreCase = true) -> "List"
            className.contains("ScrollView", ignoreCase = true) || className.contains("ViewPager", ignoreCase = true) -> "ScrollView"
            className.contains("TextView", ignoreCase = true) -> "TextView"
            node.isClickable -> "ClickableItem"
            node.isScrollable -> "Scrollable"
            else -> "View"
        }
    }

    /**
     * Clears cached node handles.
     */
    fun clearRegistry() {
        activeNodeRegistry.clear()
    }
}
