package com.example.data.model

/**
 * AI Model Options & Self-Healing Auto-Switch Configuration.
 * Empowers the AI to think fast, respond fast, and automatically switch models in real-time if a model is busy, rate-limited, or slow.
 */
enum class AiModelOption(
    val modelId: String,
    val displayName: String,
    val speedBadge: String,
    val description: String,
    val icon: String,
    val defaultThinkingBudget: Int,
    val timeoutSeconds: Long
) {
    AUTO(
        modelId = "AUTO",
        displayName = "Autonomous Auto-Switch",
        speedBadge = "AUTO-HEAL ⚡",
        description = "Instant response: auto-switches to fastest healthy model if primary is busy or rate-limited",
        icon = "🤖",
        defaultThinkingBudget = 0,
        timeoutSeconds = 7L
    ),
    FLASH_LITE(
        modelId = "gemini-3.1-flash-lite-preview",
        displayName = "Gemini 3.1 Flash-Lite",
        speedBadge = "ULTRA FAST ⚡⚡",
        description = "Lowest latency, instant responses, rapid action dispatch & zero thinking delay",
        icon = "⚡",
        defaultThinkingBudget = 0,
        timeoutSeconds = 6L
    ),
    FLASH_3_5(
        modelId = "gemini-3.5-flash",
        displayName = "Gemini 3.5 Flash",
        speedBadge = "FAST & SMART 🚀",
        description = "Recommended default: high intelligence with fast thinking & responsive dialogue",
        icon = "🚀",
        defaultThinkingBudget = 0,
        timeoutSeconds = 9L
    ),
    FLASH_LATEST(
        modelId = "gemini-flash-latest",
        displayName = "Gemini Flash Latest",
        speedBadge = "HIGH VOLUME ⚡",
        description = "Maximum throughput, zero-stall fallback, ideal for continuous conversation",
        icon = "⚡",
        defaultThinkingBudget = 0,
        timeoutSeconds = 9L
    ),
    PRO(
        modelId = "gemini-3.1-pro-preview",
        displayName = "Gemini 3.1 Pro",
        speedBadge = "DEEP REASONING 🧠",
        description = "Deep reasoning & complex STEM logic with automatic fallback to Flash if busy",
        icon = "🧠",
        defaultThinkingBudget = 256,
        timeoutSeconds = 15L
    );

    companion object {
        fun fromModelId(id: String?): AiModelOption {
            if (id.isNullOrBlank()) return AUTO
            return values().firstOrNull { it.modelId.equals(id, ignoreCase = true) } ?: AUTO
        }

        /**
         * Returns an ordered list of models to execute.
         * If the first model in the list is busy (429/503), the engine instantly cascades to the next.
         */
        fun getFallbackChain(preferredModelId: String): List<String> {
            val selected = fromModelId(preferredModelId)
            return when (selected) {
                AUTO -> listOf(
                    "gemini-3.1-flash-lite-preview",
                    "gemini-3.5-flash",
                    "gemini-flash-latest",
                    "gemini-3.1-pro-preview"
                )
                FLASH_LITE -> listOf(
                    "gemini-3.1-flash-lite-preview",
                    "gemini-3.5-flash",
                    "gemini-flash-latest",
                    "gemini-3.1-pro-preview"
                )
                FLASH_3_5 -> listOf(
                    "gemini-3.5-flash",
                    "gemini-3.1-flash-lite-preview",
                    "gemini-flash-latest",
                    "gemini-3.1-pro-preview"
                )
                FLASH_LATEST -> listOf(
                    "gemini-flash-latest",
                    "gemini-3.1-flash-lite-preview",
                    "gemini-3.5-flash",
                    "gemini-3.1-pro-preview"
                )
                PRO -> listOf(
                    "gemini-3.1-pro-preview",
                    "gemini-3.5-flash",
                    "gemini-3.1-flash-lite-preview",
                    "gemini-flash-latest"
                )
            }
        }
    }
}

/**
 * Event emitted whenever the autonomous model self-switcher switches to a fallback model.
 */
data class ModelSwitchEvent(
    val previousModel: String,
    val newModel: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)
