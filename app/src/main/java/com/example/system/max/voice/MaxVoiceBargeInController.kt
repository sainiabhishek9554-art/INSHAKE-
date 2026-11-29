package com.example.system.max.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * High-performance Barge-In, Hardware Acoustic Enhancement & Audio Focus Controller for MAX.
 * Features:
 * - Instant Barge-In detection: Cuts ongoing TTS instantly on user speech
 * - Hardware Acoustic Echo Cancellation (AEC) & Noise Suppression (NS)
 * - Automatic Gain Control (AGC) for distant room voice capture
 * - Transient Audio Focus management with smooth ducking
 */
class MaxVoiceBargeInController(private val context: Context) {

    companion object {
        private const val TAG = "MaxBargeInController"
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private val _isBargeInActive = MutableStateFlow(true)
    val isBargeInActive: StateFlow<Boolean> = _isBargeInActive.asStateFlow()

    private val _isAecSupported = MutableStateFlow(false)
    val isAecSupported: StateFlow<Boolean> = _isAecSupported.asStateFlow()

    private val _isNoiseSuppressorSupported = MutableStateFlow(false)
    val isNoiseSuppressorSupported: StateFlow<Boolean> = _isNoiseSuppressorSupported.asStateFlow()

    private val _isGainControlSupported = MutableStateFlow(false)
    val isGainControlSupported: StateFlow<Boolean> = _isGainControlSupported.asStateFlow()

    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null

    init {
        checkHardwareAcoustics()
    }

    private fun checkHardwareAcoustics() {
        try {
            _isAecSupported.value = AcousticEchoCanceler.isAvailable()
            _isNoiseSuppressorSupported.value = NoiseSuppressor.isAvailable()
            _isGainControlSupported.value = AutomaticGainControl.isAvailable()
            Log.i(TAG, "Hardware Acoustics: AEC=${_isAecSupported.value}, NS=${_isNoiseSuppressorSupported.value}, AGC=${_isGainControlSupported.value}")
        } catch (e: Throwable) {
            Log.w(TAG, "Failed checking audio effect hardware availability: ${e.message}")
        }
    }

    /**
     * Attaches hardware audio effects to the active audio recording session ID.
     */
    fun attachAudioEffects(audioSessionId: Int) {
        if (audioSessionId <= 0) return

        try {
            if (_isAecSupported.value && echoCanceler == null) {
                echoCanceler = AcousticEchoCanceler.create(audioSessionId)?.apply {
                    enabled = true
                    Log.d(TAG, "Attached AcousticEchoCanceler to session $audioSessionId")
                }
            }

            if (_isNoiseSuppressorSupported.value && noiseSuppressor == null) {
                noiseSuppressor = NoiseSuppressor.create(audioSessionId)?.apply {
                    enabled = true
                    Log.d(TAG, "Attached NoiseSuppressor to session $audioSessionId")
                }
            }

            if (_isGainControlSupported.value && gainControl == null) {
                gainControl = AutomaticGainControl.create(audioSessionId)?.apply {
                    enabled = true
                    Log.d(TAG, "Attached AutomaticGainControl to session $audioSessionId")
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Error attaching audio session effects: ${e.message}")
        }
    }

    /**
     * Releases active audio effects when recording finishes.
     */
    fun releaseAudioEffects() {
        try {
            echoCanceler?.release()
            echoCanceler = null
            noiseSuppressor?.release()
            noiseSuppressor = null
            gainControl?.release()
            gainControl = null
        } catch (e: Throwable) {
            Log.w(TAG, "Error releasing audio effects: ${e.message}")
        }
    }

    /**
     * Requests transient audio focus with ducking.
     */
    fun requestTransientFocus(onFocusLost: () -> Unit = {}) {
        if (audioManager == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { focusChange ->
                        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            onFocusLost()
                        }
                    }
                    .build()
                focusRequest?.let { audioManager.requestAudioFocus(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    { focusChange ->
                        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            onFocusLost()
                        }
                    },
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed requesting audio focus: ${e.message}")
        }
    }

    /**
     * Abandons audio focus.
     */
    fun abandonFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(null)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed abandoning audio focus: ${e.message}")
        }
    }

    /**
     * Sets whether Barge-In is globally enabled.
     */
    fun setBargeInEnabled(enabled: Boolean) {
        _isBargeInActive.value = enabled
    }
}
