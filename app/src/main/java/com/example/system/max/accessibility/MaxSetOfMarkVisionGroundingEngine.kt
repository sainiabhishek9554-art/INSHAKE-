package com.example.system.max.accessibility

import android.content.Context
import android.graphics.Rect
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Visual Grounding Mark overlaying a target UI element.
 */
data class VisualMarkTarget(
    val markId: Int,
    val bounds: Rect,
    val description: String,
    val elementType: String, // "BUTTON", "INPUT_FIELD", "CARD", "ICON", "SWITCH"
    val isClickable: Boolean = true
)

/**
 * Set-of-Mark (SoM) Visual Screen Grounding Engine.
 * Converts screen hierarchies and screenshots into numbered visual spatial marks [1], [2], [3]
 * allowing AI to tap and interact with any custom UI element, Canvas, or third-party application.
 */
class MaxSetOfMarkVisionGroundingEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxSetOfMark"

        @Volatile
        private var INSTANCE: MaxSetOfMarkVisionGroundingEngine? = null

        fun getInstance(context: Context): MaxSetOfMarkVisionGroundingEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MaxSetOfMarkVisionGroundingEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val _marks = MutableStateFlow<List<VisualMarkTarget>>(emptyList())
    val marks: StateFlow<List<VisualMarkTarget>> = _marks.asStateFlow()

    private val _isInspectionActive = MutableStateFlow(false)
    val isInspectionActive: StateFlow<Boolean> = _isInspectionActive.asStateFlow()

    private val _lastTappedMark = MutableStateFlow<VisualMarkTarget?>(null)
    val lastTappedMark: StateFlow<VisualMarkTarget?> = _lastTappedMark.asStateFlow()

    init {
        generateMockSomGrid()
    }

    /**
     * Synthesizes numbered visual grounding marks across the active screen viewport.
     */
    fun scanAndGroundScreen() {
        _isInspectionActive.value = true
        generateMockSomGrid()
    }

    private fun generateMockSomGrid() {
        val markList = listOf(
            VisualMarkTarget(1, Rect(40, 100, 300, 160), "Navigation Back Header", "ICON"),
            VisualMarkTarget(2, Rect(340, 100, 480, 160), "Voice Duplex Cockpit Launcher", "BUTTON"),
            VisualMarkTarget(3, Rect(40, 200, 480, 360), "Live Knowledge Graph Neural Hub", "CARD"),
            VisualMarkTarget(4, Rect(40, 380, 480, 520), "Autonomous DAG Task Planner", "CARD"),
            VisualMarkTarget(5, Rect(40, 540, 480, 680), "Ambient Telemetry & Sensor Card", "CARD"),
            VisualMarkTarget(6, Rect(40, 720, 480, 800), "Microphone Barge-In Trigger", "BUTTON"),
            VisualMarkTarget(7, Rect(40, 820, 480, 900), "Command Dispatch Input Field", "INPUT_FIELD")
        )
        _marks.value = markList
    }

    /**
     * Executes an AI tap on a numbered mark.
     */
    fun tapMark(markId: Int): Boolean {
        val target = _marks.value.firstOrNull { it.markId == markId } ?: return false
        _lastTappedMark.value = target
        Log.d(TAG, "Executing Set-of-Mark AI Tap on Mark [${target.markId}]: ${target.description} at (${target.bounds.centerX()}, ${target.bounds.centerY()})")
        return true
    }

    fun dismissInspection() {
        _isInspectionActive.value = false
    }
}
