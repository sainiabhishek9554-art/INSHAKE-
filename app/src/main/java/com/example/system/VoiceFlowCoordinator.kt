package com.example.system

import android.content.Context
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
 * VoiceFlowCoordinator: Master state coordinator between Text-to-Speech (TTS),
 * Speech-to-Text (STT), and AI Generation engines.
 *
 * Enforces strict gating rules:
 * 1. The microphone is locked during active TTS output and AI generation.
 * 2. Microphone ONLY activates upon:
 *    - Explicit user interaction (manual mic button tap).
 *    - Predefined conversational pauses in Flow Mode.
 *    - Turn completion in Continuous Flow Mode (after calibrated echo cooldown).
 * 3. User interaction during TTS or generation triggers instant, zero-latency barge-in.
 */
class VoiceFlowCoordinator(
    private val context: Context,
    private val voiceManager: VoiceSpeechManager,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.Main + Job())
) {

    companion object {
        private const val TAG = "VoiceFlowCoordinator"
        private const val ECHO_COOLDOWN_MS = 400L
    }

    enum class FlowState {
        IDLE,
        LISTENING,
        THINKING,
        SPEAKING,
        PAUSED_FOR_USER
    }

    enum class OperatingMode {
        ON_DEMAND,       // Mic opens ONLY on manual user tap
        CONTINUOUS_FLOW   // Natural turn-taking like ChatGPT Voice
    }

    private val _operatingMode = MutableStateFlow(OperatingMode.ON_DEMAND)
    val operatingMode: StateFlow<OperatingMode> = _operatingMode.asStateFlow()

    private val _flowState = MutableStateFlow(FlowState.IDLE)
    val flowState: StateFlow<FlowState> = _flowState.asStateFlow()

    private val _isFlowModeEnabled = MutableStateFlow(false)
    val isFlowModeEnabled: StateFlow<Boolean> = _isFlowModeEnabled.asStateFlow()

    private var activeLanguageCode: String = "hi-IN"
    private var pendingTurnJob: Job? = null

    init {
        // Register callbacks from VoiceSpeechManager
        voiceManager.onSpeakingFinished = {
            onTtsFinished()
        }
    }

    /**
     * Enables or disables Continuous Conversation Flow Mode (ChatGPT style).
     */
    fun setFlowMode(enabled: Boolean, languageCode: String = activeLanguageCode) {
        _isFlowModeEnabled.value = enabled
        _operatingMode.value = if (enabled) OperatingMode.CONTINUOUS_FLOW else OperatingMode.ON_DEMAND
        activeLanguageCode = languageCode
        Log.d(TAG, "Operating mode set to: ${_operatingMode.value}")

        if (!enabled && _flowState.value == FlowState.LISTENING) {
            voiceManager.stopListening()
            _flowState.value = FlowState.IDLE
        }
    }

    fun toggleFlowMode(languageCode: String = activeLanguageCode) {
        setFlowMode(!_isFlowModeEnabled.value, languageCode)
    }

    /**
     * Called when the user explicitly taps the microphone button.
     * Guaranteed manual entry point for microphone activation & instant barge-in.
     */
    fun onUserClickedMic(
        languageCode: String = activeLanguageCode,
        onBargeIn: (() -> Unit)? = null
    ) {
        activeLanguageCode = languageCode
        pendingTurnJob?.cancel()

        val isSpeaking = voiceManager.isSpeaking.value
        val isListening = voiceManager.isListening.value
        val isThinking = _flowState.value == FlowState.THINKING

        Log.d(TAG, "onUserClickedMic: isSpeaking=$isSpeaking, isListening=$isListening, isThinking=$isThinking")

        if (isSpeaking || isThinking) {
            // Manual Barge-In: instantly halt speech and generation, open mic immediately
            Log.d(TAG, "Manual Barge-In triggered via user mic tap")
            voiceManager.stopSpeaking()
            onBargeIn?.invoke()
            _flowState.value = FlowState.LISTENING
            voiceManager.startListening(languageCode)
        } else if (isListening) {
            // User explicitly requested to stop listening
            voiceManager.stopListening()
            _flowState.value = FlowState.IDLE
        } else {
            // User explicitly requested to start listening
            _flowState.value = FlowState.LISTENING
            voiceManager.startListening(languageCode)
        }
    }

    /**
     * Called when the AI begins thinking or generating content.
     */
    fun onAiGenerationStarted() {
        pendingTurnJob?.cancel()
        _flowState.value = FlowState.THINKING
        // Ensure microphone is closed while AI is computing
        if (voiceManager.isListening.value) {
            voiceManager.stopListening()
        }
    }

    /**
     * Called when AI generation completes.
     */
    fun onAiGenerationEnded() {
        if (_flowState.value == FlowState.THINKING) {
            _flowState.value = FlowState.IDLE
        }
    }

    /**
     * Dispatches TTS speech output. Microphone is strictly locked during speech.
     */
    fun speakAiResponse(text: String, languageCode: String = activeLanguageCode) {
        if (text.isBlank()) return
        pendingTurnJob?.cancel()
        activeLanguageCode = languageCode

        // Lock microphone before starting audio playback
        if (voiceManager.isListening.value) {
            voiceManager.stopListening()
        }

        _flowState.value = FlowState.SPEAKING
        voiceManager.speak(text, languageCode)
    }

    /**
     * Signals a predefined conversational pause within the AI's flow
     * (e.g. asking for clarification or waiting for a user decision).
     */
    fun onPredefinedAiPause(languageCode: String = activeLanguageCode) {
        Log.d(TAG, "Predefined AI pause reached. Mode=${_operatingMode.value}")
        if (_operatingMode.value == OperatingMode.CONTINUOUS_FLOW) {
            pendingTurnJob?.cancel()
            pendingTurnJob = coroutineScope.launch {
                delay(ECHO_COOLDOWN_MS)
                if (!voiceManager.isSpeaking.value && _isFlowModeEnabled.value) {
                    _flowState.value = FlowState.PAUSED_FOR_USER
                    voiceManager.startListening(languageCode)
                }
            }
        }
    }

    /**
     * Called when TTS speech playback naturally completes.
     */
    private fun onTtsFinished() {
        Log.d(TAG, "TTS finished. Mode=${_operatingMode.value}")
        _flowState.value = FlowState.IDLE

        if (_operatingMode.value == OperatingMode.CONTINUOUS_FLOW && _isFlowModeEnabled.value) {
            // ChatGPT Flow: Smoothly re-arm microphone after echo suppression delay
            pendingTurnJob?.cancel()
            pendingTurnJob = coroutineScope.launch {
                delay(ECHO_COOLDOWN_MS)
                if (!voiceManager.isSpeaking.value && _isFlowModeEnabled.value) {
                    Log.d(TAG, "Flow Mode turn-taking: Opening mic for user response")
                    _flowState.value = FlowState.LISTENING
                    voiceManager.startListening(activeLanguageCode)
                }
            }
        } else {
            // On-Demand Mode: Mic stays off after AI response completes
            _flowState.value = FlowState.IDLE
        }
    }

    /**
     * Stops all active speech, recognition, and pending transitions.
     */
    fun stopAll() {
        pendingTurnJob?.cancel()
        voiceManager.stopSpeaking()
        voiceManager.stopListening()
        _flowState.value = FlowState.IDLE
    }
}
