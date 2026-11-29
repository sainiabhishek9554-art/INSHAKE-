package com.example.system.max.planner

import android.util.Log
import com.example.system.max.core.MaxRiskLevel

/**
 * Single-Question Clarification Policy Enforcement for MAX.
 * Rule: Ask at most ONE short question, and ONLY when the action is ambiguous AND risky.
 * Non-risky or alias-resolved queries must NEVER trigger a clarification question.
 */
data class ClarificationDecision(
    val shouldAskQuestion: Boolean,
    val questionText: String? = null,
    val reason: String
)

object MaxClarificationPolicy {

    private const val TAG = "MaxClarificationPolicy"

    /**
     * Evaluates whether a clarification question is strictly permitted and necessary.
     */
    fun evaluateClarificationNeed(
        userPrompt: String,
        targetRecipientOrArg: String?,
        matchedCandidates: List<String>,
        riskLevel: MaxRiskLevel,
        isAliasResolved: Boolean
    ): ClarificationDecision {
        // Rule 1: If target was successfully resolved via alias memory, NO clarification question allowed
        if (isAliasResolved) {
            return ClarificationDecision(
                shouldAskQuestion = false,
                reason = "Target resolved via personal alias memory. No clarification needed."
            )
        }

        // Rule 2: If the action is LOW risk (e.g. read screen, check weather, time query), DO NOT ask questions
        if (riskLevel <= MaxRiskLevel.LOW) {
            return ClarificationDecision(
                shouldAskQuestion = false,
                reason = "Action is LOW risk. Proceeding with best match without clarification."
            )
        }

        // Rule 3: If candidate target list is unambiguous (1 candidate or empty), DO NOT ask questions
        if (matchedCandidates.size <= 1) {
            return ClarificationDecision(
                shouldAskQuestion = false,
                reason = "Recipient/target is unambiguous. No clarification needed."
            )
        }

        // Rule 4: Action IS risky AND target IS ambiguous (2+ matching candidates). Ask EXACTLY ONE short question.
        val top2 = matchedCandidates.take(2).joinToString(" or ")
        val shortQuestion = "Did you mean $top2?"

        Log.i(TAG, "Clarification permitted: Action is RISKY (${riskLevel.levelName}) & AMBIGUOUS (${matchedCandidates.size} candidates). Question: '$shortQuestion'")

        return ClarificationDecision(
            shouldAskQuestion = true,
            questionText = shortQuestion,
            reason = "Action is risky and recipient is ambiguous."
        )
    }
}
