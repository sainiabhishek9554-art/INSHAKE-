package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * Pillars of AI Self-Evolution & Recursive Self-Improvement
 */
enum class SelfEvolutionPillar(val displayName: String, val badge: String) {
    SELF_EDITING_CONTROL_LOOP(
        "Self-Editing Scaffolding & Control Loop",
        "LOOP-EDIT"
    ),
    NEURAL_ARCHITECTURE_SEARCH(
        "Neural Architecture Search & AutoML (AlphaEvolve)",
        "NAS-AUTOML"
    ),
    SELF_GENERATED_FINE_TUNING(
        "Self-Play & Constitutional AI Fine-Tuning",
        "RLAIF-DATA"
    )
}

/**
 * Detailed status of a self-evolution candidate mutation
 */
@JsonClass(generateAdapter = true)
data class EvolutionMutation(
    val id: String,
    val pillar: String, // String representation of SelfEvolutionPillar
    val targetComponent: String, // e.g., "System Instruction", "Tool Dispatcher", "RAG Prompt", "AutoML Search Space", "Self-Critique Evaluator"
    val description: String,
    val baselineScore: Double,
    val candidateScore: Double,
    val metricName: String, // e.g. "Instruction Adherence", "Grounding Precision", "Loss Reduction", "Tool Efficiency"
    val diffPreview: String,
    val decision: String, // "KEPT" (improved metric), "REVERTED" (degraded/neutral), "CANDIDATE"
    val reasoning: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Complete Report Data for an AI Self-Evolution cycle
 */
@JsonClass(generateAdapter = true)
data class AiEvolutionReportData(
    val cycleId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val activePillar: String, // e.g. "ALL" or specific pillar
    val currentAiVersion: String,
    val nextAiVersion: String,
    val mutations: List<EvolutionMutation> = emptyList(),
    val overallImprovementPercent: Double = 0.0,
    val status: String = "SUCCESS", // "SUCCESS", "ITERATING", "REVERTED"
    val summary: String = ""
)

/**
 * Dynamic Prompt & Scaffolding Template that the AI inspects and edits
 */
data class SystemScaffoldingConfig(
    val promptVersion: String = "v3.2.0",
    val promptModifier: String = "",
    val activeToolDefinitions: List<String> = emptyList(),
    val toolOptimizationRules: String = "",
    val autoMlSearchIterations: Int = 12,
    val constitutionalSelfPlayRounds: Int = 5,
    val measuredPerformanceScore: Double = 94.2
)
