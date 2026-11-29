package com.example.system.max.telecom

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Call Receptionist State Machine States:
 * - RINGING: Incoming call is detected and ringing
 * - ASKING_BOSS: MAX speaks to Boss in Hinglish asking what to do
 * - WAITING_BOSS_COMMAND: MAX listens for Boss's voice command (with 8s timeout & retry)
 * - EXECUTING: MAX executes Boss's direct command (answer, reject, silence, SMS)
 * - IN_CALL_AI: MAX answers call on speakerphone and speaks to caller on Boss's behalf
 * - RELAY_TO_BOSS: MAX summarizes caller's message to Boss in 1 concise Hinglish sentence
 * - ENDED: Call session finished, summary logged, notification posted
 */
enum class CallReceptionistStateMachine {
    IDLE,
    RINGING,
    ASKING_BOSS,
    WAITING_BOSS_COMMAND,
    EXECUTING,
    IN_CALL_AI,
    RELAY_TO_BOSS,
    ENDED
}

// Type aliases for seamless compatibility
typealias ReceptionistState = CallReceptionistStateMachine
typealias CallReceptionistState = CallReceptionistStateMachine

/**
 * Structured log record for every state machine transition.
 */
data class StateTransitionLog(
    val fromState: CallReceptionistStateMachine,
    val toState: CallReceptionistStateMachine,
    val reason: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val timestamp: String = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timestampMillis))
)

/**
 * Transition Manager class to handle state transitions, validation, timeout guards, and logging.
 */
class CallReceptionistTransitionManager(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    private val defaultTimeoutSeconds: Int = 8,
    private val onTimeoutTriggered: ((CallReceptionistStateMachine) -> Unit)? = null
) {
    companion object {
        private const val TAG = "CallReceptionistTM"
    }

    private val _currentState = MutableStateFlow(CallReceptionistStateMachine.IDLE)
    val currentState: StateFlow<CallReceptionistStateMachine> = _currentState.asStateFlow()

    private val _activeCallerNumber = MutableStateFlow("")
    val activeCallerNumber: StateFlow<String> = _activeCallerNumber.asStateFlow()

    private val _activeCallerName = MutableStateFlow("")
    val activeCallerName: StateFlow<String> = _activeCallerName.asStateFlow()

    private val _stateHistory = MutableStateFlow<List<StateTransitionLog>>(emptyList())
    val stateHistory: StateFlow<List<StateTransitionLog>> = _stateHistory.asStateFlow()

    private var activeCallStartTimeMs: Long = 0L
    private var stateTimeoutJob: Job? = null

    /**
     * Initiates a new incoming call session.
     */
    fun startSession(phoneNumber: String, callerName: String) {
        _activeCallerNumber.value = phoneNumber
        _activeCallerName.value = callerName
        _stateHistory.value = emptyList()
        activeCallStartTimeMs = System.currentTimeMillis()
        transitionTo(CallReceptionistStateMachine.RINGING, "Incoming call detected from $callerName ($phoneNumber)")
    }

    /**
     * Executes a state transition with detailed logging, history tracking, and timeout arming.
     */
    @Synchronized
    fun transitionTo(
        newState: CallReceptionistStateMachine,
        reason: String,
        timeoutSeconds: Int = defaultTimeoutSeconds
    ): Boolean {
        val oldState = _currentState.value
        if (oldState == newState) {
            Log.d(TAG, "State transition skipped: already in $newState (Reason: '$reason')")
            return false
        }

        // Validate transition
        if (!isValidTransition(oldState, newState)) {
            Log.w(TAG, "⚠️ Warning: Unusual state transition from $oldState -> $newState (Reason: '$reason')")
        }

        // Cancel previous state timeout
        stateTimeoutJob?.cancel()

        _currentState.value = newState

        // Log transition
        val logEntry = StateTransitionLog(
            fromState = oldState,
            toState = newState,
            reason = reason,
            timestampMillis = System.currentTimeMillis()
        )
        _stateHistory.value = _stateHistory.value + logEntry

        Log.i(TAG, "🔄 STATE TRANSITION: [$oldState -> $newState] | Reason: '$reason' | Time: ${logEntry.timestamp}")

        // Post-transition actions & timeout scheduling
        when (newState) {
            CallReceptionistStateMachine.RINGING -> {
                activeCallStartTimeMs = System.currentTimeMillis()
                armStateTimeout(CallReceptionistStateMachine.RINGING, timeoutSeconds)
            }
            CallReceptionistStateMachine.ASKING_BOSS -> {
                armStateTimeout(CallReceptionistStateMachine.ASKING_BOSS, timeoutSeconds)
            }
            CallReceptionistStateMachine.WAITING_BOSS_COMMAND -> {
                armStateTimeout(CallReceptionistStateMachine.WAITING_BOSS_COMMAND, timeoutSeconds)
            }
            CallReceptionistStateMachine.IN_CALL_AI -> {
                armStateTimeout(CallReceptionistStateMachine.IN_CALL_AI, 60) // Longer cap for in-call dialog
            }
            CallReceptionistStateMachine.RELAY_TO_BOSS -> {
                armStateTimeout(CallReceptionistStateMachine.RELAY_TO_BOSS, timeoutSeconds)
            }
            CallReceptionistStateMachine.ENDED -> {
                val durationSec = (System.currentTimeMillis() - activeCallStartTimeMs) / 1000
                Log.i(TAG, "🏁 Call session ENDED. Total handling duration: ${durationSec}s. Transitions logged: ${_stateHistory.value.size}")
            }
            CallReceptionistStateMachine.IDLE, CallReceptionistStateMachine.EXECUTING -> {
                // No automatic timeout arming needed for execution/idle
            }
        }

        return true
    }

    /**
     * Arms a hard timeout guard for states that require user/network response.
     */
    private fun armStateTimeout(state: CallReceptionistStateMachine, timeoutSeconds: Int) {
        stateTimeoutJob = scope.launch {
            delay(timeoutSeconds * 1000L)
            if (_currentState.value == state) {
                Log.w(TAG, "⏱️ Hard timeout reached ($timeoutSeconds s) in state: $state")
                onTimeoutTriggered?.invoke(state)
            }
        }
    }

    /**
     * Validates if transition adheres to the state machine graph.
     */
    private fun isValidTransition(from: CallReceptionistStateMachine, to: CallReceptionistStateMachine): Boolean {
        return when (from) {
            CallReceptionistStateMachine.IDLE -> to == CallReceptionistStateMachine.RINGING || to == CallReceptionistStateMachine.ENDED
            CallReceptionistStateMachine.RINGING -> to in listOf(CallReceptionistStateMachine.ASKING_BOSS, CallReceptionistStateMachine.EXECUTING, CallReceptionistStateMachine.ENDED)
            CallReceptionistStateMachine.ASKING_BOSS -> to in listOf(CallReceptionistStateMachine.WAITING_BOSS_COMMAND, CallReceptionistStateMachine.EXECUTING, CallReceptionistStateMachine.ENDED)
            CallReceptionistStateMachine.WAITING_BOSS_COMMAND -> to in listOf(CallReceptionistStateMachine.EXECUTING, CallReceptionistStateMachine.ENDED)
            CallReceptionistStateMachine.EXECUTING -> to in listOf(CallReceptionistStateMachine.IN_CALL_AI, CallReceptionistStateMachine.ENDED)
            CallReceptionistStateMachine.IN_CALL_AI -> to in listOf(CallReceptionistStateMachine.RELAY_TO_BOSS, CallReceptionistStateMachine.EXECUTING, CallReceptionistStateMachine.ENDED)
            CallReceptionistStateMachine.RELAY_TO_BOSS -> to in listOf(CallReceptionistStateMachine.WAITING_BOSS_COMMAND, CallReceptionistStateMachine.IN_CALL_AI, CallReceptionistStateMachine.ENDED)
            CallReceptionistStateMachine.ENDED -> to == CallReceptionistStateMachine.IDLE || to == CallReceptionistStateMachine.RINGING
        }
    }

    /**
     * Kill switch / emergency handover trigger.
     */
    fun triggerKillSwitch(reason: String = "User requested instant AI shutdown") {
        Log.w(TAG, "🚨 KILL SWITCH ACTIVATED: $reason")
        transitionTo(CallReceptionistStateMachine.ENDED, "Kill Switch: $reason")
    }

    fun resetToIdle() {
        stateTimeoutJob?.cancel()
        _currentState.value = CallReceptionistStateMachine.IDLE
        _activeCallerNumber.value = ""
        _activeCallerName.value = ""
    }
}

/**
 * Singleton State Machine instance for MAX Call Receptionist module.
 */
object MaxReceptionistStateMachine {
    private val transitionManager = CallReceptionistTransitionManager()

    val currentState: StateFlow<CallReceptionistStateMachine> = transitionManager.currentState
    val activeCallerNumber: StateFlow<String> = transitionManager.activeCallerNumber
    val activeCallerName: StateFlow<String> = transitionManager.activeCallerName
    val stateHistory: StateFlow<List<StateTransitionLog>> = transitionManager.stateHistory

    fun startSession(phoneNumber: String, callerName: String) =
        transitionManager.startSession(phoneNumber, callerName)

    fun transitionTo(newState: CallReceptionistStateMachine, reason: String, timeoutSeconds: Int = 8): Boolean =
        transitionManager.transitionTo(newState, reason, timeoutSeconds)

    fun triggerHandoverToBoss(reason: String = "User requested handover") =
        transitionManager.triggerKillSwitch(reason)

    fun resetToIdle() = transitionManager.resetToIdle()
}

