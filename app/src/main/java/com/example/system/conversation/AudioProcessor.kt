package com.example.system.conversation

/**
 * AudioProcessor: Core interface for frame-by-frame audio analysis and Voice Activity Detection (VAD).
 */
interface AudioProcessor {
    /**
     * Analyzes a single 16-bit PCM mono audio frame (e.g., 512 samples at 16kHz).
     *
     * @param pcmFrame The raw 16-bit PCM audio samples.
     * @param frameRms The root-mean-square energy level of the frame.
     * @return VadProcessor.VadResult containing classification, confidence score, and metrics.
     */
    fun processFrame(pcmFrame: ShortArray, frameRms: Float): VadProcessor.VadResult

    /**
     * Resets internal temporal state (hidden layers, recurrent states, consecutive frame counters).
     */
    fun reset()

    /**
     * Releases any hardware, native model sessions, or tensor buffers.
     */
    fun release()
}
