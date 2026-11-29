package com.example.system.max.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.system.FloatModeManager
import com.example.system.VoiceBiometricManager
import com.example.system.VoiceSpeechManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Master Coordinator for MAX Voice Experience.
 * Unifies:
 * - Silent/Beep-Free Microphone Open & Close
 * - Natural Human Multilingual TTS (Auto Hindi/English)
 * - Auto-Followup Continuous Conversation Loops
 * - Voice Barge-In & Instant Interruptions
 * - Speaker Biometric Voice-Lock Gates
 */
class MaxVoiceExperienceCoordinator(
    private val context: Context,
    private val voiceSpeechManager: VoiceSpeechManager? = null
) {
    companion object {
        private const val TAG = "MaxVoiceCoordinator"
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())

    val ttsSynthesizer = MaxTtsSynthesizer(context)
    val voiceLockGate = MaxVoiceLockGate(context)
    val bargeInController = MaxVoiceBargeInController(context)
    val continuousConversationManager = MaxContinuousConversationManager(context)
    val personaSettings = MaxVoicePersonaSettings.getInstance(context)
    private val biometricManager = VoiceBiometricManager.getInstance(context)

    private val _isContinuousListening = MutableStateFlow(false)
    val isContinuousListening: StateFlow<Boolean> = _isContinuousListening.asStateFlow()

    private val _isMuteBeepActive = MutableStateFlow(true)
    val isMuteBeepActive: StateFlow<Boolean> = _isMuteBeepActive.asStateFlow()

    private var previousSystemVolume: Int = -1

    init {
        ttsSynthesizer.onSpeechStarted = {
            Log.d(TAG, "TTS Speech Started")
            bargeInController.requestTransientFocus()
        }

        continuousConversationManager.onMicrophoneOpenRequested = {
            openMicrophoneBeepFree()
        }

        continuousConversationManager.onTimeoutDismiss = {
            _isContinuousListening.value = false
            bargeInController.abandonFocus()
            FloatModeManager.returnToWakeWordListening(context)
        }
    }

    /**
     * Synthesizes spoken output and automatically evaluates whether to keep mic open for follow-up.
     */
    fun speakAndManageTurn(
        speechText: String,
        languageTag: String = "hi-IN",
        forceFollowUp: Boolean? = null,
        onFollowUpReady: (() -> Unit)? = null
    ) {
        if (speechText.isBlank()) return

        // Apply dynamic persona rate & pitch
        ttsSynthesizer.speechRate = personaSettings.speechRate.value
        ttsSynthesizer.pitch = personaSettings.pitch.value

        ttsSynthesizer.onSpeechFinished = {
            bargeInController.abandonFocus()
            val shouldContinue = forceFollowUp ?: evaluateFollowUpExpectation(speechText)
            if (shouldContinue) {
                Log.d(TAG, "Continuous conversation active: Re-opening microphone for user follow-up")
                _isContinuousListening.value = true
                continuousConversationManager.startFollowUpSession(speechText)
                onFollowUpReady?.invoke()
            } else {
                Log.d(TAG, "Terminal turn completed: Returning mic to silent wake-word listening")
                _isContinuousListening.value = false
                continuousConversationManager.endFollowUpSession()
                FloatModeManager.returnToWakeWordListening(context)
            }
        }

        ttsSynthesizer.speak(speechText, defaultLanguage = languageTag)
    }

    /**
     * Evaluates whether the AI's response is an open-ended question or confirmation requiring follow-up.
     */
    private fun evaluateFollowUpExpectation(replyText: String): Boolean {
        val trimmed = replyText.trim()
        if (trimmed.endsWith("?")) return true

        val lower = trimmed.lowercase()
        val followUpPatterns = listOf(
            "should i", "do you want", "would you like", "kya main", "bataiye", "batao",
            "kya karu", "which one", "are you sure", "confirm?", "shall i", "kise", "kon sa"
        )

        return followUpPatterns.any { lower.contains(it) }
    }

    /**
     * Opens SpeechRecognizer with silent/beep-free audio stream suppression.
     */
    fun openMicrophoneBeepFree(languageTag: String = "hi-IN") {
        suppressSystemBeepSound()
        voiceSpeechManager?.startListening(languageTag)
        mainHandler.postDelayed({
            restoreSystemBeepSound()
        }, 600)
    }

    /**
     * Closes microphone and releases active recognizer.
     */
    fun closeMicrophone() {
        suppressSystemBeepSound()
        voiceSpeechManager?.stopListening()
        mainHandler.postDelayed({
            restoreSystemBeepSound()
        }, 300)
    }

    /**
     * Triggers zero-latency Barge-In interrupt.
     */
    fun triggerBargeIn(languageTag: String = "hi-IN") {
        ttsSynthesizer.stop()
        voiceSpeechManager?.triggerBargeIn()
    }

    /**
     * Suppresses system click/beep volume while SpeechRecognizer begins listening.
     */
    private fun suppressSystemBeepSound() {
        if (!_isMuteBeepActive.value || audioManager == null) return
        try {
            if (previousSystemVolume == -1) {
                previousSystemVolume = audioManager.getStreamVolume(AudioManager.STREAM_SYSTEM)
            }
            audioManager.setStreamVolume(AudioManager.STREAM_SYSTEM, 0, 0)
        } catch (e: Exception) {
            Log.w(TAG, "Could not suppress stream beep: ${e.message}")
        }
    }

    /**
     * Restores system audio volume.
     */
    private fun restoreSystemBeepSound() {
        if (previousSystemVolume != -1 && audioManager != null) {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_SYSTEM, previousSystemVolume, 0)
            } catch (e: Exception) {
                Log.w(TAG, "Could not restore stream volume: ${e.message}")
            }
            previousSystemVolume = -1
        }
    }

    /**
     * Sets custom wake phrase.
     */
    fun setCustomWakePhrase(phrase: String): Boolean {
        val clean = phrase.trim()
        if (clean.isNotBlank()) {
            biometricManager.setCustomWakePhrase(clean)
            return true
        }
        return false
    }

    /**
     * Gets current custom wake phrase.
     */
    fun getCustomWakePhrase(): String {
        return biometricManager.customWakePhrase.value
    }

    fun setMuteBeepEnabled(enabled: Boolean) {
        _isMuteBeepActive.value = enabled
    }
}
