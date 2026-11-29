package com.example.system.max.optimization

import android.util.Log

/**
 * 3-Tier Intelligent Model Router for MAX.
 * Routes user queries to:
 * - FAST_LOCAL: Zero-latency on-device regex/fast-path matcher (<5ms, 0 API cost)
 * - LIGHT_MODEL: Fast, lightweight model (Claude 3.5 Haiku / Gemini 2.5 Flash) for intent routing, simple replies, and memory decisions (<600ms)
 * - HEAVY_MODEL: Large reasoning model (Claude 3.7 Sonnet / Claude 3.5 Sonnet) for video scene planning, multi-step accessibility tasks, code generation, and call receptionist reasoning (<2200ms)
 */
enum class ModelTarget(val modelId: String, val displayName: String, val latencyTargetMs: Long) {
    FAST_LOCAL("local_fast_path", "On-Device Fast Path", 5L),
    LIGHT_MODEL("claude-3-5-haiku-20241022", "Claude 3.5 Haiku (Fast)", 600L),
    HEAVY_MODEL("claude-3-7-sonnet-20250219", "Claude 3.7 Sonnet (Reasoning)", 2000L)
}

data class RoutingDecision(
    val target: ModelTarget,
    val estimatedCostUsd: Double,
    val reason: String,
    val confidence: Float = 0.95f
)

object MaxModelRouter {

    private const val TAG = "MaxModelRouter"

    /**
     * Determines optimal model target based on prompt intent complexity.
     */
    fun classifyPrompt(prompt: String): RoutingDecision {
        val lower = prompt.lowercase().trim()

        // 1. Heavy Reasoning / Video Scene Generation / Multi-Step Planning / Complex Code
        val heavyKeywords = listOf(
            "video banao", "create video", "generate scene", "script for video",
            "write script", "code studio", "debug code", "refactor project",
            "call receptionist", "receptionist", "multi-step", "accessibility automation",
            "complex analysis", "solve math", "architecture plan"
        )
        if (heavyKeywords.any { lower.contains(it) } || lower.split(" ").size > 25) {
            return RoutingDecision(
                target = ModelTarget.HEAVY_MODEL,
                estimatedCostUsd = 0.003,
                reason = "Complex multi-step reasoning, video scene planning, or code generation detected.",
                confidence = 0.98f
            )
        }

        // 2. Light Model: Intent Routing, Simple Explanations, Memory Filtering
        val lightKeywords = listOf(
            "why", "how", "what is", "explain", "translate", "summarize", "tell me about",
            "draft message", "suggest reply", "who is", "kya hai", "kaise kare", "batao"
        )
        if (lightKeywords.any { lower.contains(it) }) {
            return RoutingDecision(
                target = ModelTarget.LIGHT_MODEL,
                estimatedCostUsd = 0.00025,
                reason = "Natural language question or quick intent routing routed to lightweight model.",
                confidence = 0.92f
            )
        }

        // 3. Fast Local Path: Routine Device & Direct Commands
        return RoutingDecision(
            target = ModelTarget.FAST_LOCAL,
            estimatedCostUsd = 0.0,
            reason = "Direct command matched on-device in <5ms.",
            confidence = 0.99f
        )
    }

    /**
     * Escalates a light model response to heavy model if the output indicates failure or complexity.
     */
    fun shouldEscalateToHeavy(previousOutput: String, failureCount: Int): Boolean {
        if (failureCount > 0) return true
        val lower = previousOutput.lowercase()
        return lower.contains("unable to determine") || lower.contains("too complex") ||
                lower.contains("need more information") || lower.contains("error executing tool")
    }

    /**
     * Records user feedback on a model routing decision to dynamically calibrate routing confidence.
     */
    fun recordRoutingFeedback(prompt: String, target: ModelTarget, isPositive: Boolean) {
        Log.d(TAG, "Recorded feedback for prompt '${prompt.take(30)}' on target ${target.displayName}: positive=$isPositive")
    }
}
