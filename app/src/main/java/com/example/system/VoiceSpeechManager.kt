package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.KeyguardManager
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
import com.example.ui.components.OrbVisualState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import com.example.data.model.MicNoiseProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.Locale

/**
 * Real-time voice-to-text listener & speech synthesizer engine using Android SpeechRecognizer API.
 * Supports full-duplex AEC voice barge-in, zero-latency manual interruption, single-shot prompts,
 * continuous hands-free listening loops, partial streaming recognition, RMS audio metering, and
 * intelligent acoustic echo suppression.
 */
class VoiceSpeechManager(val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val vadScope = CoroutineScope(Dispatchers.Default + Job())

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    // Background AudioRecord & Hardware Effects for Auto Barge-In
    private var vadJob: Job? = null
    private val isVadRecording = AtomicBoolean(false)
    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null

    private val _isAecSupported = MutableStateFlow(false)
    val isAecSupported: StateFlow<Boolean> = _isAecSupported.asStateFlow()

    private val _isBargeInActive = MutableStateFlow(false)
    val isBargeInActive: StateFlow<Boolean> = _isBargeInActive.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isUserSpeaking = MutableStateFlow(false)
    val isUserSpeaking: StateFlow<Boolean> = _isUserSpeaking.asStateFlow()

    private val _isHandsFreeMode = MutableStateFlow(false)
    val isHandsFreeMode: StateFlow<Boolean> = _isHandsFreeMode.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsAudioLevel = MutableStateFlow(0f)
    val rmsAudioLevel: StateFlow<Float> = _rmsAudioLevel.asStateFlow()

    // 🎚️ Microphone Trigger Sensitivity & Noise Gate State
    private val _micSensitivityThresholdDb = MutableStateFlow(3.0f) // 0.5f - 9.5f dB scale
    val micSensitivityThresholdDb: StateFlow<Float> = _micSensitivityThresholdDb.asStateFlow()

    private val _selectedMicProfile = MutableStateFlow(MicNoiseProfile.BALANCED)
    val selectedMicProfile: StateFlow<MicNoiseProfile> = _selectedMicProfile.asStateFlow()

    private val _isNoiseSuppressionEnabled = MutableStateFlow(true)
    val isNoiseSuppressionEnabled: StateFlow<Boolean> = _isNoiseSuppressionEnabled.asStateFlow()

    private val _isAecEnabled = MutableStateFlow(true)
    val isAecEnabled: StateFlow<Boolean> = _isAecEnabled.asStateFlow()

    private val _calibratedNoiseFloorDb = MutableStateFlow(1.2f)
    val calibratedNoiseFloorDb: StateFlow<Float> = _calibratedNoiseFloorDb.asStateFlow()

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private val _calibrationProgress = MutableStateFlow(0f)
    val calibrationProgress: StateFlow<Float> = _calibrationProgress.asStateFlow()

    private val _isTriggerAboveGate = MutableStateFlow(false)
    val isTriggerAboveGate: StateFlow<Boolean> = _isTriggerAboveGate.asStateFlow()

    private val _peakHoldRms = MutableStateFlow(0f)
    val peakHoldRms: StateFlow<Float> = _peakHoldRms.asStateFlow()

    private var adaptiveNoiseFloorDb = 1.0f
    private var adaptivePeakDb = 10.0f

    /**
     * Refined WebRTC-inspired VAD sensitivity logic.
     * Computes adaptive SNR above room noise floor to robustly detect speech vs background noise
     * across diverse device microphone gain levels.
     */
    private fun calculateAdaptiveVadLevel(rmsdB: Float): Float {
        if (!_isUserSpeaking.value || rmsdB < adaptiveNoiseFloorDb + 2.5f) {
            adaptiveNoiseFloorDb = (adaptiveNoiseFloorDb * 0.93f) + (rmsdB * 0.07f)
        } else if (rmsdB > adaptivePeakDb) {
            adaptivePeakDb = (adaptivePeakDb * 0.88f) + (rmsdB * 0.12f)
        }

        val snrDb = rmsdB - adaptiveNoiseFloorDb
        val dynamicRangeDb = (adaptivePeakDb - adaptiveNoiseFloorDb).coerceAtLeast(5.0f)
        val normalizedSnr = (snrDb / dynamicRangeDb).coerceIn(0f, 1f)

        val requiredSnrThreshold = _micSensitivityThresholdDb.value.coerceIn(1.5f, 6.0f)
        val isSpeechActive = snrDb >= requiredSnrThreshold && normalizedSnr >= 0.12f
        _isUserSpeaking.value = isSpeechActive

        return normalizedSnr
    }

    companion object {
        @Volatile
        var globalIsSpeaking: Boolean = false
            private set

        @Volatile
        var lastGlobalTtsEndTime: Long = 0L
            private set

        @Volatile
        var lastTtsEchoCooldownUntil: Long = 0L
            private set

        fun isAnyTtsSpeaking(): Boolean = globalIsSpeaking

        fun isWithinTtsEchoCooldown(): Boolean {
            return globalIsSpeaking || System.currentTimeMillis() < lastTtsEchoCooldownUntil
        }
    }

    private val calibrationRmsSamples = CopyOnWriteArrayList<Float>()

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    private val _lastVoiceTriggerStatus = MutableStateFlow("Voice Listener Standby")
    val lastVoiceTriggerStatus: StateFlow<String> = _lastVoiceTriggerStatus.asStateFlow()

    var onSpeechRecognized: ((String) -> Unit)? = null
    var onSpeakingFinished: (() -> Unit)? = null
    var onBargeInDetected: (() -> Unit)? = null

    private var activeLanguageCode: String = "hi-IN"
    private var lastSpokenText: String = ""
    private var lastTtsEndTime: Long = 0L
    private var isRestartPending = false

    init {
        checkHardwareAecSupport()
        initTts()
        vadScope.launch {
            combine(_isListening, _isSpeaking, _rmsAudioLevel) { listening, speaking, rms ->
                val state = when {
                    speaking -> OrbVisualState.SPEAKING
                    listening -> OrbVisualState.LISTENING
                    else -> OrbVisualState.IDLE
                }
                state to rms
            }.collectLatest { (state, rms) ->
                InshakeSiriGlowOverlayManager.updateState(context, state, rms)
            }
        }
    }

    private fun checkHardwareAecSupport() {
        val aecAvailable = try {
            AcousticEchoCanceler.isAvailable()
        } catch (_: Throwable) {
            false
        }
        _isAecSupported.value = aecAvailable
        _isAecEnabled.value = aecAvailable
        Log.i("VoiceSpeechManager", "Hardware AEC Support: $aecAvailable")
    }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
                tts?.language = Locale.ENGLISH
                tts?.setPitch(1.05f)
                tts?.setSpeechRate(1.0f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        globalIsSpeaking = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        globalIsSpeaking = false
                        val now = System.currentTimeMillis()
                        lastTtsEndTime = now
                        lastGlobalTtsEndTime = now
                        lastTtsEchoCooldownUntil = now + 400L
                        stopBargeInVadListener()
                        onSpeakingFinished?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        globalIsSpeaking = false
                        val now = System.currentTimeMillis()
                        lastTtsEndTime = now
                        lastGlobalTtsEndTime = now
                        lastTtsEchoCooldownUntil = now + 400L
                        stopBargeInVadListener()
                        onSpeakingFinished?.invoke()
                    }
                })
            }
        }
    }

    private fun startBargeInVadListener() {
        if (!_isAecSupported.value || !_isAecEnabled.value) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        if (isVadRecording.getAndSet(true)) return

        vadJob?.cancel()
        vadJob = vadScope.launch {
            val sampleRate = 16000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            val bufferSize = maxOf(minBufferSize, 1024 * 4)

            try {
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
                val sessionId = record.audioSessionId
                try {
                    if (AcousticEchoCanceler.isAvailable()) {
                        echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                    }
                    if (NoiseSuppressor.isAvailable()) {
                        noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                    }
                    if (AutomaticGainControl.isAvailable()) {
                        gainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = true }
                    }
                } catch (_: Exception) {}

                record.startRecording()
                val buffer = ShortArray(512)
                var consecutiveSpeechFrames = 0
                var dynamicNoiseFloor = 0.04f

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
                        dynamicNoiseFloor = (dynamicNoiseFloor * 0.95f) + (rms * 0.05f)

                        val bargeInThreshold = maxOf(0.08f, dynamicNoiseFloor * 2.2f)
                        if (rms >= bargeInThreshold) {
                            consecutiveSpeechFrames++
                            if (consecutiveSpeechFrames >= 3) {
                                // Auto Voice Barge-In triggered!
                                triggerBargeIn()
                                break
                            }
                        } else {
                            consecutiveSpeechFrames = maxOf(0, consecutiveSpeechFrames - 1)
                        }
                    }
                    delay(20L)
                }
            } catch (_: Exception) {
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
        } catch (_: Exception) {}
    }

    fun triggerBargeIn() {
        stopSpeaking()
        _isBargeInActive.value = true
        vadScope.launch {
            delay(600)
            _isBargeInActive.value = false
        }
        onBargeInDetected?.invoke()
        mainHandler.post {
            startListeningInternal(activeLanguageCode)
        }
    }

    fun onMicTapped(languageCode: String = activeLanguageCode) {
        activeLanguageCode = languageCode
        if (_isSpeaking.value) {
            triggerBargeIn()
        } else if (_isListening.value) {
            stopListening()
        } else {
            startListening(languageCode)
        }
    }

    private fun pauseListeningDuringSpeech() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Throwable) {
                // ignore
            }
            _isListening.value = false
            _rmsAudioLevel.value = 0f
        }
    }

    private fun resumeListeningAfterSpeech() {
        // Do NOT loop SpeechRecognizer restarts. Clean single-session exit.
        // FloatModeManager / WakeWordService handles silent wake-word listening between commands.
    }

    private fun sanitizeTextForSpeech(text: String): String {
        return text
            .replace(Regex("[📌💡•━═─#*`_~\\[\\]()]"), " ")
            .replace(Regex("\\bhttps?://\\S+"), "")
            .replace(Regex("\\[ACTION:[^\\]]+\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isEchoOfSpokenText(recognized: String): Boolean {
        if (lastSpokenText.isBlank()) return false
        val recLower = recognized.lowercase().trim()
        val spokenLower = lastSpokenText.lowercase().trim()
        if (recLower.length < 3) return false
        if (spokenLower.contains(recLower)) return true
        if (recLower.contains(spokenLower) && spokenLower.length > 5) return true
        return false
    }

    fun speak(text: String, languageCode: String = "en") {
        if (!isTtsReady || text.isBlank()) return
        stopListening()
        
        val cleanText = sanitizeTextForSpeech(text)
        if (cleanText.isBlank()) return
        lastSpokenText = cleanText

        // Lock out microphone immediately so speech generation/buffering cannot trigger the mic
        _isSpeaking.value = true
        globalIsSpeaking = true
        VoiceLockedWakeService.instance?.pauseListening(manual = false)

        try {
            val targetLocale = when {
                languageCode.contains("-") -> {
                    val parts = languageCode.split("-")
                    Locale(parts[0], parts.getOrElse(1) { "" })
                }
                languageCode.startsWith("ja", ignoreCase = true) || languageCode.contains("japanese", ignoreCase = true) -> Locale.JAPANESE
                languageCode.startsWith("zh", ignoreCase = true) || languageCode.contains("chinese", ignoreCase = true) -> Locale.CHINESE
                languageCode.startsWith("ko", ignoreCase = true) || languageCode.contains("korean", ignoreCase = true) -> Locale.KOREAN
                languageCode.startsWith("de", ignoreCase = true) || languageCode.contains("german", ignoreCase = true) -> Locale.GERMAN
                languageCode.startsWith("fr", ignoreCase = true) || languageCode.contains("french", ignoreCase = true) -> Locale.FRENCH
                languageCode.startsWith("it", ignoreCase = true) || languageCode.contains("italian", ignoreCase = true) -> Locale.ITALIAN
                languageCode.startsWith("es", ignoreCase = true) || languageCode.contains("spanish", ignoreCase = true) -> Locale("es", "ES")
                languageCode.startsWith("pt", ignoreCase = true) || languageCode.contains("portuguese", ignoreCase = true) -> Locale("pt", "BR")
                languageCode.startsWith("ru", ignoreCase = true) || languageCode.contains("russian", ignoreCase = true) -> Locale("ru", "RU")
                languageCode.startsWith("ar", ignoreCase = true) || languageCode.contains("arabic", ignoreCase = true) -> Locale("ar", "SA")
                languageCode.startsWith("hi", ignoreCase = true) || languageCode.contains("hindi", ignoreCase = true) || languageCode.contains("haryanvi", ignoreCase = true) || languageCode.contains("bhojpuri", ignoreCase = true) || languageCode.contains("up", ignoreCase = true) || languageCode.contains("rajasthani", ignoreCase = true) -> Locale("hi", "IN")
                languageCode.startsWith("bn", ignoreCase = true) || languageCode.contains("bengali", ignoreCase = true) -> Locale("bn", "IN")
                languageCode.startsWith("ta", ignoreCase = true) || languageCode.contains("tamil", ignoreCase = true) -> Locale("ta", "IN")
                languageCode.startsWith("te", ignoreCase = true) || languageCode.contains("telugu", ignoreCase = true) -> Locale("te", "IN")
                languageCode.startsWith("mr", ignoreCase = true) || languageCode.contains("marathi", ignoreCase = true) -> Locale("mr", "IN")
                languageCode.startsWith("gu", ignoreCase = true) || languageCode.contains("gujarati", ignoreCase = true) -> Locale("gu", "IN")
                languageCode.startsWith("kn", ignoreCase = true) || languageCode.contains("kannada", ignoreCase = true) -> Locale("kn", "IN")
                languageCode.startsWith("ml", ignoreCase = true) || languageCode.contains("malayalam", ignoreCase = true) -> Locale("ml", "IN")
                languageCode.startsWith("pa", ignoreCase = true) || languageCode.contains("punjabi", ignoreCase = true) -> Locale("pa", "IN")
                languageCode.startsWith("tr", ignoreCase = true) || languageCode.contains("turkish", ignoreCase = true) -> Locale("tr", "TR")
                languageCode.startsWith("nl", ignoreCase = true) || languageCode.contains("dutch", ignoreCase = true) -> Locale("nl", "NL")
                languageCode.startsWith("sv", ignoreCase = true) || languageCode.contains("swedish", ignoreCase = true) -> Locale("sv", "SE")
                languageCode.startsWith("th", ignoreCase = true) || languageCode.contains("thai", ignoreCase = true) -> Locale("th", "TH")
                languageCode.startsWith("vi", ignoreCase = true) || languageCode.contains("vietnamese", ignoreCase = true) -> Locale("vi", "VN")
                languageCode.startsWith("id", ignoreCase = true) || languageCode.contains("indonesian", ignoreCase = true) -> Locale("id", "ID")
                languageCode.startsWith("pl", ignoreCase = true) || languageCode.contains("polish", ignoreCase = true) -> Locale("pl", "PL")
                languageCode.startsWith("el", ignoreCase = true) || languageCode.contains("greek", ignoreCase = true) -> Locale("el", "GR")
                languageCode.startsWith("he", ignoreCase = true) || languageCode.contains("hebrew", ignoreCase = true) || languageCode.startsWith("iw") -> Locale("iw", "IL")
                languageCode.startsWith("ur", ignoreCase = true) || languageCode.contains("urdu", ignoreCase = true) -> Locale("ur", "PK")
                else -> Locale.forLanguageTag(languageCode) ?: Locale.US
            }
            tts?.language = targetLocale
        } catch (e: Exception) {
            tts?.language = Locale.US
        }

        try {
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "INSHAKE_VOICE_${System.currentTimeMillis()}")
            }
            _isSpeaking.value = true
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, "INSHAKE_UTTERANCE")
        } catch (e: Throwable) {
            _isSpeaking.value = false
            globalIsSpeaking = false
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        _isSpeaking.value = false
        globalIsSpeaking = false
        val now = System.currentTimeMillis()
        lastTtsEndTime = now
        lastGlobalTtsEndTime = now
        lastTtsEchoCooldownUntil = now + 700L
    }

    fun setHandsFreeMode(enabled: Boolean, languageCode: String = "hi-IN") {
        _isHandsFreeMode.value = enabled
        activeLanguageCode = languageCode
        val biometricManager = VoiceBiometricManager.getInstance(context)
        biometricManager.setHandsFreeVoiceEnabled(enabled)

        if (enabled) {
            val customPhrase = biometricManager.customWakePhrase.value
            _lastVoiceTriggerStatus.value = "🎙️ Voice-Locked Listener Armed (\"$customPhrase\")"
            FloatModeManager.registerVoiceManager(this)
            VoiceLockedWakeService.startServiceSafely(context)
            FloatModeManager.returnToWakeWordListening(context)
        } else {
            _lastVoiceTriggerStatus.value = "Voice Listener Standby (Mic Closed)"
            FloatModeManager.unregisterVoiceManager(this)
            stopListening()
            VoiceLockedWakeService.stopServiceSafely(context)
        }
    }

    fun toggleHandsFreeMode(languageCode: String = "hi-IN") {
        setHandsFreeMode(!_isHandsFreeMode.value, languageCode)
    }

    /**
     * Continuous Conversation Turn-Taking via VAD endpointing.
     * Reopens mic automatically without repeating the wake word.
     * Ends the user's turn after ~800ms - 1.2s of trailing silence.
     */
    fun startContinuousTurnCapture(
        languageCode: String = "hi-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onPartial: ((String) -> Unit)? = null
    ) {
        activeLanguageCode = languageCode
        mainHandler.post {
            if (_isSpeaking.value) {
                stopSpeaking()
            }
            if (_isListening.value) {
                stopListening()
            }

            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                _lastVoiceTriggerStatus.value = "⚠️ Microphone permission not granted"
                onError("Microphone permission missing")
                return@post
            }

            // GATING: Check Lock Screen Voice permissions & Voice Biometric calibration
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (keyguardManager?.isKeyguardLocked == true) {
                val biometricManager = VoiceBiometricManager.getInstance(context)
                val hasEnrolledProfiles = biometricManager.enrolledProfiles.value.isNotEmpty()
                if (biometricManager.isVoiceLockEnabled.value && hasEnrolledProfiles && !biometricManager.isLockScreenVoiceEnabled.value) {
                    _lastVoiceTriggerStatus.value = "🔒 Microphone gated (Device Locked)"
                    onError("Microphone gated on lock screen")
                    return@post
                }
            }

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _lastVoiceTriggerStatus.value = "⚠️ SpeechRecognizer unavailable on device"
                onError("SpeechRecognizer unavailable")
                return@post
            }

            try {
                speechRecognizer?.destroy()
            } catch (e: Throwable) {
                e.printStackTrace()
            }

            try {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                            _isUserSpeaking.value = false
                            _lastVoiceTriggerStatus.value = "🎙️ Session Open (Speak naturally)..."
                        }

                        override fun onBeginningOfSpeech() {
                            _isListening.value = true
                            _isUserSpeaking.value = true
                            _lastVoiceTriggerStatus.value = "🗣️ Voice input received..."
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            val normLevel = calculateAdaptiveVadLevel(rmsdB)
                            _rmsAudioLevel.value = normLevel
                            if (normLevel > _peakHoldRms.value) {
                                _peakHoldRms.value = normLevel
                            } else {
                                _peakHoldRms.value = (_peakHoldRms.value * 0.92f).coerceAtLeast(normLevel)
                            }
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                            _isUserSpeaking.value = false
                            _rmsAudioLevel.value = 0f
                            _lastVoiceTriggerStatus.value = "⚡ Processing turn..."
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            _isUserSpeaking.value = false
                            _rmsAudioLevel.value = 0f
                            val errorReason = getRecognitionErrorReason(error)
                            _lastVoiceTriggerStatus.value = "Turn idle ($errorReason)"
                            onError(errorReason)
                        }

                        override fun onResults(results: Bundle?) {
                            _isListening.value = false
                            _isUserSpeaking.value = false
                            _rmsAudioLevel.value = 0f
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = matches?.firstOrNull()?.trim()

                            if (!text.isNullOrBlank()) {
                                _recognizedText.value = text
                                _lastVoiceTriggerStatus.value = "✨ Recognized: \"$text\""
                                onResult(text)
                            } else {
                                onError("Empty result")
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = matches?.firstOrNull()
                            if (!text.isNullOrBlank()) {
                                _recognizedText.value = text
                                _lastVoiceTriggerStatus.value = "🗣️ \"$text...\""
                                onPartial?.invoke(text)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    // VAD Turn-Taking endpointing (~1.0s trailing silence)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3000L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                }

                speechRecognizer?.startListening(intent)
                _isListening.value = true
            } catch (e: Throwable) {
                _isListening.value = false
                _isUserSpeaking.value = false
                _rmsAudioLevel.value = 0f
                _lastVoiceTriggerStatus.value = "⚠️ Failed to start listener: ${e.message}"
                onError(e.message ?: "Unknown error")
            }
        }
    }

    /**
     * Executes a SINGLE-SHOT SpeechRecognizer capture session upon wake-word detection or manual tap.
     * Guaranteed never to restart or loop upon error, timeout, or results — always reports back
     * to FloatModeManager and relinquishes the mic cleanly to prevent continuous beeps.
     */
    private fun getRecognitionErrorReason(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech match (silence)"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission missing"
            else -> "Code $error"
        }
    }

    /**
     * Executes a SINGLE-SHOT SpeechRecognizer capture session upon wake-word detection or manual tap.
     * Guaranteed never to restart or loop upon error, timeout, or results — always reports back
     * to FloatModeManager and relinquishes the mic cleanly to prevent continuous beeps.
     */
    fun startSingleShotCommandCapture(
        languageCode: String = "hi-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        startContinuousTurnCapture(
            languageCode = languageCode,
            onResult = onResult,
            onError = onError,
            onPartial = null
        )
    }

    fun startListening(languageCode: String = "en-US") {
        activeLanguageCode = languageCode
        mainHandler.post {
            startListeningInternal(languageCode)
        }
    }

    private fun startListeningInternal(languageCode: String) {
        if (_isSpeaking.value) {
            stopSpeaking()
            onBargeInDetected?.invoke()
        }
        if (_isListening.value) return

        // Verify RECORD_AUDIO permission
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _lastVoiceTriggerStatus.value = "⚠️ Microphone permission not granted"
            return
        }

        // GATING: Check Lock Screen Voice permissions & Voice Biometric calibration
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager?.isKeyguardLocked == true) {
            val biometricManager = VoiceBiometricManager.getInstance(context)
            val hasEnrolledProfiles = biometricManager.enrolledProfiles.value.isNotEmpty()
            if (biometricManager.isVoiceLockEnabled.value && hasEnrolledProfiles && !biometricManager.isLockScreenVoiceEnabled.value) {
                _lastVoiceTriggerStatus.value = "🔒 Microphone gated (Device Locked)"
                return
            }
        }

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _lastVoiceTriggerStatus.value = "⚠️ SpeechRecognizer unavailable on device"
            return
        }

        try {
            speechRecognizer?.destroy()
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _lastVoiceTriggerStatus.value = "🎙️ Listening for commands..."
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                        _lastVoiceTriggerStatus.value = "🗣️ Receiving voice input..."
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normLevel = (rmsdB.coerceIn(0f, 10f) / 10f)
                        _rmsAudioLevel.value = normLevel

                        // Peak Hold decay logic
                        if (normLevel > _peakHoldRms.value) {
                            _peakHoldRms.value = normLevel
                        } else {
                            _peakHoldRms.value = (_peakHoldRms.value * 0.92f).coerceAtLeast(normLevel)
                        }

                        // Sensitivity Threshold Gate Check
                        val gateNorm = (_micSensitivityThresholdDb.value / 10f)
                        val isTriggering = normLevel >= gateNorm
                        _isTriggerAboveGate.value = isTriggering

                        if (_isCalibrating.value) {
                            calibrationRmsSamples.add(rmsdB.coerceAtLeast(0.1f))
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _rmsAudioLevel.value = 0f
                        _lastVoiceTriggerStatus.value = "⚡ Processing voice stream..."
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsAudioLevel.value = 0f
                        val errorReason = getRecognitionErrorReason(error)
                        _lastVoiceTriggerStatus.value = "Idle ($errorReason)"
                        // Single-session: do NOT auto-restart SpeechRecognizer to prevent beep loops
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsAudioLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim()
                        val now = System.currentTimeMillis()

                        if (!text.isNullOrBlank()) {
                            if (_isSpeaking.value || (now - lastTtsEndTime < 1200L) || isEchoOfSpokenText(text)) {
                                return
                            }
                            _recognizedText.value = text
                            _lastVoiceTriggerStatus.value = "✨ Recognized: \"$text\""
                            onSpeechRecognized?.invoke(text)
                        }
                        // Single-session: do NOT auto-restart SpeechRecognizer to prevent beep loops
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            _recognizedText.value = text
                            _lastVoiceTriggerStatus.value = "🗣️ \"$text...\""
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
        } catch (e: Throwable) {
            _isListening.value = false
            _rmsAudioLevel.value = 0f
            _lastVoiceTriggerStatus.value = "⚠️ Failed to start listener: ${e.message}"
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (e: Throwable) {
                e.printStackTrace()
            }
            _isListening.value = false
            _isUserSpeaking.value = false
            _rmsAudioLevel.value = 0f
        }
    }

    fun setMicSensitivityThreshold(db: Float) {
        val clamped = db.coerceIn(0.5f, 9.5f)
        _micSensitivityThresholdDb.value = clamped
        _lastVoiceTriggerStatus.value = "🎚️ Trigger Gate set to ${"%.1f".format(clamped)} dB RMS"
    }

    fun setMicNoiseProfile(profile: MicNoiseProfile) {
        _selectedMicProfile.value = profile
        if (profile != MicNoiseProfile.CUSTOM_CALIBRATED) {
            _micSensitivityThresholdDb.value = profile.thresholdDb
        }
        _lastVoiceTriggerStatus.value = "Profile: ${profile.title} (Gate: ${"%.1f".format(_micSensitivityThresholdDb.value)} dB)"
    }

    fun setNoiseSuppressionEnabled(enabled: Boolean) {
        _isNoiseSuppressionEnabled.value = enabled
    }

    fun setAecEnabled(enabled: Boolean) {
        _isAecEnabled.value = enabled
    }

    fun startAmbientNoiseCalibration(scope: CoroutineScope) {
        if (_isCalibrating.value) return
        _isCalibrating.value = true
        _calibrationProgress.value = 0f
        calibrationRmsSamples.clear()
        _lastVoiceTriggerStatus.value = "🎙️ Sampling ambient room noise floor (3s)..."

        val wasListening = _isListening.value
        if (!wasListening) {
            startListening(activeLanguageCode)
        }

        scope.launch(Dispatchers.Main) {
            val totalSteps = 30
            for (step in 1..totalSteps) {
                delay(100L)
                _calibrationProgress.value = step / totalSteps.toFloat()
            }

            val avgNoiseDb = if (calibrationRmsSamples.isNotEmpty()) {
                calibrationRmsSamples.average().toFloat()
            } else {
                1.5f
            }

            _calibratedNoiseFloorDb.value = avgNoiseDb
            val recommendedGate = (avgNoiseDb + 2.0f).coerceIn(1.5f, 9.0f)
            _micSensitivityThresholdDb.value = recommendedGate
            _selectedMicProfile.value = MicNoiseProfile.CUSTOM_CALIBRATED
            _isCalibrating.value = false

            _lastVoiceTriggerStatus.value = "✅ Calibrated Floor: ${"%.1f".format(avgNoiseDb)} dB • Gate: ${"%.1f".format(recommendedGate)} dB"
        }
    }

    fun shutdown() {
        mainHandler.post {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
            try {
                speechRecognizer?.destroy()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }
}
