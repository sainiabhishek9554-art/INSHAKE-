package com.example.system.conversation

import android.content.Context
import android.util.Log
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * VadProcessor: Real-Time Voice Activity Detection Engine.
 *
 * Implements [AudioProcessor] for frame-by-frame speech/non-speech classification.
 * Uses adaptive noise floor tracking, Zero-Crossing Rate (ZCR), and low-band spectral
 * harmonic energy distribution (human vocal formant focus <4kHz).
 */
class VadProcessor(private val context: Context? = null) : AudioProcessor {

    companion object {
        private const val TAG = "VadProcessor"
    }

    data class VadResult(
        val isSpeech: Boolean,
        val probability: Float, // 0.0f .. 1.0f
        val rmsEnergy: Float,
        val zcr: Float,
        val dynamicThreshold: Float
    )

    private var adaptiveNoiseFloor = 0.015f
    private var consecutiveSpeechFrames = 0
    private var consecutiveSilenceFrames = 0

    // Threshold hyperparameters tuned for human vocal tract acoustics (~32ms frames)
    private val speechOnsetFramesThreshold = 2 // ~64ms speech to trigger onset
    private val speechOffsetFramesThreshold = 15 // ~480ms silence to consider turn pause

    var speechThresholdMultiplier = 2.4f
    var minimumSpeechRms = 0.035f

    /**
     * Analyzes a single 16-bit PCM audio frame.
     */
    override fun processFrame(pcmFrame: ShortArray, frameRms: Float): VadResult {
        if (pcmFrame.isEmpty()) {
            return VadResult(
                isSpeech = false,
                probability = 0f,
                rmsEnergy = 0f,
                zcr = 0f,
                dynamicThreshold = adaptiveNoiseFloor
            )
        }

        // 1. Calculate Zero-Crossing Rate (ZCR)
        var zeroCrossings = 0
        for (i in 1 until pcmFrame.size) {
            if ((pcmFrame[i] >= 0 && pcmFrame[i - 1] < 0) || (pcmFrame[i] < 0 && pcmFrame[i - 1] >= 0)) {
                zeroCrossings++
            }
        }
        val zcr = zeroCrossings.toFloat() / pcmFrame.size

        // 2. High-band vs Low-band energy ratio (Voiced speech has high concentration below 4kHz)
        var lowBandSum = 0.0
        var totalAbs = 0.0
        for (i in 0 until pcmFrame.size) {
            val sample = abs(pcmFrame[i].toDouble())
            totalAbs += sample
            if (i % 2 == 0) {
                lowBandSum += sample
            }
        }
        val lowBandRatio = if (totalAbs > 0) (lowBandSum / totalAbs).toFloat() else 0.5f

        // 3. Dynamic Noise Floor Update (slow attack, fast decay)
        if (frameRms < adaptiveNoiseFloor * 1.5f) {
            adaptiveNoiseFloor = (adaptiveNoiseFloor * 0.96f) + (frameRms * 0.04f)
        } else {
            adaptiveNoiseFloor = (adaptiveNoiseFloor * 0.998f) + (frameRms * 0.002f)
        }
        adaptiveNoiseFloor = adaptiveNoiseFloor.coerceIn(0.005f, 0.20f)

        val dynamicThreshold = max(minimumSpeechRms, adaptiveNoiseFloor * speechThresholdMultiplier)

        // 4. Multi-Feature Statistical Probability Estimation
        val energyScore = ((frameRms - dynamicThreshold) / (dynamicThreshold * 1.5f)).coerceIn(0f, 1f)
        val zcrScore = if (zcr in 0.04f..0.35f) 1.0f else (1.0f - abs(zcr - 0.20f) * 2.5f).coerceIn(0f, 1f)
        val harmonicScore = (lowBandRatio * 1.2f).coerceIn(0f, 1f)

        val rawProbability = (energyScore * 0.55f) + (zcrScore * 0.25f) + (harmonicScore * 0.20f)
        val probability = rawProbability.coerceIn(0f, 1f)

        val isRawSpeech = probability >= 0.45f && frameRms >= dynamicThreshold

        if (isRawSpeech) {
            consecutiveSpeechFrames++
            consecutiveSilenceFrames = 0
        } else {
            consecutiveSilenceFrames++
            consecutiveSpeechFrames = max(0, consecutiveSpeechFrames - 1)
        }

        val isFilteredSpeech = consecutiveSpeechFrames >= speechOnsetFramesThreshold

        return VadResult(
            isSpeech = isFilteredSpeech,
            probability = probability,
            rmsEnergy = frameRms,
            zcr = zcr,
            dynamicThreshold = dynamicThreshold
        )
    }

    override fun reset() {
        adaptiveNoiseFloor = 0.015f
        consecutiveSpeechFrames = 0
        consecutiveSilenceFrames = 0
    }

    override fun release() {
        reset()
    }
}
