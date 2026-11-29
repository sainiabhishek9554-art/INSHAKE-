package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.MicNoiseProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Unified Full-Duplex Audio & Voice Pipeline Manager.
 *
 * Core Capabilities:
 * 1. Concurrent Full-Duplex Audio: AudioRecord VAD and TTS playback run concurrently.
 * 2. Hardware Acoustic Echo Cancellation (AEC): Attaches AcousticEchoCanceler, NoiseSuppressor,
 *    and AutomaticGainControl to the AudioRecord session to eliminate speaker feedback.
 * 3. Automatic Voice Barge-In: If user speaks over TTS on AEC-capable hardware, TTS is cut off
 *    instantly and speech recognition begins without requiring any button tap.
 * 4. Zero-Delay Tap-to-Interrupt: Mic button is ALWAYS active and tappable even while AI is speaking;
 *    tapping immediately stops TTS, cancels pending generation, and opens mic.
 * 5. Hardware Graceful Fallback: If device lacks hardware AEC, automatic voice barge-in during TTS
 *    is gated to prevent false-triggers from loud speaker output, while manual tap barge-in remains active.
 * 6. Visual Feedback & Conversation Context Preservation: Immediate pulse on barge-in; retains
 *    interrupted response content in conversation memory.
 */
class AudioPipelineManager private constructor(val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Default + Job())

    // State Flows
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isUserSpeaking = MutableStateFlow(false)
    val isUserSpeaking: StateFlow<Boolean> = _isUserSpeaking.asStateFlow()

    private val _isBargeInActive = MutableStateFlow(false)
    val isBargeInActive: StateFlow<Boolean> = _isBargeInActive.asStateFlow()

    private val _rmsAudioLevel = MutableStateFlow(0f)
    val rmsAudioLevel: StateFlow<Float> = _rmsAudioLevel.asStateFlow()

    private val _isAecSupported = MutableStateFlow(false)
    val isAecSupported: StateFlow<Boolean> = _isAecSupported.asStateFlow()

    private val _isAecEnabled = MutableStateFlow(true)
    val isAecEnabled: StateFlow<Boolean> = _isAecEnabled.asStateFlow()

    private val _micSensitivityThresholdDb = MutableStateFlow(3.0f)
    val micSensitivityThresholdDb: StateFlow<Float> = _micSensitivityThresholdDb.asStateFlow()

    private val _selectedMicProfile = MutableStateFlow(MicNoiseProfile.BALANCED)
    val selectedMicProfile: StateFlow<MicNoiseProfile> = _selectedMicProfile.asStateFlow()

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    private val _lastVoiceTriggerStatus = MutableStateFlow("Audio Pipeline Ready")
    val lastVoiceTriggerStatus: StateFlow<String> = _lastVoiceTriggerStatus.asStateFlow()

    private val _lastSpokenText = MutableStateFlow("")
    val lastSpokenText: StateFlow<String> = _lastSpokenText.asStateFlow()

    // TTS & SpeechRecognizer Engines
    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    private var speechRecognizer: SpeechRecognizer? = null

    // AudioRecord & Hardware Audio Effects
    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null
    private var vadJob: Job? = null
    private val isVadRecording = AtomicBoolean(false)

    // Callbacks
    var onSpeechRecognized: ((String) -> Unit)? = null
    var onSpeechPartial: ((String) -> Unit)? = null
    var onSpeakingStarted: (() -> Unit)? = null
    var onSpeakingFinished: (() -> Unit)? = null
    var onBargeInTriggered: ((source: String) -> Unit)? = null

    private var activeLanguageCode: String = "hi-IN"
    private var lastTtsEndTime: Long = 0L

    // Adaptive noise floor tracking
    private var adaptiveNoiseFloor = 0.04f
    private var consecutiveVoiceFrames = 0

    init {
        checkHardwareAecSupport()
        initTts()
    }

    private fun checkHardwareAecSupport() {
        val aecAvailable = try {
            AcousticEchoCanceler.isAvailable()
        } catch (e: Throwable) {
            false
        }
        _isAecSupported.value = aecAvailable
        _isAecEnabled.value = aecAvailable
        Log.i(TAG, "Hardware AcousticEchoCanceler available: $aecAvailable")
    }

    private fun initTts() {
        mainHandler.post {
            try {
                tts = TextToSpeech(context) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        isTtsInitialized = true
                        tts?.language = Locale("hi", "IN")
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _isSpeaking.value = true
                                onSpeakingStarted?.invoke()
                                startBargeInVadListener()
                            }

                            override fun onDone(utteranceId: String?) {
                                _isSpeaking.value = false
                                lastTtsEndTime = System.currentTimeMillis()
                                stopBargeInVadListener()
                                onSpeakingFinished?.invoke()
                            }

                            override fun onError(utteranceId: String?) {
                                _isSpeaking.value = false
                                lastTtsEndTime = System.currentTimeMillis()
                                stopBargeInVadListener()
                                onSpeakingFinished?.invoke()
                            }
                        })
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing TextToSpeech: ${e.message}")
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // TTS SPEECH SYNTHESIS & CONTROL
    // ──────────────────────────────────────────────────────────────────────────

    fun speak(
        text: String,
        languageCode: String = activeLanguageCode,
        onStart: (() -> Unit)? = null,
        onDone: (() -> Unit)? = null
    ) {
        val cleanText = text.replace(Regex("[*#_`~]"), "").trim()
        if (cleanText.isBlank()) return

        _lastSpokenText.value = cleanText
        activeLanguageCode = languageCode

        mainHandler.post {
            try {
                when {
                    languageCode.startsWith("hi") || languageCode.contains("haryanvi", ignoreCase = true) ||
                    languageCode.contains("bhojpuri", ignoreCase = true) || languageCode.contains("up", ignoreCase = true) -> {
                        tts?.language = Locale("hi", "IN")
                    }
                    languageCode.contains("punjabi", ignoreCase = true) || languageCode.startsWith("pa") -> {
                        tts?.language = Locale("pa", "IN")
                    }
                    languageCode.startsWith("ja") -> tts?.language = Locale.JAPANESE
                    languageCode.startsWith("fr") -> tts?.language = Locale.FRENCH
                    languageCode.startsWith("es") -> tts?.language = Locale("es", "ES")
                    else -> tts?.language = Locale.US
                }
            } catch (_: Exception) {
                tts?.language = Locale.US
            }

            try {
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "INSHAKE_PIPELINE_${System.currentTimeMillis()}")
                }
                _isSpeaking.value = true
                onStart?.invoke()
                tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, "INSHAKE_UTTERANCE")
                startBargeInVadListener()
            } catch (e: Throwable) {
                _isSpeaking.value = false
                Log.e(TAG, "Failed to speak: ${e.message}")
            }
        }
    }

    /**
     * Instantly halts TTS audio output cleanly and safely.
     */
    fun stopSpeaking() {
        mainHandler.post {
            try {
                tts?.stop()
            } catch (e: Throwable) {
                Log.w(TAG, "Error stopping TTS: ${e.message}")
            }
            _isSpeaking.value = false
            lastTtsEndTime = System.currentTimeMillis()
            stopBargeInVadListener()
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // HARDWARE ECHO-CANCELED VAD BARGE-IN ENGINE
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Starts background AudioRecord with AcousticEchoCanceler to detect user speech while TTS is playing.
     */
    private fun startBargeInVadListener() {
        if (!_isAecSupported.value || !_isAecEnabled.value) {
            // If device lacks hardware AEC, skip auto-barge-in to avoid speaker feedback
            return
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        if (isVadRecording.getAndSet(true)) return

        vadJob?.cancel()
        vadJob = scope.launch {
            val sampleRate = 16000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            val bufferSize = maxOf(minBufferSize, 1024 * 4)

            try {
                // VOICE_COMMUNICATION audio source activates hardware AEC DSP on Android devices
                val record = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    bufferSize
                )

                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    record.release()
                    isVadRecording.set(false)
                    return@launch
                }

                audioRecord = record

                // Attach Hardware Audio Effects to the session
                val sessionId = record.audioSessionId
                try {
                    if (AcousticEchoCanceler.isAvailable()) {
                        echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply {
                            enabled = true
                        }
                    }
                    if (NoiseSuppressor.isAvailable()) {
                        noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply {
                            enabled = true
                        }
                    }
                    if (AutomaticGainControl.isAvailable()) {
                        gainControl = AutomaticGainControl.create(sessionId)?.apply {
                            enabled = true
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error configuring hardware audio effects: ${e.message}")
                }

                record.startRecording()
                val buffer = ShortArray(512)
                consecutiveVoiceFrames = 0

                while (isActive && isVadRecording.get() && _isSpeaking.value) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSquares = 0.0
                        for (i in 0 until read) {
                            val sample = buffer[i] / 32768.0
                            sumSquares += sample * sample
                        }
                        val rms = Math.sqrt(sumSquares / read).toFloat()
                        _rmsAudioLevel.value = rms

                        // Dynamic noise floor
                        adaptiveNoiseFloor = (adaptiveNoiseFloor * 0.95f) + (rms * 0.05f)

                        // Barge-in threshold with AEC: speech rising clearly above background
                        val bargeInThreshold = maxOf(0.08f, adaptiveNoiseFloor * 2.2f)
                        if (rms >= bargeInThreshold) {
                            consecutiveVoiceFrames++
                            if (consecutiveVoiceFrames >= 3) {
                                // Confirmed user voice barge-in!
                                triggerBargeIn(source = "VOICE_AUTO")
                                break
                            }
                        } else {
                            consecutiveVoiceFrames = maxOf(0, consecutiveVoiceFrames - 1)
                        }
                    }
                    delay(20L)
                }
            } catch (e: Exception) {
                Log.e(TAG, "VAD barge-in loop error: ${e.message}")
            } finally {
                releaseAudioRecordInternal()
                isVadRecording.set(false)
            }
        }
    }

    private fun stopBargeInVadListener() {
        isVadRecording.set(false)
        vadJob?.cancel()
        releaseAudioRecordInternal()
    }

    private fun releaseAudioRecordInternal() {
        try {
            echoCanceler?.release()
            noiseSuppressor?.release()
            gainControl?.release()
            echoCanceler = null
            noiseSuppressor = null
            gainControl = null

            audioRecord?.let {
                if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    it.stop()
                }
                it.release()
            }
            audioRecord = null
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing AudioRecord: ${e.message}")
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BARGE-IN TRIGGER & HANDOFF
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Executes instant barge-in interruption.
     * Cuts off TTS immediately, provides visual feedback pulse, and starts listening for user speech.
     */
    fun triggerBargeIn(source: String = "MANUAL_TAP") {
        Log.i(TAG, "⚡ Interruption triggered (source: $source)")
        stopSpeaking()

        // Visual feedback pulse
        _isBargeInActive.value = true
        scope.launch {
            delay(600L)
            _isBargeInActive.value = false
        }

        onBargeInTriggered?.invoke(source)

        // Seamlessly start listening for user's follow-up speech
        mainHandler.post {
            startListeningInternal(activeLanguageCode)
        }
    }

    /**
     * Always-tappable mic action:
     * - If speaking -> interrupts immediately (barge-in) and starts listening.
     * - If listening -> stops listening.
     * - If idle -> starts listening.
     */
    fun onMicTapped(languageCode: String = activeLanguageCode) {
        activeLanguageCode = languageCode
        if (_isSpeaking.value) {
            triggerBargeIn(source = "MIC_TAP_INTERRUPT")
        } else if (_isListening.value) {
            stopListening()
        } else {
            startListening(languageCode)
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // SPEECH RECOGNITION (VOICE-TO-TEXT)
    // ──────────────────────────────────────────────────────────────────────────

    fun startListening(languageCode: String = activeLanguageCode) {
        activeLanguageCode = languageCode
        mainHandler.post {
            startListeningInternal(languageCode)
        }
    }

    private fun startListeningInternal(languageCode: String) {
        // If speaking, stop TTS first cleanly
        if (_isSpeaking.value) {
            stopSpeaking()
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _lastVoiceTriggerStatus.value = "⚠️ Microphone permission missing"
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _lastVoiceTriggerStatus.value = "⚠️ Speech recognition unavailable"
            return
        }

        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {}

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _isUserSpeaking.value = false
                        _lastVoiceTriggerStatus.value = "🎙️ Listening (Speak now)..."
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                        _isUserSpeaking.value = true
                        _lastVoiceTriggerStatus.value = "🗣️ Voice input received..."
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val norm = (rmsdB.coerceIn(0f, 10f) / 10f)
                        _rmsAudioLevel.value = norm
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _isUserSpeaking.value = false
                        _rmsAudioLevel.value = 0f
                        _lastVoiceTriggerStatus.value = "⚡ Processing speech..."
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _isUserSpeaking.value = false
                        _rmsAudioLevel.value = 0f
                        _lastVoiceTriggerStatus.value = "Idle"
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _isUserSpeaking.value = false
                        _rmsAudioLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim()

                        if (!text.isNullOrBlank()) {
                            _recognizedText.value = text
                            _lastVoiceTriggerStatus.value = "✨ \"$text\""
                            onSpeechRecognized?.invoke(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            _recognizedText.value = text
                            _lastVoiceTriggerStatus.value = "🗣️ \"$text...\""
                            onSpeechPartial?.invoke(text)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }

            speechRecognizer?.startListening(intent)
            _isListening.value = true
        } catch (e: Exception) {
            _isListening.value = false
            _lastVoiceTriggerStatus.value = "⚠️ Error: ${e.message}"
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {}
            _isListening.value = false
            _isUserSpeaking.value = false
            _rmsAudioLevel.value = 0f
        }
    }

    fun setAecEnabled(enabled: Boolean) {
        _isAecEnabled.value = enabled && _isAecSupported.value
    }

    fun shutdown() {
        stopSpeaking()
        stopListening()
        stopBargeInVadListener()
        mainHandler.post {
            try {
                tts?.shutdown()
            } catch (_: Exception) {}
        }
    }

    companion object {
        private const val TAG = "AudioPipelineManager"

        @Volatile
        private var instance: AudioPipelineManager? = null

        fun getInstance(context: Context): AudioPipelineManager {
            return instance ?: synchronized(this) {
                instance ?: AudioPipelineManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
