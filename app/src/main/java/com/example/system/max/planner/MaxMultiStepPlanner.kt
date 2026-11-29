package com.example.system.max.planner

import android.util.Log
import com.example.system.max.core.MaxEngine
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxToolRegistry
import com.example.system.max.core.MaxToolResult
import com.example.system.max.security.MaxSecurityPolicy

/**
 * Single Plan Step model.
 */
data class MaxPlanStep(
    val stepNumber: Int,
    val toolName: String,
    val parameters: Map<String, Any>,
    val description: String,
    val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW
)

/**
 * Structured Plan produced by Claude for multi-step requests.
 */
data class MaxExecutionPlan(
    val planId: String = java.util.UUID.randomUUID().toString(),
    val goal: String,
    val spokenSummary: String,
    val steps: List<MaxPlanStep>
)

data class PlanExecutionProgress(
    val planId: String,
    val currentStepIndex: Int,
    val totalSteps: Int,
    val status: PlanStatus,
    val pendingConfirmationStep: MaxPlanStep? = null,
    val lastResult: MaxToolResult? = null
)

enum class PlanStatus {
    NOT_STARTED,
    EXECUTING,
    WAITING_FOR_CONFIRMATION,
    COMPLETED,
    FAILED,
    CANCELLED
}

object MaxMultiStepPlanner {

    private const val TAG = "MaxMultiStepPlanner"

    /**
     * Determines whether a user request requires multi-step planning.
     */
    fun isMultiStepRequest(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val keywords = listOf(
            "then", "and then", "after that", "first", "and send",
            "summarize and email", "find and call", "read and reply", "routine"
        )
        return keywords.any { lower.contains(it) } || prompt.split(" ").size > 12
    }

    /**
     * Parses a multi-step execution plan from structured tool/LLM response.
     */
    fun buildPlanFromToolChain(
        goal: String,
        steps: List<MaxPlanStep>
    ): MaxExecutionPlan {
        val stepSummaries = steps.joinToString("; ") { "Step ${it.stepNumber}: ${it.description}" }
        val spoken = "I have a ${steps.size}-step plan to $goal. First, $stepSummaries."

        return MaxExecutionPlan(
            goal = goal,
            spokenSummary = spoken,
            steps = steps
        )
    }

    /**
     * Executes plan step by step with verification and risk confirmation pauses.
     */
    suspend fun executePlanStepByStep(
        plan: MaxExecutionPlan,
        maxEngine: MaxEngine,
        onProgress: (PlanExecutionProgress) -> Unit,
        speechNarrator: (String) -> Unit
    ): Boolean {
        Log.i(TAG, "Starting step-by-step plan execution for goal: '${plan.goal}'")
        
        // 1. Read plan summary aloud
        speechNarrator(plan.spokenSummary)

        for (i in plan.steps.indices) {
            val step = plan.steps[i]
            
            // Check risk & taint requirements
            val toolDef = MaxToolRegistry.getTool(step.toolName)
            val riskLevel = toolDef?.riskLevel ?: MaxRiskLevel.LOW
            val isTainted = maxEngine.taintManager.isTainted.value
            
            val requiresConfirmation = MaxSecurityPolicy.requiresTaintConfirmation(
                toolName = step.toolName,
                riskLevel = riskLevel,
                isTainted = isTainted
            )

            if (requiresConfirmation) {
                Log.w(TAG, "Plan execution paused at Step ${step.stepNumber} (${step.toolName}) for HIGH RISK / TAINT spoken confirmation.")
                onProgress(
                    PlanExecutionProgress(
                        planId = plan.planId,
                        currentStepIndex = i,
                        totalSteps = plan.steps.size,
                        status = PlanStatus.WAITING_FOR_CONFIRMATION,
                        pendingConfirmationStep = step
                    )
                )
                speechNarrator("Step ${step.stepNumber} requires confirmation: ${step.description}. Should I proceed?")
                return false // Stop execution until user gives fresh spoken confirmation
            }

            // Execute step
            onProgress(
                PlanExecutionProgress(
                    planId = plan.planId,
                    currentStepIndex = i,
                    totalSteps = plan.steps.size,
                    status = PlanStatus.EXECUTING
                )
            )

            val result = maxEngine.executeSingleToolDirect(step.toolName, step.parameters)
            
            if (!result.success) {
                Log.e(TAG, "Step ${step.stepNumber} failed: ${result.output}. Aborting plan.")
                onProgress(
                    PlanExecutionProgress(
                        planId = plan.planId,
                        currentStepIndex = i,
                        totalSteps = plan.steps.size,
                        status = PlanStatus.FAILED,
                        lastResult = result
                    )
                )
                speechNarrator("Plan execution stopped because Step ${step.stepNumber} failed: ${result.output}")
                return false
            }
        }

        onProgress(
            PlanExecutionProgress(
                planId = plan.planId,
                currentStepIndex = plan.steps.size,
                totalSteps = plan.steps.size,
                status = PlanStatus.COMPLETED
            )
        )
        speechNarrator("Plan completed successfully.")
        return true
    }
}
