package com.example.system.max.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Multi-Turn Continuous Conversation for MAX.
 * Keeps the mic open for user follow-ups without requiring repeated wake words.
 * Features:
 * - 5-second silence countdown with auto-dimming ripple
 * - Smart Question/Clarification detection
 * - Instant turn handoff to speech recognition
 * - Clean teardown on terminal user answers ("thanks", "bye", "theek hai")
 */
class MaxContinuousConversationManager(private val context: Context) {

    companion object {
        private const val TAG = "MaxContinuousConvo"
        const val DEFAULT_FOLLOW_UP_TIMEOUT_MS = 5000L
        private const val TICK_INTERVAL_MS = 200L

        private val TERMINAL_USER_PHRASES = setOf(
            "thanks", "thank you", "dhanyawad", "shukriya", "bye", "goodbye",
            "alvida", "theek hai", "okay", "ok", "stop", "bas", "khatam karo",
            "done", "all good", "ho gaya"
        )
    }

    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())
    private var countdownJob: Job? = null

    private val _isFollowUpActive = MutableStateFlow(false)
    val isFollowUpActive: StateFlow<Boolean> = _isFollowUpActive.asStateFlow()

    private val _timeRemainingFraction = MutableStateFlow(1.0f)
    val timeRemainingFraction: StateFlow<Float> = _timeRemainingFraction.asStateFlow()

    private val _lastClarificationPrompt = MutableStateFlow("")
    val lastClarificationPrompt: StateFlow<String> = _lastClarificationPrompt.asStateFlow()

    var onTimeoutDismiss: (() -> Unit)? = null
    var onMicrophoneOpenRequested: (() -> Unit)? = null

    /**
     * Starts a continuous conversation follow-up session.
     */
    fun startFollowUpSession(clarificationPrompt: String, timeoutMs: Long = DEFAULT_FOLLOW_UP_TIMEOUT_MS) {
        countdownJob?.cancel()
        _lastClarificationPrompt.value = clarificationPrompt
        _isFollowUpActive.value = true
        _timeRemainingFraction.value = 1.0f

        Log.d(TAG, "Starting continuous follow-up turn: '$clarificationPrompt' (${timeoutMs}ms window)")
        onMicrophoneOpenRequested?.invoke()

        countdownJob = coroutineScope.launch {
            val startTime = System.currentTimeMillis()
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                val elapsed = System.currentTimeMillis() - startTime
                val fraction = 1.0f - (elapsed.toFloat() / timeoutMs.toFloat()).coerceIn(0.0f, 1.0f)
                _timeRemainingFraction.value = fraction
                delay(TICK_INTERVAL_MS)
            }
            Log.d(TAG, "Continuous follow-up window timed out naturally.")
            endFollowUpSession()
            onTimeoutDismiss?.invoke()
        }
    }

    /**
     * Checks whether a recognized user utterance terminates the session.
     */
    fun evaluateUserInput(inputText: String): Boolean {
        val normalized = inputText.trim().lowercase()
        if (TERMINAL_USER_PHRASES.contains(normalized)) {
            Log.d(TAG, "Terminal phrase detected: '$inputText'. Closing continuous turn.")
            endFollowUpSession()
            return true
        }
        return false
    }

    /**
     * Immediately cancels and resets the follow-up state.
     */
    fun endFollowUpSession() {
        countdownJob?.cancel()
        countdownJob = null
        _isFollowUpActive.value = false
        _timeRemainingFraction.value = 0.0f
        _lastClarificationPrompt.value = ""
    }
}
