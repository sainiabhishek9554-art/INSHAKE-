package com.example.system.conversation

/**
 * State machine states for the unified conversational engine.
 */
enum class ConversationState {
    /**
     * Waiting for wake word or manual user tap. VAD is active in low-power background mode.
     */
    IDLE,

    /**
     * User speech active or initiated. Audio buffer is actively accumulating PCM frames.
     * Transitions to PROCESSING after ~700-1000ms of trailing silence.
     */
    LISTENING,

    /**
     * Speech turn completed. Transcribing, executing AI reasoning / tool dispatch, and synthesizing reply.
     */
    PROCESSING,

    /**
     * Synthesized TTS speech is currently playing through speaker.
     * AudioRecord + VAD run concurrently with AEC for natural voice barge-in interruptions.
     */
    SPEAKING,

    /**
     * Post-speech grace period window (default 5s). Keeps mic armed for follow-up questions
     * without requiring wake-word re-trigger. Any speech resets to LISTENING; timeout returns to IDLE.
     */
    GRACE
}

data class ConversationUiModel(
    val state: ConversationState = ConversationState.IDLE,
    val rmsAudioLevel: Float = 0f,
    val vadProbability: Float = 0f,
    val isAecActive: Boolean = false,
    val currentTurnTranscript: String = "",
    val liveAssistantResponse: String = "",
    val graceRemainingSeconds: Int = 0,
    val statusText: String = "Ready (Say 'Inshake' or Tap Mic)"
)
