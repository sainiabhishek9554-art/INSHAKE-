package com.example.system.max.sensory

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Phase 1: High-Definition Haptic Synthesis Engine
 * Synthesizes specialized tactile waveforms (e.g. Neural Resonance, Cyber Tick, Quantum Lock Snap).
 */
class MaxHapticSynthesisEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxHapticEngine"

        @Volatile
        private var INSTANCE: MaxHapticSynthesisEngine? = null

        fun getInstance(context: Context): MaxHapticSynthesisEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MaxHapticSynthesisEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    enum class HapticPattern(val description: String) {
        NEURAL_RESONANCE("Low-frequency harmonic pulse during deep AI thinking"),
        CYBER_TICK("Crisp 8ms feedback on tool click"),
        QUANTUM_CIPHER_SNAP("Dual-click tactile latch on biometric unlock"),
        CRITICAL_TELEMETRY_ALERT("Tri-pulse high-amplitude haptic warning"),
        SATELLITE_ACQUIRED("Progressive ascending frequency pulse")
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val _lastTriggeredPattern = MutableStateFlow<HapticPattern?>(null)
    val lastTriggeredPattern: StateFlow<HapticPattern?> = _lastTriggeredPattern.asStateFlow()

    private val _isHapticsEnabled = MutableStateFlow(true)
    val isHapticsEnabled: StateFlow<Boolean> = _isHapticsEnabled.asStateFlow()

    fun triggerPattern(pattern: HapticPattern) {
        if (!_isHapticsEnabled.value) return
        _lastTriggeredPattern.value = pattern

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null && vibrator?.hasVibrator() == true) {
                val effect = when (pattern) {
                    HapticPattern.CYBER_TICK -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                        } else {
                            VibrationEffect.createOneShot(10, 180)
                        }
                    }
                    HapticPattern.QUANTUM_CIPHER_SNAP -> {
                        val timings = longArrayOf(0, 15, 40, 25)
                        val amplitudes = intArrayOf(0, 200, 0, 255)
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    }
                    HapticPattern.NEURAL_RESONANCE -> {
                        val timings = longArrayOf(0, 30, 30, 45, 30, 60)
                        val amplitudes = intArrayOf(0, 80, 0, 140, 0, 220)
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    }
                    HapticPattern.CRITICAL_TELEMETRY_ALERT -> {
                        val timings = longArrayOf(0, 50, 40, 50, 40, 100)
                        val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    }
                    HapticPattern.SATELLITE_ACQUIRED -> {
                        val timings = longArrayOf(0, 20, 25, 35, 25, 50)
                        val amplitudes = intArrayOf(0, 100, 0, 175, 0, 255)
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    }
                }
                vibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(25)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to vibrate pattern: $pattern", e)
        }
    }

    fun toggleHaptics(enabled: Boolean? = null) {
        _isHapticsEnabled.value = enabled ?: !_isHapticsEnabled.value
    }
}
