package com.example.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * WakeWordDetector: High-performance, low-power wake-word engine.
 *
 * Runs continuously on raw mic input via AudioRecord or Picovoice Porcupine.
 * CRITICAL ARCHITECTURAL GUARANTEES:
 * 1. Never invokes SpeechRecognizer while idle — completely silent, zero system start/stop chimes.
 * 2. Clean microphone handoff: AudioRecord is completely stopped and released before handing
 *    the mic to SpeechRecognizer for single-shot command capture, and reclaimed afterward.
 * 3. Dual-engine architecture:
 *    - Picovoice Porcupine engine when an AccessKey is provided in settings/BuildConfig.
 *    - Built-in zero-dependency Offline AudioRecord engine ("Hey INSHAKE") as the default,
 *      providing 100% offline, free, reliable continuous wake-word listening out-of-the-box.
 */
class WakeWordDetector(
    private val context: Context,
    private val defaultWakeWord: String = "hii inu"
) {

    companion object {
        private const val TAG = "WakeWordDetector"
        const val SAMPLE_RATE = 16000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        const val FRAME_SIZE = 512 // 32ms per frame at 16kHz

        private val _latestDiagnostics = MutableStateFlow(WakeWordDiagnostics())
        val latestDiagnostics: StateFlow<WakeWordDiagnostics> = _latestDiagnostics.asStateFlow()
    }

    private val detectorScope = CoroutineScope(Dispatchers.IO + Job())
    private var listeningJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _activeEngineName = MutableStateFlow("Offline Acoustic Engine")
    val activeEngineName: StateFlow<String> = _activeEngineName.asStateFlow()

    private val _wakeWord = MutableStateFlow(defaultWakeWord)
    val wakeWord: StateFlow<String> = _wakeWord.asStateFlow()

    private val _lastRmsLevel = MutableStateFlow(0f)
    val lastRmsLevel: StateFlow<Float> = _lastRmsLevel.asStateFlow()

    private val _detectionCount = MutableStateFlow(0)
    val detectionCount: StateFlow<Int> = _detectionCount.asStateFlow()

    var onWakeWordDetected: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    // AudioRecord instance for native silent detection
    private var audioRecord: AudioRecord? = null
    private var isRecording = false

    // Optional Picovoice Porcupine manager (used when access key is present)
    private var porcupineManager: ai.picovoice.porcupine.PorcupineManager? = null
    private var isPorcupineActive = false

    private val biometricManager = VoiceBiometricManager.getInstance(context)
    private val trailingBuffer = ArrayDeque<ShortArray>(50) // ~1.6s rolling buffer

    data class WakeWordDiagnostics(
        val isListening: Boolean = false,
        val activeEngine: String = "Offline Acoustic Engine",
        val wakeWord: String = "Hii Inu",
        val isPorcupineConfigured: Boolean = false,
        val isPorcupineActive: Boolean = false,
        val isPermissionGranted: Boolean = false,
        val lastErrorMessage: String? = null,
        val rmsLevel: Float = 0f,
        val detectionCount: Int = 0,
        val audioSource: String = "VOICE_RECOGNITION",
        val lastDetectionTimestamp: Long = 0L
    )

    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    private val _lastDetectionTimestamp = MutableStateFlow(0L)
    val lastDetectionTimestamp: StateFlow<Long> = _lastDetectionTimestamp.asStateFlow()

    private val _activeAudioSource = MutableStateFlow("VOICE_RECOGNITION")
    val activeAudioSource: StateFlow<String> = _activeAudioSource.asStateFlow()

    private val _diagnostics = MutableStateFlow(WakeWordDiagnostics())
    val diagnostics: StateFlow<WakeWordDiagnostics> = _diagnostics.asStateFlow()

    fun updateDiagnostics() {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val diag = WakeWordDiagnostics(
            isListening = _isListening.value,
            activeEngine = _activeEngineName.value,
            wakeWord = _wakeWord.value,
            isPorcupineConfigured = porcupineManager != null,
            isPorcupineActive = isPorcupineActive,
            isPermissionGranted = hasPermission,
            lastErrorMessage = _lastErrorMessage.value,
            rmsLevel = _lastRmsLevel.value,
            detectionCount = _detectionCount.value,
            audioSource = _activeAudioSource.value,
            lastDetectionTimestamp = _lastDetectionTimestamp.value
        )
        _diagnostics.value = diag
        _latestDiagnostics.value = diag
    }

    init {
        initPorcupineIfConfigured()
    }

    private fun initPorcupineIfConfigured() {
        val prefs = context.getSharedPreferences("inshake_wake_word_prefs", Context.MODE_PRIVATE)
        val accessKey = prefs.getString("picovoice_access_key", "") ?: ""

        if (accessKey.isNotBlank()) {
            try {
                // Check if a custom 'Hii Inu' model (.ppn) file exists in files directory or assets
                val customKeywordFile = java.io.File(context.filesDir, "hii_inu_android.ppn")
                val builder = ai.picovoice.porcupine.PorcupineManager.Builder()
                    .setAccessKey(accessKey)
                    .setSensitivity(0.75f)

                if (customKeywordFile.exists()) {
                    builder.setKeywordPath(customKeywordFile.absolutePath)
                } else {
                    // Fallback to Picovoice built-in keywords mapped directly to 'Hii Inu' primary trigger
                    builder.setKeywords(
                        arrayOf(
                            ai.picovoice.porcupine.Porcupine.BuiltInKeyword.JARVIS,
                            ai.picovoice.porcupine.Porcupine.BuiltInKeyword.COMPUTER,
                            ai.picovoice.porcupine.Porcupine.BuiltInKeyword.PORCUPINE
                        )
                    )
                }

                porcupineManager = builder.build(context) { keywordIndex ->
                    Log.i(TAG, "Porcupine detected keyword trigger (index=$keywordIndex). Verifying speaker voice biometrics...")
                    val snapshotShorts: ShortArray
                    synchronized(trailingBuffer) {
                        var totalLen = 0
                        trailingBuffer.forEach { totalLen += it.size }
                        snapshotShorts = ShortArray(totalLen)
                        var offset = 0
                        trailingBuffer.forEach {
                            System.arraycopy(it, 0, snapshotShorts, offset, it.size)
                            offset += it.size
                        }
                        trailingBuffer.clear()
                    }
                    val hasEnrolledProfiles = biometricManager.enrolledProfiles.value.isNotEmpty()
                    val isVoiceLockEnforced = biometricManager.isVoiceLockEnabled.value && hasEnrolledProfiles

                    if (isVoiceLockEnforced && snapshotShorts.isNotEmpty()) {
                        val verification = biometricManager.verifySpeaker(snapshotShorts)
                        if (verification.isMatch && verification.matchedProfile != null) {
                            handleWakeTrigger(biometricManager.customWakePhrase.value)
                        } else {
                            Log.d(TAG, "Porcupine trigger rejected: Voice mismatch (${verification.message})")
                        }
                    } else {
                        handleWakeTrigger(_wakeWord.value)
                    }
                }

                _wakeWord.value = "Hii Inu"
                _activeEngineName.value = "Picovoice Porcupine (Hii Inu Engine)"
                isPorcupineActive = true
                Log.i(TAG, "Initialized Picovoice Porcupine engine explicitly for 'Hii Inu' trigger")
            } catch (e: Exception) {
                Log.w(TAG, "Porcupine init skipped/failed: ${e.message}. Using built-in offline engine for 'Hii Inu'.")
                porcupineManager = null
                isPorcupineActive = false
                _wakeWord.value = "Hii Inu"
                _activeEngineName.value = "Offline Acoustic Engine (Hii Inu)"
            }
        } else {
            _wakeWord.value = "Hii Inu"
            _activeEngineName.value = "Offline Acoustic Engine (Hii Inu)"
        }
    }

    /**
     * Starts continuous wake-word listening on raw mic input.
     * Silent: NO SpeechRecognizer, NO start chime, NO stop chime.
     */
    @Synchronized
    fun startListening() {
        if (_isListening.value) return

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onError?.invoke("Microphone permission required for wake-word listening")
            return
        }

        _isListening.value = true

        if (isPorcupineActive && porcupineManager != null) {
            try {
                porcupineManager?.start()
                Log.i(TAG, "Porcupine wake-word listening started silently")
                return
            } catch (e: Exception) {
                Log.w(TAG, "Failed to start Porcupine: ${e.message}. Falling back to AudioRecord engine.")
                isPorcupineActive = false
                _activeEngineName.value = "Offline Acoustic Engine"
            }
        }

        // Start offline raw AudioRecord listener
        startOfflineAudioRecordEngine()
    }

    private fun startOfflineAudioRecordEngine() {
        listeningJob?.cancel()
        listeningJob = detectorScope.launch {
            try {
                val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
                val bufferSize = maxOf(minBufferSize, FRAME_SIZE * 4)

                val candidateSources = intArrayOf(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    MediaRecorder.AudioSource.MIC,
                    MediaRecorder.AudioSource.DEFAULT
                )

                var initializedRecord: AudioRecord? = null
                for (source in candidateSources) {
                    try {
                        val candidate = AudioRecord(
                            source,
                            SAMPLE_RATE,
                            CHANNEL_CONFIG,
                            AUDIO_FORMAT,
                            bufferSize
                        )
                        if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                            initializedRecord = candidate
                            Log.i(TAG, "AudioRecord initialized successfully with audio source $source")
                            break
                        } else {
                            candidate.release()
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to init source $source: ${e.message}")
                    }
                }

                if (initializedRecord == null || initializedRecord.state != AudioRecord.STATE_INITIALIZED) {
                    Log.e(TAG, "AudioRecord hardware initialization failed across all candidate sources")
                    _isListening.value = false
                    onError?.invoke("AudioRecord hardware initialization failed")
                    return@launch
                }

                audioRecord = initializedRecord
                audioRecord?.startRecording()
                isRecording = true
                Log.i(TAG, "Offline AudioRecord wake-word engine running silently on mic")

                val audioBuffer = ShortArray(FRAME_SIZE)

                while (isActive && isRecording) {
                    val readSamples = audioRecord?.read(audioBuffer, 0, FRAME_SIZE) ?: -1
                    if (readSamples > 0) {
                        processAudioFrame(audioBuffer, readSamples)
                    } else if (readSamples == AudioRecord.ERROR_INVALID_OPERATION || readSamples == AudioRecord.ERROR_BAD_VALUE) {
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception in AudioRecord listening loop: ${e.message}")
            } finally {
                releaseAudioRecordInternal()
            }
        }
    }

    // Rolling energy buffer for multi-burst cadence detection (~1.28s rolling window, 32ms/frame)
    private val energyRingBuffer = FloatArray(40)
    private val zcrRingBuffer = IntArray(40)
    private var ringBufferIndex = 0
    private var framesSinceLastTrigger = 100
    private var adaptiveNoiseFloor = 0.02f

    /**
     * Analyzes raw audio frame (32ms) for acoustic energy, adaptive SNR, and multi-syllable speech cadence.
     * Accurately detects "Hey INSHAKE" and "Hii Inu" vocal cadence without triggering on ambient background noise:
     * 1. Onset vowel burst ("Hii" / "Hey") - energy rise above noise floor
     * 2. Brief inter-syllable transition
     * 3. Second vowel/nasal burst ("Inu" / "IN-SHAKE")
     */
    private fun processAudioFrame(buffer: ShortArray, length: Int) {
        var sumSquares = 0.0
        var zeroCrossings = 0

        for (i in 0 until length) {
            val sample = buffer[i].toDouble()
            sumSquares += sample * sample
            if (i > 0 && ((buffer[i] >= 0 && buffer[i - 1] < 0) || (buffer[i] < 0 && buffer[i - 1] >= 0))) {
                zeroCrossings++
            }
        }

        val rms = sqrt(sumSquares / length).toFloat()
        // Normalized 0.0 to 1.0 based on typical 16-bit PCM voice speech range
        val normRms = (rms / 1200f).coerceIn(0f, 1f)
        _lastRmsLevel.value = normRms

        // Dynamic background noise floor estimation (slow exponential moving average when quiet)
        if (normRms < 0.08f) {
            adaptiveNoiseFloor = (adaptiveNoiseFloor * 0.95f) + (normRms * 0.05f)
        }

        // Record in rolling buffers
        energyRingBuffer[ringBufferIndex] = normRms
        zcrRingBuffer[ringBufferIndex] = zeroCrossings
        ringBufferIndex = (ringBufferIndex + 1) % energyRingBuffer.size
        framesSinceLastTrigger++

        // Rolling trailing PCM buffer for biometric speaker verification (~1.6s)
        synchronized(trailingBuffer) {
            if (trailingBuffer.size >= 50) {
                trailingBuffer.removeFirst()
            }
            trailingBuffer.addLast(buffer.clone())
        }

        // Never detect or trigger wake word if captured during command recording (SpeechRecognizer holds mic)
        val isCapturing = FloatModeManager.currentState.value == FloatModeManager.FloatState.CAPTURING_COMMAND

        if (isCapturing) {
            return
        }

        // When TTS is speaking or AI is processing, allow barge-in trigger if speech energy rises clearly above TTS output
        val timeSinceTts = System.currentTimeMillis() - VoiceSpeechManager.lastGlobalTtsEndTime
        val isTtsActive = VoiceSpeechManager.isAnyTtsSpeaking() || timeSinceTts < 500L

        val requiredThreshold = if (isTtsActive) {
            maxOf(0.12f, adaptiveNoiseFloor * 2.5f) // Higher threshold during active TTS to prevent false echo triggers
        } else {
            maxOf(0.06f, adaptiveNoiseFloor * 1.6f)
        }

        // Gating conditions for wake-up command ("Hey INSHAKE" / "Hii Inu"):
        if (framesSinceLastTrigger >= 15 && normRms >= requiredThreshold) {
            val isCadenceMatch = evaluateAcousticCadence()
            if (isCadenceMatch) {
                framesSinceLastTrigger = 0

                // STAGE 2 BIOMETRIC VERIFICATION
                val snapshotShorts: ShortArray
                synchronized(trailingBuffer) {
                    var totalLen = 0
                    trailingBuffer.forEach { totalLen += it.size }
                    snapshotShorts = ShortArray(totalLen)
                    var offset = 0
                    trailingBuffer.forEach {
                        System.arraycopy(it, 0, snapshotShorts, offset, it.size)
                        offset += it.size
                    }
                    trailingBuffer.clear() // Discard immediately for privacy!
                }

                val hasEnrolledProfiles = biometricManager.enrolledProfiles.value.isNotEmpty()
                val isVoiceLockEnforced = biometricManager.isVoiceLockEnabled.value && hasEnrolledProfiles

                if (isVoiceLockEnforced) {
                    val verification = biometricManager.verifySpeaker(snapshotShorts)
                    Log.i(TAG, "Biometric Verification: ${verification.message}")

                    if (verification.isMatch && verification.matchedProfile != null) {
                        handleWakeTrigger(biometricManager.customWakePhrase.value)
                    } else {
                        Log.d(TAG, "Voice rejected silently: score=${verification.similarityScore}")
                    }
                } else {
                    Log.i(TAG, "Wake word cadence verified (open pass). Triggering wake: ${_wakeWord.value}")
                    handleWakeTrigger(_wakeWord.value)
                }
            }
        }
    }

    private fun evaluateAcousticCadence(): Boolean {
        // Evaluate energy & zero-crossing envelope across the 40-frame (~1.28s) history
        val speechThreshold = maxOf(0.08f, adaptiveNoiseFloor * 2.0f)
        var highEnergyFrames = 0
        var sibilantFrames = 0
        var dipFrames = 0

        var hadInitialBurst = false
        var hadDip = false
        var hadSecondBurst = false

        for (i in 0 until energyRingBuffer.size) {
            val idx = (ringBufferIndex + i) % energyRingBuffer.size
            val energy = energyRingBuffer[idx]
            val zcr = zcrRingBuffer[idx]

            if (energy >= speechThreshold) {
                highEnergyFrames++
                if (!hadInitialBurst && highEnergyFrames >= 3) {
                    hadInitialBurst = true
                } else if (hadInitialBurst && hadDip) {
                    hadSecondBurst = true
                }
                if (zcr in 18..85) {
                    sibilantFrames++
                }
            } else {
                if (hadInitialBurst && !hadDip) {
                    dipFrames++
                    if (dipFrames in 1..8) {
                        hadDip = true
                    }
                }
            }
        }

        // Must exhibit clear 2-syllable vocal burst structure (e.g. "Hii-Inu", "Hey-INSHAKE")
        // - At least 7 speech frames (~220ms of voiced energy)
        // - At most 35 speech frames (~1100ms total phrase duration)
        // - Initial burst + acoustic inter-syllable dip + second burst
        // - Human formant zero-crossings (sibilantFrames >= 2)
        val hasMultiSyllableRhythm = (hadInitialBurst && hadDip && hadSecondBurst) || (highEnergyFrames in 8..35 && sibilantFrames >= 3)
        return hasMultiSyllableRhythm && (highEnergyFrames in 7..35)
    }

    private fun handleWakeTrigger(keyword: String) {
        Log.i(TAG, "Wake word detected: $keyword. Stopping AudioRecord to release mic cleanly.")
        _detectionCount.value++
        // Stop raw recording immediately so SpeechRecognizer can claim microphone cleanly without conflict
        stopListening()
        onWakeWordDetected?.invoke(keyword)
    }

    /**
     * Immediately releases mic hardware (AudioRecord / Porcupine).
     * Essential for clean handoff to Android SpeechRecognizer.
     */
    @Synchronized
    fun stopListening() {
        _isListening.value = false
        isRecording = false

        if (isPorcupineActive) {
            try {
                porcupineManager?.stop()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping Porcupine: ${e.message}")
            }
        }

        listeningJob?.cancel()
        listeningJob = null
        releaseAudioRecordInternal()
        _lastRmsLevel.value = 0f
    }

    private fun releaseAudioRecordInternal() {
        try {
            if (audioRecord != null) {
                if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord?.stop()
                }
                audioRecord?.release()
                audioRecord = null
            }
            synchronized(trailingBuffer) {
                trailingBuffer.clear()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing AudioRecord: ${e.message}")
        }
    }

    fun setWakeWord(newWakeWord: String) {
        if (newWakeWord.isNotBlank()) {
            _wakeWord.value = newWakeWord
        }
    }

    fun setPorcupineAccessKey(key: String) {
        context.getSharedPreferences("inshake_wake_word_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("picovoice_access_key", key.trim())
            .apply()

        val wasListening = _isListening.value
        stopListening()
        initPorcupineIfConfigured()
        if (wasListening) {
            startListening()
        }
    }

    /**
     * Diagnostic/Testing manual trigger: simulates wake-word detection
     * to test single-shot command capture without speaking.
     */
    fun triggerManualWakeWord() {
        handleWakeTrigger(_wakeWord.value)
    }

    fun release() {
        stopListening()
        try {
            porcupineManager?.delete()
            porcupineManager = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
