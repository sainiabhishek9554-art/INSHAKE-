package com.example.system

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.ui.components.OrbVisualState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * FloatModeManager: Master Orchestrator for INSHAKE Floating AI Assistant & Wake-Word Architecture.
 *
 * ORCHESTRATION PIPELINE:
 * 1. Wake detected (Silent wake-word layer) ->
 * 2. Orb animation (Listening state) ->
 * 3. Audio Focus acquired (Transient duck) ->
 * 4. Single-shot SpeechRecognizer capture session (single chime max, zero continuous beeping) ->
 * 5. Command routed to query handler (or clean exit if dismiss intent) ->
 * 6. TTS response delivered ->
 * 7. Audio Focus released & clean mic handoff back to silent WakeWordService.
 */
object FloatModeManager {

    private const val TAG = "FloatModeManager"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val managerScope = CoroutineScope(Dispatchers.Main + Job())

    enum class FloatState {
        IDLE_WAKE_WORD,     // Silent wake-word listening on AudioRecord; Audio Focus FREE
        WAKE_DETECTED,      // Wake word recognized; transitioning mic
        CAPTURING_COMMAND,  // Continuous VAD-based Speech capture active; Audio Focus HELD
        PROCESSING_AI,      // Parsing intent or invoking Gemini/tools
        SPEAKING_REPLY,     // TTS speaking answer to user (Barge-in active)
        SESSION_CLOSING,    // Slow fade-out over ~1s before returning to idle
        PAUSED_BATTERY      // Manually paused for battery conservation
    }

    private val _currentState = MutableStateFlow(FloatState.IDLE_WAKE_WORD)
    val currentState: StateFlow<FloatState> = _currentState.asStateFlow()

    // Continuous Conversation Session State
    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _sessionTurnCount = MutableStateFlow(0)
    val sessionTurnCount: StateFlow<Int> = _sessionTurnCount.asStateFlow()

    private val _lastCapturedCommand = MutableStateFlow("")
    val lastCapturedCommand: StateFlow<String> = _lastCapturedCommand.asStateFlow()

    private val _isMuteChimeEnabled = MutableStateFlow(false)
    val isMuteChimeEnabled: StateFlow<Boolean> = _isMuteChimeEnabled.asStateFlow()

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false

    private var silenceTimeoutJob: Job? = null
    private var activeLanguageCode: String = "hi-IN"
    private const val DEFAULT_SILENCE_TIMEOUT_MS = 8000L // 8 seconds generous timeout for unhurried, natural user response without boundation

    var onCommandCaptured: ((String) -> Unit)? = null
    var onFastLaneAction: ((action: FastLaneAction, originalQuery: String, startTime: Long) -> Unit)? = null
    var onSlowLaneQuery: ((query: String, startTime: Long) -> Unit)? = null
    var onDismissRequested: ((isHindi: Boolean) -> Unit)? = null
    var onBargeInTriggered: (() -> Unit)? = null
    var onSessionClosed: (() -> Unit)? = null

    // Reference to active VoiceSpeechManager for continuous captures
    private var voiceSpeechManager: VoiceSpeechManager? = null

    fun registerVoiceManager(manager: VoiceSpeechManager) {
        this.voiceSpeechManager = manager
        manager.onBargeInDetected = {
            handleBargeIn()
        }
    }

    fun unregisterVoiceManager(manager: VoiceSpeechManager) {
        if (this.voiceSpeechManager == manager) {
            this.voiceSpeechManager = null
        }
    }

    fun isAiSpeakingOrProcessing(): Boolean {
        val state = _currentState.value
        return state == FloatState.SPEAKING_REPLY || state == FloatState.PROCESSING_AI
    }

    /**
     * Called by VoiceLockedWakeService when wake word ("hii inu" or custom phrase) is heard.
     * If already speaking or processing, or if acoustic echo is clearing, ignores wake trigger so AI completes smoothly.
     * Otherwise opens a new continuous multi-turn conversation session.
     */
    fun onWakeWordDetected(keyword: String) {
        mainHandler.post {
            if (_currentState.value == FloatState.SPEAKING_REPLY || 
                _currentState.value == FloatState.PROCESSING_AI ||
                VoiceSpeechManager.globalIsSpeaking ||
                VoiceSpeechManager.isWithinTtsEchoCooldown()) {
                Log.i(TAG, "AI is speaking response or reverberation is clearing. Discarding wake trigger to prevent self-interruption.")
                return@post
            }

            if (_currentState.value == FloatState.CAPTURING_COMMAND && _isSessionActive.value) {
                Log.i(TAG, "Already listening in active session; ignoring duplicate wake trigger")
                return@post
            }

            Log.i(TAG, "Wake word trigger: \"$keyword\". Opening Continuous Conversation Session.")
            openConversationSession()
        }
    }

    /**
     * Opens a continuous conversation session.
     * Mic will remain open across turns until user stops responding for 8 seconds, says dismiss, or manual tap.
     */
    fun openConversationSession(languageCode: String = "hi-IN") {
        activeLanguageCode = languageCode
        _isSessionActive.value = true
        _sessionTurnCount.value = 0
        _currentState.value = FloatState.WAKE_DETECTED

        // 1. Visually wake orb to LISTENING
        FloatingOverlayController.setListening(true)
        FloatingOverlayController.setVisualState(OrbVisualState.LISTENING)

        // 2. Acquire Audio Focus for conversation
        requestAudioFocus()

        // 3. Stop background wake-word listener so mic is fully available
        VoiceLockedWakeService.instance?.pauseListening(manual = false)
        WakeWordService.instance?.pauseListening(manual = false)

        // 4. Start turn capture
        startContinuousTurn(languageCode)
    }

    /**
     * Starts a single turn capture inside the continuous conversation session.
     * Uses VAD endpointing and arms the strict 5-second silence auto-stop timer.
     * If user does not respond within 5 seconds, automatically stops conversation session without reopening the mic.
     */
    fun startContinuousTurn(languageCode: String = activeLanguageCode) {
        val vm = voiceSpeechManager ?: return
        activeLanguageCode = languageCode

        _currentState.value = FloatState.CAPTURING_COMMAND
        _sessionTurnCount.value += 1
        FloatingOverlayController.setListening(true)
        FloatingOverlayController.setSpeaking(false)
        FloatingOverlayController.setProcessing(false)
        FloatingOverlayController.setVisualState(OrbVisualState.LISTENING)

        // Ensure background AudioRecord is stopped so mic is dedicated to speech recognition
        VoiceLockedWakeService.instance?.pauseListening(manual = false)
        WakeWordService.instance?.pauseListening(manual = false)

        // Start 8-second silence timeout countdown (auto-stops if no user response)
        startSilenceTimeoutTimer()

        vm.startContinuousTurnCapture(
            languageCode = languageCode,
            onResult = { recognizedText ->
                cancelSilenceTimeoutTimer()
                handleCommandCaptured(recognizedText)
            },
            onError = { errorReason ->
                Log.i(TAG, "Turn ended or idle: $errorReason. Auto-stopping conversation session.")
                cancelSilenceTimeoutTimer()
                // Auto-stop conversation immediately if user is not responding.
                // Do NOT repeatedly reopen mic or loop SpeechRecognizer.
                if (_isSessionActive.value) {
                    closeConversationSession(silent = true)
                } else {
                    returnToWakeWordListening()
                }
            },
            onPartial = {
                // When partial speech is received, user is speaking -> cancel/reset silence timeout
                cancelSilenceTimeoutTimer()
            }
        )
    }

    /**
     * Initiates a single-shot capture session (e.g. for fallback).
     */
    fun startSingleCommandSession(languageCode: String = "hi-IN") {
        openConversationSession(languageCode)
    }

    /**
     * Starts the 8-second silence timer.
     * If no speech occurs within 8 seconds, auto-stops conversation session silently and goes to standby,
     * waiting ONLY for the wake-up command ("hii inu" / custom phrase) or manual tap.
     */
    private fun startSilenceTimeoutTimer() {
        cancelSilenceTimeoutTimer()
        silenceTimeoutJob = managerScope.launch {
            kotlinx.coroutines.delay(DEFAULT_SILENCE_TIMEOUT_MS)
            if (_isSessionActive.value && _currentState.value == FloatState.CAPTURING_COMMAND) {
                Log.i(TAG, "Silence timeout (8s) reached with no user response. Auto-stopping conversation session.")
                voiceSpeechManager?.stopListening()
                closeConversationSession(silent = true)
            }
        }
    }

    private fun cancelSilenceTimeoutTimer() {
        silenceTimeoutJob?.cancel()
        silenceTimeoutJob = null
    }

    /**
     * Handles Barge-in interruption:
     * User speaks while AI is answering or processing.
     * Stops TTS immediately, cancels in-flight AI API request, and captures new input.
     */
    fun handleBargeIn() {
        mainHandler.post {
            Log.i(TAG, "⚡ Barge-in executed: Halting TTS and capturing user interruption.")
            voiceSpeechManager?.stopSpeaking()
            onBargeInTriggered?.invoke()
            cancelSilenceTimeoutTimer()

            _isSessionActive.value = true
            startContinuousTurn(activeLanguageCode)
        }
    }

    /**
     * Handles captured command text:
     * - Checks for dismiss intents ("band ho jao", "shut down", etc.)
     * - Routes valid queries to FloatingAiService
     * - Fast-lane actions execute without closing the session!
     */
    private fun handleCommandCaptured(text: String) {
        val startTime = System.currentTimeMillis()
        _lastCapturedCommand.value = text
        FloatingOverlayController.setTranscript(text)
        FloatingOverlayController.setListening(false)

        // Instantly switch visual state to acknowledged/processing
        _currentState.value = FloatState.PROCESSING_AI
        FloatingOverlayController.setProcessing(true)
        FloatingOverlayController.setVisualState(OrbVisualState.PROCESSING)

        val clean = text.lowercase().trim()

        // 1. Check if user spoke a voice dismiss command
        if (isVoiceDismissCommand(clean)) {
            Log.i(TAG, "[LANE: FAST] Voice dismiss command recognized: \"$text\". Closing session.")
            val isHindi = isHindiDismiss(clean)
            closeConversationSession(silent = false, isHindi = isHindi)
            return
        }

        // 2. High-speed local IntentRouter check
        when (val route = IntentRouter.route(text)) {
            is RouteResult.FastLane -> {
                Log.i(TAG, "[LANE: FAST] Matched intent ${route.action.javaClass.simpleName} in ${route.matchTimeMs}ms (query=\"$text\")")
                _currentState.value = FloatState.PROCESSING_AI
                if (onFastLaneAction != null) {
                    onFastLaneAction?.invoke(route.action, text, startTime)
                } else {
                    onCommandCaptured?.invoke(text)
                }
            }
            is RouteResult.SlowLane -> {
                Log.i(TAG, "[LANE: SLOW] Fallthrough to API (reason=${route.reason}, query=\"$text\")")
                _currentState.value = FloatState.PROCESSING_AI
                if (onSlowLaneQuery != null) {
                    onSlowLaneQuery?.invoke(text, startTime)
                } else {
                    onCommandCaptured?.invoke(text)
                }
            }
        }
    }

    private fun handleCommandError(errorReason: String) {
        Log.i(TAG, "Command capture error: $errorReason")
        if (!_isSessionActive.value) {
            FloatingOverlayController.setListening(false)
            FloatingOverlayController.setProcessing(false)
            returnToWakeWordListening()
        }
    }

    fun setSpeakingState(speaking: Boolean) {
        mainHandler.post {
            if (speaking) {
                _currentState.value = FloatState.SPEAKING_REPLY
                FloatingOverlayController.setSpeaking(true)
                FloatingOverlayController.setListening(false)
                FloatingOverlayController.setProcessing(false)
                FloatingOverlayController.setVisualState(OrbVisualState.SPEAKING)
            }
        }
    }

    /**
     * Called when AI finishes processing and TTS speaking ends.
     * In Continuous Conversation Mode:
     * - Reopens mic automatically after a brief 550ms echo grace period without repeating wake word!
     * - Allows user to respond clearly without any boundary or rush.
     * - Arms 8s silence timeout if user decides to stay quiet.
     */
    fun onAiProcessingAndSpeakingCompleted() {
        mainHandler.postDelayed({
            FloatingOverlayController.setSpeaking(false)
            FloatingOverlayController.setProcessing(false)

            if (_isSessionActive.value) {
                Log.i(TAG, "AI speech completed. Seamlessly reopening microphone for user follow-up response without restriction.")
                startContinuousTurn(activeLanguageCode)
            } else {
                returnToWakeWordListening()
            }
        }, 550L) // 550ms acoustic room settling delay
    }

    /**
     * Closes the active conversation session.
     * If silent = true (e.g. silence timeout after 8 seconds), puts system into Sleep Mode.
     * Mic is immediately stopped, never reopens in loop, and awaits 'hii inu' wake word.
     */
    fun closeConversationSession(silent: Boolean = false, isHindi: Boolean = false) {
        cancelSilenceTimeoutTimer()
        _isSessionActive.value = false
        voiceSpeechManager?.stopListening()
        onSessionClosed?.invoke()

        if (silent) {
            _currentState.value = FloatState.SESSION_CLOSING
            FloatingOverlayController.setVisualState(OrbVisualState.CLOSING)
            FloatingOverlayController.setListening(false)
            FloatingOverlayController.setSpeaking(false)
            FloatingOverlayController.setProcessing(false)

            mainHandler.postDelayed({
                returnToWakeWordListening()
            }, 300L) // Fast, smooth 300ms transition directly into sleep mode
        } else {
            onDismissRequested?.invoke(isHindi)
        }
    }

    private var appContext: Context? = null

    fun init(context: Context) {
        this.appContext = context.applicationContext
    }

    /**
     * Hands the microphone back to VoiceLockedWakeService and abandons audio focus.
     * Assistant remains in Sleep Mode waiting ONLY for wake word ("hii inu" / custom phrase).
     */
    fun returnToWakeWordListening(context: Context? = null) {
        cancelSilenceTimeoutTimer()
        _isSessionActive.value = false
        voiceSpeechManager?.stopListening()
        _currentState.value = FloatState.IDLE_WAKE_WORD
        FloatingOverlayController.setListening(false)
        FloatingOverlayController.setSpeaking(false)
        FloatingOverlayController.setProcessing(false)
        FloatingOverlayController.setVisualState(OrbVisualState.IDLE)

        // Release Audio Focus so other apps' audio (Spotify, etc.) continues normally
        releaseAudioFocus()

        val ctx = context?.applicationContext ?: appContext ?: voiceSpeechManager?.context
        if (ctx == null) return

        val biometricManager = VoiceBiometricManager.getInstance(ctx)
        val isHandsFreeEnabled = biometricManager.isHandsFreeVoiceEnabled.value
        val isFloatingRunning = FloatingOverlayController.isServiceRunning.value
        val shouldListen = isHandsFreeEnabled || isFloatingRunning

        if (!shouldListen) {
            Log.i(TAG, "Hands-Free voice listener and Float Mode inactive. Microphone released.")
            WakeWordService.stopServiceSafely(ctx)
            VoiceLockedWakeService.stopServiceSafely(ctx)
            return
        }

        // Re-arm silent WakeWordService waiting strictly for wake word
        val wwService = WakeWordService.instance
        if (wwService != null) {
            if (!WakeWordService.isPausedForBattery.value) {
                wwService.resumeListening()
                Log.i(TAG, "WakeWordService resumed for wake word standby.")
            }
        } else if (!WakeWordService.isPausedForBattery.value) {
            WakeWordService.startServiceSafely(ctx)
            Log.i(TAG, "Starting WakeWordService silently for wake word standby.")
        }

        val vlService = VoiceLockedWakeService.instance
        if (vlService != null && !VoiceLockedWakeService.isPausedForBattery.value) {
            vlService.resumeListening()
        }
    }

    /**
     * Orb click handler:
     * - If in idle wake-word mode: opens continuous conversation session.
     * - If currently speaking: interrupts AI (barge-in).
     * - If currently listening: pauses or closes session.
     */
    fun onOrbClicked(languageCode: String = "hi-IN") {
        when (_currentState.value) {
            FloatState.IDLE_WAKE_WORD, FloatState.PAUSED_BATTERY -> {
                requestAudioFocus()
                openConversationSession(languageCode)
            }
            FloatState.CAPTURING_COMMAND -> {
                if (_isSessionActive.value) {
                    closeConversationSession(silent = true)
                } else {
                    voiceSpeechManager?.stopListening()
                    returnToWakeWordListening()
                }
            }
            FloatState.SPEAKING_REPLY -> {
                handleBargeIn()
            }
            FloatState.PROCESSING_AI -> {
                handleBargeIn()
            }
            else -> {
                // Ignore while closing
            }
        }
    }

    fun pauseFloatModeForBattery(context: Context) {
        _currentState.value = FloatState.PAUSED_BATTERY
        WakeWordService.pauseService(context)
        releaseAudioFocus()
        Log.i(TAG, "Float Mode paused for battery savings")
    }

    fun resumeFloatMode(context: Context) {
        _currentState.value = FloatState.IDLE_WAKE_WORD
        WakeWordService.resumeService(context)
        Log.i(TAG, "Float Mode resumed")
    }

    fun setMuteChime(enabled: Boolean) {
        _isMuteChimeEnabled.value = enabled
    }

    private fun requestAudioFocus() {
        if (audioManager == null) {
            audioManager = voiceSpeechManager?.context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }
        val am = audioManager ?: return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()

                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { /* handle duck */ }
                    .build()
                audioFocusRequest = request
                am.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            hasAudioFocus = true
        } catch (e: Exception) {
            Log.w(TAG, "Error requesting audio focus: ${e.message}")
        }
    }

    private fun releaseAudioFocus() {
        val am = audioManager ?: return
        if (!hasAudioFocus) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error abandoning audio focus: ${e.message}")
        } finally {
            hasAudioFocus = false
        }
    }

    private fun temporarilyMuteSystemChime() {
        val am = audioManager ?: return
        try {
            am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_MUTE, 0)
            mainHandler.postDelayed({
                try {
                    am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_UNMUTE, 0)
                } catch (_: Exception) {}
            }, 350L)
        } catch (e: Exception) {
            // Volume adjustment permission may not be available on some OEM builds
        }
    }

    private fun isVoiceDismissCommand(q: String): Boolean {
        val clean = q.lowercase().trim()
        val dismissPhrases = listOf(
            "band ho jao", "band ho ja", "band karo", "band kro", "band kar do", "band kr do",
            "band kar de", "band kr de", "band kar", "band kr",
            "chup ho jao", "chup ho ja", "chup raho", "chup kar", "chup kro", "chup",
            "hat jao", "hat ja", "hatao", "hata do", "gayab ho jao", "chale jao", "alvida",
            "ruk jao", "bas karo", "bas kro", "bas ho gaya", "bas",
            "shut down", "shutdown", "stop", "stop listening", "go away", "close this",
            "turn off float mode", "turn off floating mode", "stop float mode", "stop floating mode",
            "dismiss", "exit", "close overlay", "sleep", "goodbye", "bye", "bye bye"
        )
        return dismissPhrases.any { phrase ->
            clean == phrase || clean.startsWith("$phrase ") || clean.endsWith(" $phrase") ||
                    clean == "$phrase inshake" || clean == "inshake $phrase" ||
                    clean == "hey inshake $phrase" || clean == "ok inshake $phrase"
        }
    }

    private fun isHindiDismiss(q: String): Boolean {
        val hindiKeywords = listOf("band", "chup", "hat", "gayab", "chale", "alvida", "ruk", "bas")
        return hindiKeywords.any { q.contains(it) }
    }
}
