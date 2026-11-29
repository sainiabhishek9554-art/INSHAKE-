package com.example.system.social

import android.util.Log
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Status of an individual automation step or the overall task.
 */
enum class AutomationStepStatus {
    WAITING,
    RUNNING,
    SUCCESS,
    FAILED,
    CANCELLED
}

/**
 * Represents a single observable step within a screen automation sequence.
 */
data class AutomationStep(
    val id: String = UUID.randomUUID().toString(),
    val index: Int,
    val title: String,
    val description: String = "",
    val status: AutomationStepStatus = AutomationStepStatus.WAITING,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Represents the complete state of an active or recent screen automation task.
 */
data class ScreenAutomationTaskState(
    val taskId: String = UUID.randomUUID().toString(),
    val app: String = "",
    val action: String = "",
    val target: String? = null,
    val content: String? = null,
    val isRunning: Boolean = false,
    val overallStatus: AutomationStepStatus = AutomationStepStatus.WAITING,
    val steps: List<AutomationStep> = emptyList(),
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0L,
    val summaryMessage: String = "",
    val errorMessage: String? = null
)

/**
 * Real-time tracker and lifecycle coordinator for ScreenAutomationService.
 * Manages step-by-step telemetry, 'Success' / 'Failed' / 'Waiting' / 'Cancelled' statuses,
 * and handles emergency 'Cancel All' interruptions.
 */
object ScreenAutomationTracker {
    private const val TAG = "ScreenAutomationTracker"

    private val _currentTaskState = MutableStateFlow<ScreenAutomationTaskState?>(null)
    val currentTaskState: StateFlow<ScreenAutomationTaskState?> = _currentTaskState.asStateFlow()

    private val _recentTasks = MutableStateFlow<List<ScreenAutomationTaskState>>(emptyList())
    val recentTasks: StateFlow<List<ScreenAutomationTaskState>> = _recentTasks.asStateFlow()

    @Volatile
    var isCancellationRequested: Boolean = false
        private set

    private var activeJob: Job? = null

    /**
     * Attaches an active coroutine job to allow immediate cancellation via 'Cancel All'.
     */
    fun attachJob(job: Job) {
        activeJob = job
    }

    /**
     * Starts tracking a new screen automation sequence with predefined expected steps.
     */
    fun startTask(
        app: String,
        action: String,
        target: String?,
        content: String?,
        stepTitles: List<Pair<String, String>> // Pair of Title and Description
    ): String {
        isCancellationRequested = false
        val taskId = UUID.randomUUID().toString()

        val initialSteps = stepTitles.mapIndexed { index, (title, desc) ->
            AutomationStep(
                index = index,
                title = title,
                description = desc,
                status = if (index == 0) AutomationStepStatus.RUNNING else AutomationStepStatus.WAITING
            )
        }

        val newTask = ScreenAutomationTaskState(
            taskId = taskId,
            app = app,
            action = action,
            target = target,
            content = content,
            isRunning = true,
            overallStatus = AutomationStepStatus.RUNNING,
            steps = initialSteps,
            startedAt = System.currentTimeMillis(),
            summaryMessage = "Executing $action on $app..."
        )

        _currentTaskState.value = newTask
        Log.d(TAG, "Started automation task $taskId for $app:$action with ${initialSteps.size} steps")
        return taskId
    }

    /**
     * Updates an individual step's progress and status.
     */
    fun updateStep(
        stepIndex: Int,
        status: AutomationStepStatus,
        durationMs: Long = 0L,
        errorMessage: String? = null
    ) {
        val current = _currentTaskState.value ?: return
        val updatedSteps = current.steps.map { step ->
            if (step.index == stepIndex) {
                step.copy(
                    status = status,
                    durationMs = durationMs,
                    errorMessage = errorMessage
                )
            } else if (status == AutomationStepStatus.SUCCESS && step.index == stepIndex + 1 && step.status == AutomationStepStatus.WAITING) {
                // Automatically transition the next waiting step to RUNNING
                step.copy(status = AutomationStepStatus.RUNNING)
            } else {
                step
            }
        }

        val newOverallStatus = when {
            isCancellationRequested -> AutomationStepStatus.CANCELLED
            status == AutomationStepStatus.FAILED -> AutomationStepStatus.FAILED
            updatedSteps.all { it.status == AutomationStepStatus.SUCCESS } -> AutomationStepStatus.SUCCESS
            else -> AutomationStepStatus.RUNNING
        }

        _currentTaskState.value = current.copy(
            steps = updatedSteps,
            overallStatus = newOverallStatus
        )
    }

    /**
     * Marks the overall task as complete (Success or Failed).
     */
    fun finishTask(
        success: Boolean,
        summaryMessage: String,
        errorMessage: String? = null
    ) {
        val current = _currentTaskState.value ?: return
        val finalStatus = if (isCancellationRequested) {
            AutomationStepStatus.CANCELLED
        } else if (success) {
            AutomationStepStatus.SUCCESS
        } else {
            AutomationStepStatus.FAILED
        }

        val completedSteps = current.steps.map { step ->
            if (step.status == AutomationStepStatus.RUNNING || step.status == AutomationStepStatus.WAITING) {
                step.copy(status = if (success) AutomationStepStatus.SUCCESS else if (isCancellationRequested) AutomationStepStatus.CANCELLED else AutomationStepStatus.FAILED)
            } else {
                step
            }
        }

        val finishedTask = current.copy(
            isRunning = false,
            overallStatus = finalStatus,
            steps = completedSteps,
            completedAt = System.currentTimeMillis(),
            summaryMessage = summaryMessage,
            errorMessage = errorMessage
        )

        _currentTaskState.value = finishedTask

        // Append to recent tasks history (keep last 15)
        val history = _recentTasks.value.toMutableList()
        history.add(0, finishedTask)
        if (history.size > 15) {
            _recentTasks.value = history.take(15)
        } else {
            _recentTasks.value = history
        }

        activeJob = null
        Log.d(TAG, "Finished automation task ${current.taskId}: $finalStatus")
    }

    /**
     * Emergency 'Cancel All' trigger. Immediately aborts all ongoing operations,
     * cancels active jobs, and updates step telemetry.
     */
    fun cancelAllAutomations(reason: String = "User triggered Emergency Cancel All") {
        isCancellationRequested = true
        activeJob?.cancel()
        activeJob = null

        val current = _currentTaskState.value
        if (current != null && current.isRunning) {
            val cancelledSteps = current.steps.map { step ->
                if (step.status == AutomationStepStatus.RUNNING || step.status == AutomationStepStatus.WAITING) {
                    step.copy(status = AutomationStepStatus.CANCELLED, errorMessage = "Cancelled by user")
                } else {
                    step
                }
            }

            val cancelledTask = current.copy(
                isRunning = false,
                overallStatus = AutomationStepStatus.CANCELLED,
                steps = cancelledSteps,
                completedAt = System.currentTimeMillis(),
                summaryMessage = "🛑 Emergency Stop: $reason",
                errorMessage = reason
            )

            _currentTaskState.value = cancelledTask

            val history = _recentTasks.value.toMutableList()
            history.add(0, cancelledTask)
            _recentTasks.value = history.take(15)
        }

        Log.w(TAG, "Emergency Cancel All executed: $reason")
    }

    /**
     * Checks if cancellation was requested. Throws an exception or returns boolean
     * to immediately interrupt delays and UI gestures.
     */
    fun checkCancellation(): Boolean {
        return isCancellationRequested
    }

    /**
     * Clears the current active task preview.
     */
    fun clearCurrentTask() {
        _currentTaskState.value = null
    }
}
