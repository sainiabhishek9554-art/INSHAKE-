package com.example.system.max.sensory

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Phase 1: Spatialized Audio HRTF Engine
 * Provides binaural 3D audio panning, head-related transfer function simulation,
 * and spatial localization for AI Council debates and INSHAKE system telemetry.
 */
class MaxSpatializedHrtfAudioEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxHrtfAudioEngine"

        @Volatile
        private var INSTANCE: MaxSpatializedHrtfAudioEngine? = null

        fun getInstance(context: Context): MaxSpatializedHrtfAudioEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MaxSpatializedHrtfAudioEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    data class SpatialAudioProfile(
        val personaId: String,
        val azimuthDegrees: Float, // -90 (Full Left) to +90 (Full Right)
        val distanceMeters: Float, // 0.5m to 5.0m
        val elevationDegrees: Float = 0f,
        val leftGain: Float,
        val rightGain: Float,
        val delaySamples: Int
    )

    private val _currentProfile = MutableStateFlow(
        SpatialAudioProfile("INSHAKE_CORE", 0f, 1.0f, 0f, 1.0f, 1.0f, 0)
    )
    val currentProfile: StateFlow<SpatialAudioProfile> = _currentProfile.asStateFlow()

    private val _isSpatialAudioActive = MutableStateFlow(true)
    val isSpatialAudioActive: StateFlow<Boolean> = _isSpatialAudioActive.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    isTtsReady = true
                    Log.d(TAG, "Spatialized TTS engine initialized successfully.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
        }
    }

    /**
     * Computes binaural gain and ITD (Interaural Time Difference) for spatial audio.
     */
    fun computeHrtf(personaId: String, azimuthDeg: Float, distanceM: Float): SpatialAudioProfile {
        val clampedAzimuth = azimuthDeg.coerceIn(-90f, 90f)
        val clampedDistance = distanceM.coerceIn(0.5f, 5.0f)

        // ITD Calculation (Woodworth model approximation, head radius ~8.75 cm)
        val rad = Math.toRadians(clampedAzimuth.toDouble()).toFloat()
        val itdSeconds = (0.0875f / 343.0f) * (sin(rad) + rad)
        val sampleRate = 44100
        val delaySamples = (itdSeconds * sampleRate).toInt().coerceIn(-30, 30)

        // Distance attenuation (inverse distance law)
        val distanceGain = (1.0f / clampedDistance).coerceIn(0.2f, 1.0f)

        // ILD Calculation (Interaural Level Difference)
        val panner = (clampedAzimuth + 90f) / 180f // 0.0 (Left) to 1.0 (Right)
        val leftGain = (cos(panner * (Math.PI / 2)).toFloat() * distanceGain).coerceIn(0.05f, 1.0f)
        val rightGain = (sin(panner * (Math.PI / 2)).toFloat() * distanceGain).coerceIn(0.05f, 1.0f)

        val profile = SpatialAudioProfile(
            personaId = personaId,
            azimuthDegrees = clampedAzimuth,
            distanceMeters = clampedDistance,
            elevationDegrees = 0f,
            leftGain = leftGain,
            rightGain = rightGain,
            delaySamples = delaySamples
        )

        _currentProfile.value = profile
        return profile
    }

    /**
     * Synthesizes 3D spatialized voice line with calculated stereo pan.
     */
    fun speakSpatialized(text: String, personaId: String, azimuthDeg: Float = 0f, distanceM: Float = 1.0f) {
        val profile = computeHrtf(personaId, azimuthDeg, distanceM)
        if (!isTtsReady || tts == null) {
            Log.w(TAG, "TTS not ready. Fallback.")
            return
        }

        try {
            val params = android.os.Bundle()
            if (_isSpatialAudioActive.value) {
                params.putFloat(TextToSpeech.Engine.KEY_PARAM_PAN, (profile.azimuthDegrees / 90f).coerceIn(-1f, 1f))
                params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, (profile.leftGain + profile.rightGain) / 2f)
            }
            tts?.speak(text, TextToSpeech.QUEUE_ADD, params, "spatial_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.e(TAG, "Error in speakSpatialized", e)
        }
    }

    fun toggleSpatialAudio(enabled: Boolean? = null) {
        _isSpatialAudioActive.value = enabled ?: !_isSpatialAudioActive.value
    }
}
