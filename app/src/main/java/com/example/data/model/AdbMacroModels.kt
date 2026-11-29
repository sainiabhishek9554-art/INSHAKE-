package com.example.data.model

import java.util.UUID

enum class AdbMacroCategory(val displayName: String, val emoji: String, val badgeColor: Long) {
    PENETRATION_TESTING("Pen-Testing", "🛡️", 0xFFFF0055),
    SYSTEM_DIAGNOSTICS("Diagnostics", "⚡", 0xFF00F0FF),
    NETWORK_RECON("Network Recon", "🌐", 0xFF00FF88),
    HARDWARE_HEALTH("Hardware Health", "🔌", 0xFFFFB703),
    HOST_PC_OPS("Host PC Ops", "💻", 0xFFBD00FF),
    CUSTOM("Custom", "⚙️", 0xFF38BDF8)
}

data class AdbMacroStep(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val command: String,
    val description: String = "",
    val delayMs: Long = 350L,
    val isAdbShell: Boolean = true
)

data class AdbMacroSequence(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val category: AdbMacroCategory,
    val steps: List<AdbMacroStep>,
    val colorHex: Long = 0xFF00F0FF,
    val isPreset: Boolean = true,
    val executionCount: Int = 0,
    val lastRunTime: String? = null,
    val isFavorite: Boolean = false
) {
    val totalSteps: Int get() = steps.size
    val estimatedDurationMs: Long get() = steps.sumOf { it.delayMs + 200L }
}

enum class MacroStepStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    ERROR,
    SKIPPED
}

data class MacroStepResult(
    val stepId: String,
    val stepLabel: String,
    val command: String,
    val status: MacroStepStatus = MacroStepStatus.PENDING,
    val output: String = "",
    val executionDurationMs: Long = 0L,
    val timestamp: String = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault()).format(java.util.Date())
)

data class MacroExecutionSession(
    val macro: AdbMacroSequence,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val currentStepIndex: Int = 0,
    val stepResults: List<MacroStepResult> = emptyList(),
    val aggregatedTerminalLog: String = "",
    val startTimeMillis: Long = System.currentTimeMillis(),
    val endTimeMillis: Long? = null,
    val isSuccess: Boolean = true
) {
    val progress: Float
        get() = if (macro.steps.isEmpty()) 1f else (currentStepIndex.toFloat() / macro.steps.size).coerceIn(0f, 1f)
}
