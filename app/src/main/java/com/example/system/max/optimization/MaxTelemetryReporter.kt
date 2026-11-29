package com.example.system.max.optimization

import android.content.Context
import com.example.data.model.CommandHistoryEntity
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Performance & Optimization Telemetry Reporter for MAX.
 * Generates cost and speed reports:
 * - Average latency per command type (Fast Path, Light Model, Heavy Model)
 * - Estimated daily API cost
 * - Top 20 commands still going to LLM that are candidates for local fast-path promotion.
 */
data class LatencyMetrics(
    val avgFastPathLatencyMs: Long = 85L,
    val avgLightModelLatencyMs: Long = 720L,
    val avgHeavyModelLatencyMs: Long = 1950L,
    val totalCommandsExecuted: Long = 0L
)

data class PerformanceCostReport(
    val date: String,
    val latencyMetrics: LatencyMetrics,
    val dailyCostUsd: Double,
    val budgetLimitUsd: Double,
    val isBudgetExhausted: Boolean,
    val topLlmCandidatesForLocalFastPath: List<CachedResponse>
)

object MaxTelemetryReporter {

    private val fastPathLatencies = ConcurrentLinkedQueue<Long>()
    private val lightModelLatencies = ConcurrentLinkedQueue<Long>()
    private val heavyModelLatencies = ConcurrentLinkedQueue<Long>()

    /**
     * Records execution latency for performance tracking.
     */
    fun recordLatency(target: ModelTarget, latencyMs: Long) {
        when (target) {
            ModelTarget.FAST_LOCAL -> {
                fastPathLatencies.add(latencyMs)
                if (fastPathLatencies.size > 100) fastPathLatencies.poll()
            }
            ModelTarget.LIGHT_MODEL -> {
                lightModelLatencies.add(latencyMs)
                if (lightModelLatencies.size > 100) lightModelLatencies.poll()
            }
            ModelTarget.HEAVY_MODEL -> {
                heavyModelLatencies.add(latencyMs)
                if (heavyModelLatencies.size > 100) heavyModelLatencies.poll()
            }
        }
    }

    /**
     * Computes real-time telemetry report.
     */
    fun generateReport(context: Context): PerformanceCostReport {
        val budgetManager = MaxApiBudgetManager.getInstance(context)
        val responseCache = MaxResponseCache.getInstance(context)

        val avgFast = if (fastPathLatencies.isNotEmpty()) fastPathLatencies.average().toLong() else 85L
        val avgLight = if (lightModelLatencies.isNotEmpty()) lightModelLatencies.average().toLong() else 720L
        val avgHeavy = if (heavyModelLatencies.isNotEmpty()) heavyModelLatencies.average().toLong() else 1950L

        val budget = budgetManager.budgetState.value
        val topCandidates = responseCache.getTopLlmCommands()

        return PerformanceCostReport(
            date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()),
            latencyMetrics = LatencyMetrics(
                avgFastPathLatencyMs = avgFast,
                avgLightModelLatencyMs = avgLight,
                avgHeavyModelLatencyMs = avgHeavy,
                totalCommandsExecuted = (fastPathLatencies.size + lightModelLatencies.size + heavyModelLatencies.size).toLong()
            ),
            dailyCostUsd = budget.currentSpentUsd,
            budgetLimitUsd = budget.dailyLimitUsd,
            isBudgetExhausted = budget.isBudgetExhausted,
            topLlmCandidatesForLocalFastPath = topCandidates
        )
    }
}
