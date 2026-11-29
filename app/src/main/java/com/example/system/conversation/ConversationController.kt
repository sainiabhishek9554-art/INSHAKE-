package com.example.system.conversation

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.system.VoiceSpeechManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * ConversationController: Shared Continuous Conversational Engine.
 *
 * Single source of truth driving both Float Mode (Floating HUD / Orb) and Main Screen UI.
 * Implements a unified state machine (IDLE -> LISTENING -> PROCESSING -> SPEAKING -> GRACE)
 * powered by continuous AudioRecord capture + real-time Silero VAD frame-by-frame classification.
 */
class ConversationController private constructor(private val context: Context) {

    companion object {
        private const val TAG = "ConversationController"
        const val TRAILING_SILENCE_MS = 700L // ~700ms trailing silence to endpoint user turn
        const val GRACE_PERIOD_MS = 5000L    // 5s grace window for hands-free follow-up turns
        const val MINIMUM_SPEECH_DURATION_MS = 250L

        @Volatile
        private var INSTANCE: ConversationController? = null

        fun getInstance(context: Context): ConversationController {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ConversationController(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val controllerScope = CoroutineScope(Dispatchers.Main + Job())

    private val audioSessionManager = AudioSessionManager.getInstance(context)

    private val _state = MutableStateFlow(ConversationState.IDLE)
    val state: StateFlow<ConversationState> = _state.asStateFlow()

    private val _uiModel = MutableStateFlow(ConversationUiModel())
    val uiModel: StateFlow<ConversationUiModel> = _uiModel.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _vadConfidence = MutableStateFlow(0f)
    val vadConfidence: StateFlow<Float> = _vadConfidence.asStateFlow()

    private val _recognizedPrompt = MutableStateFlow("")
    val recognizedPrompt: StateFlow<String> = _recognizedPrompt.asStateFlow()

    private val _aiResponseText = MutableStateFlow("")
    val aiResponseText: StateFlow<String> = _aiResponseText.asStateFlow()

    // Internal Audio Buffering
    private val pcmAudioBuffer = ByteArrayOutputStream()
    private var speechStartTimeMs = 0L
    private var lastSpeechDetectedTimeMs = 0L

    private var graceJob: Job? = null
    private var processingJob: Job? = null

    // Callbacks for external AI execution & TTS synthesis
    var onTurnCompleted: ((prompt: String) -> Unit)? = null
    var onBargeInDetected: (() -> Unit)? = null

    // Reference to VoiceSpeechManager for STT and TTS coordination
    private var voiceSpeechManager: VoiceSpeechManager? = null

    init {
        // Register raw audio frame + VAD callback from the continuous AudioRecord pipeline
        audioSessionManager.addFrameListener { pcmFrame, rms, vadResult ->
            handleAudioFrame(pcmFrame, rms, vadResult)
        }
    }

    fun attachVoiceSpeechManager(manager: VoiceSpeechManager) {
        this.voiceSpeechManager = manager
    }

    /**
     * Continuous Frame Analysis & State Machine Loop.
     * Evaluates Silero VAD frame classifications and drives state transitions.
     */
    private fun handleAudioFrame(pcmFrame: ShortArray, frameRms: Float, vadResult: VadProcessor.VadResult) {
        val now = System.currentTimeMillis()

        _rmsLevel.value = frameRms
        _vadConfidence.value = vadResult.probability

        when (_state.value) {
            ConversationState.IDLE -> {
                // In IDLE: Audio stream is continuously monitored by Silero VAD without heavy buffering
                _uiModel.value = _uiModel.value.copy(
                    state = ConversationState.IDLE,
                    rmsAudioLevel = frameRms,
                    vadProbability = vadResult.probability,
                    statusText = "Standby • Say 'Inshake' or Tap Mic"
                )
            }

            ConversationState.LISTENING -> {
                // Accumulate raw PCM into turn buffer
                val byteBuffer = ByteBuffer.allocate(pcmFrame.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (s in pcmFrame) byteBuffer.putShort(s)
                synchronized(pcmAudioBuffer) {
                    pcmAudioBuffer.write(byteBuffer.array())
                }

                if (vadResult.isSpeech) {
                    if (speechStartTimeMs == 0L) speechStartTimeMs = now
                    lastSpeechDetectedTimeMs = now
                }

                _uiModel.value = _uiModel.value.copy(
                    state = ConversationState.LISTENING,
                    rmsAudioLevel = frameRms,
                    vadProbability = vadResult.probability,
                    statusText = "Listening • Speaking..."
                )

                // Check for Trailing Silence Endpointing (~700ms after speech started)
                if (speechStartTimeMs > 0L && (now - lastSpeechDetectedTimeMs >= TRAILING_SILENCE_MS)) {
                    val speechDuration = lastSpeechDetectedTimeMs - speechStartTimeMs
                    if (speechDuration >= MINIMUM_SPEECH_DURATION_MS) {
                        mainHandler.post {
                            endpointSpeechTurn()
                        }
                    } else {
                        // Glitch/short noise: reset speech timer but keep listening
                        speechStartTimeMs = 0L
                    }
                }
            }

            ConversationState.SPEAKING -> {
                // Concurrently run VAD during TTS playback for Automatic Voice Barge-In
                _uiModel.value = _uiModel.value.copy(
                    state = ConversationState.SPEAKING,
                    rmsAudioLevel = frameRms,
                    vadProbability = vadResult.probability,
                    statusText = "Speaking response (Barge-in armed)"
                )

                if (vadResult.isSpeech && vadResult.probability >= 0.70f) {
                    Log.i(TAG, "⚡ Automatic Voice Barge-In detected during TTS output!")
                    mainHandler.post {
                        triggerBargeIn()
                    }
                }
            }

            ConversationState.GRACE -> {
                // During post-speech Grace window: any user speech immediately resets to LISTENING without wake word
                if (vadResult.isSpeech) {
                    Log.i(TAG, "Speech detected during Grace window -> Re-opening LISTENING")
                    mainHandler.post {
                        graceJob?.cancel()
                        startListeningSession()
                    }
                }
            }

            ConversationState.PROCESSING -> {
                _uiModel.value = _uiModel.value.copy(
                    state = ConversationState.PROCESSING,
                    rmsAudioLevel = frameRms,
                    vadProbability = vadResult.probability,
                    statusText = "Thinking & Generating..."
                )
            }
        }
    }

    /**
     * Manual user tap override (tapped Mic icon on screen or HUD).
     */
    fun manualUserTrigger() {
        Log.i(TAG, "Manual user trigger received (Current State: ${_state.value})")
        graceJob?.cancel()
        if (_state.value == ConversationState.SPEAKING) {
            triggerBargeIn()
        } else {
            startListeningSession()
        }
    }

    /**
     * Transitions state to LISTENING and prepares PCM audio accumulator.
     */
    fun startListeningSession() {
        graceJob?.cancel()
        processingJob?.cancel()

        // Ensure persistent AudioRecord session is active
        audioSessionManager.startAudioSession()

        synchronized(pcmAudioBuffer) {
            pcmAudioBuffer.reset()
        }
        speechStartTimeMs = 0L
        lastSpeechDetectedTimeMs = System.currentTimeMillis()

        _state.value = ConversationState.LISTENING
        _uiModel.value = _uiModel.value.copy(
            state = ConversationState.LISTENING,
            statusText = "Listening (Speak naturally)...",
            liveAssistantResponse = ""
        )

        // Inform VoiceSpeechManager to capture SpeechRecognizer turn
        voiceSpeechManager?.let { vsm ->
            vsm.startContinuousTurnCapture(
                languageCode = "hi-IN",
                onResult = { recognizedText ->
                    if (recognizedText.isNotBlank()) {
                        _recognizedPrompt.value = recognizedText
                        _uiModel.value = _uiModel.value.copy(currentTurnTranscript = recognizedText)
                        if (_state.value == ConversationState.LISTENING) {
                            endpointSpeechTurn(recognizedText)
                        }
                    }
                },
                onError = {
                    Log.w(TAG, "SpeechRecognizer warning: $it")
                },
                onPartial = { partial ->
                    if (partial.isNotBlank()) {
                        _recognizedPrompt.value = partial
                        _uiModel.value = _uiModel.value.copy(currentTurnTranscript = partial)
                    }
                }
            )
        }
    }

    /**
     * Ends the speech turn and transitions to PROCESSING.
     */
    fun endpointSpeechTurn(forcedTranscript: String? = null) {
        if (_state.value != ConversationState.LISTENING) return

        _state.value = ConversationState.PROCESSING
        val prompt = forcedTranscript ?: _recognizedPrompt.value

        _uiModel.value = _uiModel.value.copy(
            state = ConversationState.PROCESSING,
            statusText = "Synthesizing AI Response...",
            currentTurnTranscript = prompt
        )

        Log.i(TAG, "Speech turn endpointed: \"$prompt\"")
        onTurnCompleted?.invoke(prompt)
    }

    /**
     * Called when AI response is ready and TTS begins playing.
     */
    fun onAiResponseSpeaking(responseText: String) {
        _aiResponseText.value = responseText
        _state.value = ConversationState.SPEAKING
        _uiModel.value = _uiModel.value.copy(
            state = ConversationState.SPEAKING,
            liveAssistantResponse = responseText,
            statusText = "AI Speaking (Tap or speak to interrupt)"
        )
    }

    /**
     * Called when TTS finishes speaking normally. Starts the GRACE period countdown.
     */
    fun onAiSpeakingFinished() {
        if (_state.value != ConversationState.SPEAKING) return

        _state.value = ConversationState.GRACE
        startGracePeriodTimer()
    }

    private fun startGracePeriodTimer() {
        graceJob?.cancel()
        graceJob = controllerScope.launch {
            val totalSeconds = (GRACE_PERIOD_MS / 1000L).toInt()
            for (sec in totalSeconds downTo 1) {
                _uiModel.value = _uiModel.value.copy(
                    state = ConversationState.GRACE,
                    graceRemainingSeconds = sec,
                    statusText = "Listening for follow-up ($sec s)..."
                )
                delay(1000L)
            }

            // Grace window expired with no speech -> cleanly return to IDLE
            if (_state.value == ConversationState.GRACE) {
                _state.value = ConversationState.IDLE
                _uiModel.value = _uiModel.value.copy(
                    state = ConversationState.IDLE,
                    graceRemainingSeconds = 0,
                    statusText = "Ready (Say 'Inshake' or Tap Mic)"
                )
                Log.i(TAG, "Grace period ended cleanly. System in IDLE.")
            }
        }
    }

    /**
     * Voice Barge-In: immediately cuts TTS, ducks audio, and opens LISTENING.
     */
    fun triggerBargeIn() {
        Log.i(TAG, "Barge-in executed: Stopping TTS and resuming conversation turn.")
        voiceSpeechManager?.stopSpeaking()
        onBargeInDetected?.invoke()
        startListeningSession()
    }

    /**
     * Clean shutdown of the conversational engine.
     */
    fun stopConversationSession() {
        graceJob?.cancel()
        processingJob?.cancel()
        voiceSpeechManager?.stopSpeaking()
        audioSessionManager.stopAudioSession()
        _state.value = ConversationState.IDLE
        _uiModel.value = _uiModel.value.copy(
            state = ConversationState.IDLE,
            statusText = "Session Idle"
        )
    }
}
