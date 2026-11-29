package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.ui.components.OrbVisualState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PendingVoiceAction(
    val actionId: String,
    val description: String,
    val spokenPrompt: String,
    val onExecute: () -> Unit
)

object FloatingOverlayController {

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isExpanded = MutableStateFlow(false)
    val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

    private val _isFlowModeActive = MutableStateFlow(false)
    val isFlowModeActive: StateFlow<Boolean> = _isFlowModeActive.asStateFlow()

    private val _overlayTranscript = MutableStateFlow("")
    val overlayTranscript: StateFlow<String> = _overlayTranscript.asStateFlow()

    private val _overlayAiResponse = MutableStateFlow("Ready in Float Mode. Tap the glowing orb or speak hands-free with Flow Mode.")
    val overlayAiResponse: StateFlow<String> = _overlayAiResponse.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isLooking = MutableStateFlow(false)
    val isLooking: StateFlow<Boolean> = _isLooking.asStateFlow()

    private val _visualState = MutableStateFlow(OrbVisualState.IDLE)
    val visualState: StateFlow<OrbVisualState> = _visualState.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingVoiceAction?>(null)
    val pendingAction: StateFlow<PendingVoiceAction?> = _pendingAction.asStateFlow()

    private val _feedbackToast = MutableStateFlow<String?>(null)
    val feedbackToast: StateFlow<String?> = _feedbackToast.asStateFlow()

    fun setFeedbackToast(message: String?) {
        _feedbackToast.value = message
    }

    fun updateServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setExpanded(expanded: Boolean) {
        _isExpanded.value = expanded
    }

    fun setFlowMode(active: Boolean) {
        _isFlowModeActive.value = active
    }

    fun setTranscript(text: String) {
        _overlayTranscript.value = text
    }

    fun setAiResponse(text: String) {
        _overlayAiResponse.value = text
    }

    fun setListening(listening: Boolean) {
        _isListening.value = listening
        updateVisualState()
    }

    fun setSpeaking(speaking: Boolean) {
        _isSpeaking.value = speaking
        updateVisualState()
    }

    fun setLooking(looking: Boolean) {
        _isLooking.value = looking
        if (looking) {
            _visualState.value = OrbVisualState.LOOKING
        } else {
            updateVisualState()
        }
    }

    fun setProcessing(processing: Boolean) {
        if (processing) {
            _visualState.value = OrbVisualState.PROCESSING
        } else {
            updateVisualState()
        }
    }

    fun setVisualState(state: OrbVisualState) {
        _visualState.value = state
    }

    fun setPendingAction(action: PendingVoiceAction?) {
        _pendingAction.value = action
    }

    private fun updateVisualState() {
        _visualState.value = when {
            _isLooking.value -> OrbVisualState.LOOKING
            _isSpeaking.value -> OrbVisualState.SPEAKING
            _isListening.value -> OrbVisualState.LISTENING
            else -> OrbVisualState.IDLE
        }
    }

    fun isOverlayPermissionGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun openOverlaySettings(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun startFloatingService(context: Context) {
        try {
            val intent = Intent(context, FloatingAiService::class.java).apply {
                action = FloatingAiService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _isServiceRunning.value = false
        }
    }

    fun stopFloatingService(context: Context) {
        try {
            val intent = Intent(context, FloatingAiService::class.java).apply {
                action = FloatingAiService.ACTION_STOP
            }
            context.startService(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        _isServiceRunning.value = false
    }
}
