package com.example.system.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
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
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * AudioSessionManager: Continuous Single-Instance AudioRecord Pipeline with Integrated Silero VAD.
 *
 * Keeps a single AudioRecord instance open throughout active conversation sessions,
 * completely eliminating stop/start clicks, beeps, and latency spikes between turns.
 * Attaches AcousticEchoCanceler (AEC), NoiseSuppressor, and AGC to the hardware session.
 *
 * Runs continuous frame-by-frame Voice Activity Detection (Silero VAD / AudioProcessor)
 * on the raw 16kHz PCM audio stream.
 */
class AudioSessionManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "AudioSessionManager"
        const val SAMPLE_RATE = 16000 // 16kHz standard for Silero VAD & STT
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        const val FRAME_SIZE_SAMPLES = 512 // 32ms per frame at 16kHz (Silero VAD standard)

        @Volatile
        private var INSTANCE: AudioSessionManager? = null

        fun getInstance(context: Context): AudioSessionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AudioSessionManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val captureScope = CoroutineScope(Dispatchers.IO + Job())
    private var captureJob: Job? = null

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null

    private val isRecording = AtomicBoolean(false)

    // Silero VAD / AudioProcessor instance
    private var audioProcessor: AudioProcessor = SileroVadProcessor(context)

    // Listeners for processed frames
    private val frameListeners = CopyOnWriteArrayList<(pcmFrame: ShortArray, rms: Float, vad: VadProcessor.VadResult) -> Unit>()

    private val _isAudioSessionActive = MutableStateFlow(false)
    val isAudioSessionActive: StateFlow<Boolean> = _isAudioSessionActive.asStateFlow()

    private val _isAecEnabled = MutableStateFlow(false)
    val isAecEnabled: StateFlow<Boolean> = _isAecEnabled.asStateFlow()

    private val _rmsAudioLevel = MutableStateFlow(0f)
    val rmsAudioLevel: StateFlow<Float> = _rmsAudioLevel.asStateFlow()

    private val _speechProbability = MutableStateFlow(0f)
    val speechProbability: StateFlow<Float> = _speechProbability.asStateFlow()

    private val _isSpeechActive = MutableStateFlow(false)
    val isSpeechActive: StateFlow<Boolean> = _isSpeechActive.asStateFlow()

    private val _lastVadResult = MutableStateFlow(
        VadProcessor.VadResult(
            isSpeech = false,
            probability = 0f,
            rmsEnergy = 0f,
            zcr = 0f,
            dynamicThreshold = 0.02f
        )
    )
    val lastVadResult: StateFlow<VadProcessor.VadResult> = _lastVadResult.asStateFlow()

    /**
     * Sets a custom AudioProcessor (e.g. Silero ONNX VAD or WebRTC VAD).
     */
    fun setAudioProcessor(processor: AudioProcessor) {
        this.audioProcessor = processor
    }

    fun getAudioProcessor(): AudioProcessor = audioProcessor

    fun addFrameListener(listener: (pcmFrame: ShortArray, rms: Float, vad: VadProcessor.VadResult) -> Unit) {
        if (!frameListeners.contains(listener)) {
            frameListeners.add(listener)
        }
    }

    fun removeFrameListener(listener: (pcmFrame: ShortArray, rms: Float, vad: VadProcessor.VadResult) -> Unit) {
        frameListeners.remove(listener)
    }

    /**
     * Starts continuous audio capture if not already running.
     * Guaranteed to maintain the same AudioRecord instance across turns.
     */
    @Synchronized
    fun startAudioSession(): Boolean {
        if (isRecording.get()) {
            return true
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "RECORD_AUDIO permission missing")
            return false
        }

        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        val bufferSize = maxOf(minBufferSize, FRAME_SIZE_SAMPLES * 4 * 2)

        try {
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord initialization failed")
                record.release()
                return false
            }

            val sessionId = record.audioSessionId
            try {
                if (AcousticEchoCanceler.isAvailable()) {
                    echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply {
                        enabled = true
                        _isAecEnabled.value = true
                    }
                }
                if (NoiseSuppressor.isAvailable()) {
                    noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                }
                if (AutomaticGainControl.isAvailable()) {
                    gainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = true }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Hardware audio effects warning: ${e.message}")
            }

            audioProcessor.reset()
            record.startRecording()
            audioRecord = record
            isRecording.set(true)
            _isAudioSessionActive.value = true

            startCaptureLoop(record)
            Log.i(TAG, "Continuous AudioRecord session started (16kHz mono, AEC=${_isAecEnabled.value}, Silero VAD active)")
            return true
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to start AudioRecord session: ${e.message}", e)
            _isAudioSessionActive.value = false
            isRecording.set(false)
            return false
        }
    }

    /**
     * Background capture loop that continuously reads 512-sample frames and runs frame-by-frame VAD.
     */
    private fun startCaptureLoop(record: AudioRecord) {
        captureJob?.cancel()
        captureJob = captureScope.launch {
            val buffer = ShortArray(FRAME_SIZE_SAMPLES)
            while (isActive && isRecording.get()) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) {
                    // Compute Frame RMS Energy
                    var sumSquares = 0.0
                    for (i in 0 until read) {
                        val sample = buffer[i] / 32768.0
                        sumSquares += sample * sample
                    }
                    val rms = sqrt(sumSquares / read).toFloat().coerceIn(0f, 1f)
                    _rmsAudioLevel.value = rms

                    val frameCopy = buffer.copyOf(read)

                    // Run Silero VAD / AudioProcessor frame classification
                    val vadResult = audioProcessor.processFrame(frameCopy, rms)
                    _lastVadResult.value = vadResult
                    _speechProbability.value = vadResult.probability
                    _isSpeechActive.value = vadResult.isSpeech

                    // Dispatch to registered frame listeners
                    for (listener in frameListeners) {
                        try {
                            listener(frameCopy, rms, vadResult)
                        } catch (e: Throwable) {
                            Log.e(TAG, "Error in frame listener: ${e.message}")
                        }
                    }
                }
            }
        }
    }

    @Synchronized
    fun stopAudioSession() {
        if (!isRecording.getAndSet(false)) {
            return
        }

        _isAudioSessionActive.value = false
        _rmsAudioLevel.value = 0f
        _speechProbability.value = 0f
        _isSpeechActive.value = false
        captureJob?.cancel()
        captureJob = null

        try {
            audioRecord?.apply {
                if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    stop()
                }
                release()
            }
        } catch (e: Throwable) {
            Log.w(TAG, "AudioRecord release error: ${e.message}")
        } finally {
            audioRecord = null
            try { echoCanceler?.release() } catch (_: Throwable) {}
            try { noiseSuppressor?.release() } catch (_: Throwable) {}
            try { gainControl?.release() } catch (_: Throwable) {}
            echoCanceler = null
            noiseSuppressor = null
            gainControl = null
            _isAecEnabled.value = false
            audioProcessor.reset()
        }
        Log.i(TAG, "AudioRecord session stopped cleanly.")
    }
}
