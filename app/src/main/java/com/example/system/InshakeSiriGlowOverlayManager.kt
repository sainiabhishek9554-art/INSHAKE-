package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.system.max.sensory.MaxHapticSynthesisEngine
import com.example.ui.components.InshakeSiriGlowBorder
import com.example.ui.components.OrbVisualState
import com.example.ui.theme.InshakeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * InshakeSiriGlowOverlayManager:
 * Singleton orchestrator for displaying the full-screen Siri-style animated border glow
 * across the lock screen, over other applications, and during in-app voice sessions.
 *
 * Guaranteed Touch-Through:
 * Uses WindowManager with TYPE_APPLICATION_OVERLAY and flags
 * (FLAG_NOT_TOUCHABLE or FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_NO_LIMITS or FLAG_LAYOUT_IN_SCREEN or FLAG_SHOW_WHEN_LOCKED).
 * Zero interference with user taps, keyboard entry, or lock-screen biometric gestures.
 */
object InshakeSiriGlowOverlayManager {

    private const val TAG = "InshakeSiriGlow"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val managerScope = CoroutineScope(Dispatchers.Main + Job())

    private var windowManager: WindowManager? = null
    private var overlayComposeView: ComposeView? = null
    private var lifecycleOwner: ServiceLifecycleOwner? = null

    // Glow Feature Settings
    private val _isGlowEnabled = MutableStateFlow(true)
    val isGlowEnabled: StateFlow<Boolean> = _isGlowEnabled.asStateFlow()

    private val _currentConfig = MutableStateFlow(SiriGlowConfig.DEFAULT)
    val currentConfig: StateFlow<SiriGlowConfig> = _currentConfig.asStateFlow()

    // Real-Time Active State
    private val _activeVisualState = MutableStateFlow(OrbVisualState.IDLE)
    val activeVisualState: StateFlow<OrbVisualState> = _activeVisualState.asStateFlow()

    private val _activeAudioRms = MutableStateFlow(0f)
    val activeAudioRms: StateFlow<Float> = _activeAudioRms.asStateFlow()

    private val _isPreviewActive = MutableStateFlow(false)
    val isPreviewActive: StateFlow<Boolean> = _isPreviewActive.asStateFlow()

    private var previewDismissJob: Job? = null
    private var lastState = OrbVisualState.IDLE

    /**
     * Checks if the user has granted SYSTEM_ALERT_WINDOW (Draw Over Other Apps).
     */
    fun hasOverlayPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    /**
     * Opens Android System Settings to grant Draw Over Other Apps permission.
     */
    fun openOverlayPermissionSettings(context: Context) {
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
            Log.e(TAG, "Failed to open overlay permission settings", e)
        }
    }

    fun setGlowEnabled(enabled: Boolean) {
        _isGlowEnabled.value = enabled
        if (!enabled) {
            hideOverlayInternal()
        }
    }

    fun updateConfig(config: SiriGlowConfig) {
        _currentConfig.value = config
    }

    /**
     * Updates the active visual state of the glow border with tactile feedback.
     */
    fun updateState(context: Context, state: OrbVisualState, audioRms: Float = 0f) {
        _activeAudioRms.value = audioRms
        if (!_isGlowEnabled.value) {
            hideOverlayInternal()
            return
        }

        if (_isPreviewActive.value) {
            // Keep preview state until dismissed
            return
        }

        val previousState = _activeVisualState.value
        _activeVisualState.value = state

        if (state != OrbVisualState.IDLE && state != OrbVisualState.CLOSING) {
            if (previousState == OrbVisualState.IDLE) {
                // Tactile feedback on glow awakening
                try {
                    MaxHapticSynthesisEngine.getInstance(context)
                        .triggerPattern(MaxHapticSynthesisEngine.HapticPattern.CYBER_TICK)
                } catch (_: Exception) {}
            }
            showOverlay(context)
        } else {
            hideOverlayInternal()
        }
    }

    /**
     * Triggers a temporary debug preview of the glow effect on screen (e.g. for testing).
     */
    fun triggerDebugPreview(
        context: Context,
        durationMs: Long = 5000L,
        previewState: OrbVisualState = OrbVisualState.LISTENING
    ) {
        previewDismissJob?.cancel()
        _isPreviewActive.value = true
        _activeVisualState.value = previewState
        _activeAudioRms.value = 4.5f

        try {
            MaxHapticSynthesisEngine.getInstance(context)
                .triggerPattern(MaxHapticSynthesisEngine.HapticPattern.CYBER_TICK)
        } catch (_: Exception) {}

        showOverlay(context)

        previewDismissJob = managerScope.launch {
            kotlinx.coroutines.delay(durationMs)
            _isPreviewActive.value = false
            _activeVisualState.value = OrbVisualState.IDLE
            hideOverlayInternal()
        }
    }

    /**
     * Cancels any running preview immediately.
     */
    fun stopDebugPreview() {
        previewDismissJob?.cancel()
        _isPreviewActive.value = false
        _activeVisualState.value = OrbVisualState.IDLE
        hideOverlayInternal()
    }

    private fun showOverlay(context: Context) {
        if (!hasOverlayPermission(context)) {
            Log.w(TAG, "Cannot show Siri glow overlay: SYSTEM_ALERT_WINDOW permission missing")
            return
        }

        InshakeAmbientHardwareAdapter.getInstance(context).startSensors()

        mainHandler.post {
            try {
                if (windowManager == null) {
                    windowManager = context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                }

                if (overlayComposeView == null) {
                    val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    } else {
                        @Suppress("DEPRECATION")
                        WindowManager.LayoutParams.TYPE_PHONE
                    }

                    // Window parameters engineered for full touch pass-through & lock screen visibility
                    @Suppress("DEPRECATION")
                    val layoutParams = WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        layoutType,
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                        PixelFormat.TRANSLUCENT
                    ).apply {
                        gravity = Gravity.FILL
                        flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    }

                    val owner = ServiceLifecycleOwner().apply { start() }
                    lifecycleOwner = owner

                    val composeView = ComposeView(context.applicationContext).apply {
                        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
                        setViewTreeLifecycleOwner(owner)
                        setViewTreeSavedStateRegistryOwner(owner)
                        setViewTreeViewModelStoreOwner(owner)

                        setContent {
                            InshakeTheme {
                                val state by _activeVisualState.collectAsState()
                                val config by _currentConfig.collectAsState()
                                val rms by _activeAudioRms.collectAsState()

                                InshakeSiriGlowBorder(
                                    visualState = state,
                                    config = config,
                                    audioRmsLevel = rms
                                )
                            }
                        }
                    }

                    overlayComposeView = composeView
                    windowManager?.addView(composeView, layoutParams)
                    Log.i(TAG, "Siri Glow Overlay attached successfully to WindowManager")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to attach Siri glow overlay window", e)
            }
        }
    }

    private fun hideOverlayInternal() {
        mainHandler.post {
            try {
                overlayComposeView?.let { view ->
                    if (view.isAttachedToWindow) {
                        try {
                            windowManager?.removeView(view)
                        } catch (_: Exception) {
                            windowManager?.removeViewImmediate(view)
                        }
                        Log.i(TAG, "Siri Glow Overlay detached from WindowManager")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error detaching Siri glow overlay", e)
            } finally {
                overlayComposeView = null
                lifecycleOwner?.stop()
                lifecycleOwner = null
            }
        }
    }
}
