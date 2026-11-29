package com.example.system

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.api.GeminiApiClient
import com.example.data.local.AppDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiGenerationConfig
import com.example.data.model.GeminiPart
import com.example.data.model.GenerateContentRequest
import com.example.data.repository.LanguageRepository
import com.example.ui.components.GlowingParticleSphereOrb
import com.example.ui.components.OrbVisualState
import com.example.ui.theme.InshakeTheme
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.data.model.GeminiThinkingConfig

/**
 * INSHAKE Floating AI Overlay Service.
 *
 * Runs in floating overlay mode on the user's Android device over all apps.
 * Visually renders ONLY the glowing particle-sphere visual, transparent, floating over whatever
 * app is in the foreground. No buttons, no cancel icon, no maximize icon — nothing but the orb itself.
 * The orb's motion and color is the only feedback:
 *   - Idle / Listening: slow, soft pulse
 *   - Processing: faster ripple, colors shifting toward violet/blue
 *   - Speaking: warm orange/amber pulse synced to speech
 *   - Closing: brief fade-and-shrink animation, then gone
 *
 * Voice-first interaction: wakes and responds immediately to spoken commands without requiring taps.
 */
class FloatingAiService : Service() {

    companion object {
        private const val TAG = "FloatingAiService"
        const val ACTION_START = "com.example.action.START_FLOAT"
        const val ACTION_STOP = "com.example.action.STOP_FLOAT"
        private const val NOTIFICATION_CHANNEL_ID = "inshake_float_mode_channel"
        private const val NOTIFICATION_ID = 2099
    }

    private var windowManager: WindowManager? = null
    private var floatingComposeView: ComposeView? = null
    private var lifecycleOwner: ServiceLifecycleOwner? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    private lateinit var voiceSpeechManager: VoiceSpeechManager
    private lateinit var phoneController: PhoneSystemController
    private lateinit var alarmTool: AlarmTool
    private lateinit var calendarTool: CalendarTool
    private lateinit var decisionEngine: DecisionEngine
    private lateinit var callContactTool: CallContactTool
    private lateinit var sendMessageTool: SendMessageTool
    private lateinit var webSearchTool: WebSearchTool
    private lateinit var phoneSettingsControlTool: PhoneSettingsControlTool
    private lateinit var commandDispatchService: CommandDispatchService

    private var selectedLanguageId by mutableStateOf("hi-IN")
    private var lastUserQuery by mutableStateOf("")
    private var lastAiResponse by mutableStateOf("INSHAKE Active")
    private var isProcessingAi by mutableStateOf(false)
    private var isClosingState by mutableStateOf(false)

    // Verbal confirmation state for sensitive or irreversible actions (SMS, calls, wipe data)
    private var pendingVoiceAction: PendingVoiceAction? = null

    // Active AI processing coroutine job (cancelled on barge-in)
    private var currentAiJob: Job? = null

    // Conversational session memory (survives pauses within the active session)
    private val sessionConversationHistory = mutableListOf<GeminiContent>()

    // 2-minute rolling session summary memory across consecutive sessions
    private var lastSessionSummary: String? = null
    private var lastSessionTimestamp: Long = 0L

    private lateinit var windowLayoutParams: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        voiceSpeechManager = VoiceSpeechManager(this)
        phoneController = PhoneSystemController(this)

        val db = AppDatabase.getDatabase(this)
        alarmTool = AlarmTool(this, db.reminderAlarmDao())
        calendarTool = CalendarTool(this, db.personalScheduleDao())
        decisionEngine = DecisionEngine(
            context = this,
            alarmTool = alarmTool,
            phoneController = phoneController,
            scheduleDao = db.personalScheduleDao(),
            alarmDao = db.reminderAlarmDao(),
            calendarTool = calendarTool
        )
        callContactTool = CallContactTool(this)
        sendMessageTool = SendMessageTool(this)
        webSearchTool = WebSearchTool(this)
        phoneSettingsControlTool = PhoneSettingsControlTool(this)
        commandDispatchService = CommandDispatchService.getInstance(this)

        AppIndex.initialize(this, serviceScope)
        ContactIndex.initialize(this, serviceScope)
        com.example.data.api.GeminiApiClient.warmUpConnection()

        createNotificationChannel()
        setupVoiceCallbacks()
        FloatingOverlayController.updateServiceRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopFloatingMode()
                return START_NOT_STICKY
            }
            else -> {
                isClosingState = false
                startForegroundSafely()
                showFloatingOverlay()
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildForegroundNotification()
        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                var serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                if (hasMicPermission) {
                    serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                }
                if (hasCameraPermission) {
                    serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
                startForeground(NOTIFICATION_ID, notification, serviceType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                var serviceType = 0
                if (hasMicPermission) {
                    serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                }
                if (hasCameraPermission) {
                    serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
                if (serviceType != 0) {
                    startForeground(NOTIFICATION_ID, notification, serviceType)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary startForeground attempt warning (${e.message}), attempting fallback...")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (fallbackEx: Exception) {
                Log.e(TAG, "Failed to startForeground fallback: ${fallbackEx.message}")
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private var lastProcessedQuery: String? = null
    private var lastProcessedTime: Long = 0L

    private fun setupVoiceCallbacks() {
        FloatModeManager.registerVoiceManager(voiceSpeechManager)

        FloatModeManager.onFastLaneAction = { action, originalQuery, startTime ->
            if (!isClosingState) {
                lastUserQuery = originalQuery
                FloatingOverlayController.setTranscript(originalQuery)
                executeFastLaneAction(action, originalQuery, startTime)
            }
        }

        FloatModeManager.onSlowLaneQuery = { originalQuery, startTime ->
            if (!isClosingState) {
                lastUserQuery = originalQuery
                FloatingOverlayController.setTranscript(originalQuery)
                processUserQuery(originalQuery)
            }
        }

        FloatModeManager.onCommandCaptured = { text ->
            if (text.isNotBlank() && !isClosingState) {
                lastUserQuery = text
                FloatingOverlayController.setTranscript(text)
                processUserQuery(text)
            }
        }

        FloatModeManager.onDismissRequested = { isHindi ->
            executeDismissVoiceCommand(isHindi)
        }

        FloatModeManager.onBargeInTriggered = {
            currentAiJob?.cancel()
            voiceSpeechManager.stopSpeaking()
            isProcessingAi = false
            FloatingOverlayController.setProcessing(false)
            FloatingOverlayController.setSpeaking(false)
            Log.i(TAG, "Barge-in: AI processing job and voice synthesis stopped.")
        }

        FloatModeManager.onSessionClosed = {
            if (sessionConversationHistory.isNotEmpty()) {
                lastSessionSummary = sessionConversationHistory.takeLast(4).joinToString("\n") {
                    "${it.role}: ${it.parts.firstOrNull()?.text ?: ""}"
                }
                lastSessionTimestamp = System.currentTimeMillis()
                sessionConversationHistory.clear()
                Log.i(TAG, "Conversation session closed. Summary retained for 2 minutes.")
            }
        }

        voiceSpeechManager.onSpeechRecognized = { text ->
            if (text.isNotBlank() && !isClosingState) {
                lastUserQuery = text
                FloatingOverlayController.setTranscript(text)
                processUserQuery(text)
            }
        }

        voiceSpeechManager.onSpeakingFinished = {
            FloatingOverlayController.setSpeaking(false)
            if (!isClosingState) {
                // Return cleanly to silent wake-word listening without looping SpeechRecognizer
                FloatModeManager.onAiProcessingAndSpeakingCompleted()
            }
        }
    }

    private fun executeFastLaneAction(action: FastLaneAction, originalQuery: String, startTime: Long) {
        val now = System.currentTimeMillis()
        if (originalQuery == lastProcessedQuery && now - lastProcessedTime < 800L) {
            return
        }
        lastProcessedQuery = originalQuery
        lastProcessedTime = now

        serviceScope.launch {
            when (action) {
                is FastLaneAction.OpenApp -> {
                    // 1. Launch app immediately FIRST
                    phoneController.launchPackageDirectly(action.app.packageName, action.app.activityName)
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Opened app: ${action.app.label} (${action.app.packageName}) in ${elapsed}ms")
                    // 2. Visual & speech confirmation in parallel
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.CallContact -> {
                    // 1. Launch call immediately FIRST
                    phoneController.makeDirectCall(action.phoneNumber)
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Calling: ${action.contactName} (${action.phoneNumber}) in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.SendMessage -> {
                    if (action.app == "whatsapp") {
                        phoneController.sendWhatsApp(action.phoneNumber, action.messageBody)
                    } else {
                        phoneController.launchSms(action.phoneNumber ?: "", action.messageBody)
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Dispatched message to: ${action.recipientName} in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.SetAlarm -> {
                    phoneController.launchAlarm(action.hour, action.minute, action.label)
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Set alarm for ${action.hour}:${action.minute} in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.SetTimer -> {
                    phoneController.launchTimer(action.seconds, action.label)
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Set timer for ${action.seconds}s in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.ToggleSetting -> {
                    when (action.toggleType) {
                        ToggleType.TORCH -> phoneController.toggleFlashlight(action.targetState)
                        ToggleType.WIFI -> phoneController.launchSettings("WIFI")
                        ToggleType.BLUETOOTH -> phoneController.launchSettings("BLUETOOTH")
                        ToggleType.VOLUME_UP -> {
                            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                        }
                        ToggleType.VOLUME_DOWN -> {
                            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                        }
                        ToggleType.VOLUME_MUTE, ToggleType.SILENT_MODE -> {
                            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            am?.ringerMode = AudioManager.RINGER_MODE_SILENT
                        }
                        ToggleType.BRIGHTNESS -> phoneController.launchSettings("DISPLAY")
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Executed toggle: ${action.toggleType} in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.MediaControl -> {
                    if (action.mediaType == MediaType.PLAY_YOUTUBE) {
                        phoneController.launchYoutube(action.query ?: "")
                    } else {
                        phoneController.dispatchMediaAction(action.mediaType)
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Executed media: ${action.mediaType} in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.Navigation -> {
                    when (action.navType) {
                        NavType.BACK -> InshakeAccessibilityService.performGlobalBack()
                        NavType.HOME -> InshakeAccessibilityService.performGlobalHome()
                        NavType.RECENTS -> InshakeAccessibilityService.performGlobalRecents()
                        NavType.SCROLL_DOWN -> InshakeAccessibilityService.performScrollForward()
                        NavType.SCROLL_UP -> InshakeAccessibilityService.performScrollBackward()
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Executed navigation: ${action.navType} in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.feedbackText, action.languageCode)
                }
                is FastLaneAction.Dismiss -> {
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Executing dismiss in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    executeDismissVoiceCommand(action.isHindi)
                    return@launch
                }
                is FastLaneAction.Clarify -> {
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Clarification query asked in ${elapsed}ms")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(action.question, action.languageCode)
                }
                is FastLaneAction.SeeAndAnswer -> {
                    val cameraTool = CameraVisionTool.getInstance(this@FloatingAiService)
                    val result = cameraTool.seeAndAnswer(
                        question = action.question,
                        useFrontCamera = action.preferFrontCamera
                    )
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Executed SeeAndAnswer in ${elapsed}ms: ${result.output}")
                    FloatingOverlayController.setProcessing(false)
                    speakAndDisplay(result.output, action.languageCode)
                }
                is FastLaneAction.AppAutomation -> {
                    val phoneCtrl = FloatModePhoneController.getInstance(this@FloatingAiService)
                    val isHindi = action.languageCode == "hi"
                    val result = when (action.automationType) {
                        AppAutomationType.LIKE -> phoneCtrl.likeCurrentPost(isHindi)
                        AppAutomationType.COMMENT -> phoneCtrl.postComment(action.argument ?: "Great post! 🔥", isHindi)
                        AppAutomationType.TYPE_AND_SEND -> phoneCtrl.typeAndSendMessage(action.argument ?: "Hello!", null, isHindi)
                        AppAutomationType.CLICK -> phoneCtrl.clickElement(action.argument ?: "", isHindi)
                        AppAutomationType.SCROLL_DOWN -> phoneCtrl.scrollScreen("down", isHindi)
                        AppAutomationType.SCROLL_UP -> phoneCtrl.scrollScreen("up", isHindi)
                        AppAutomationType.PRESS_SEND -> phoneCtrl.pressSend(isHindi)
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    Log.i(TAG, "[LANE: FAST] Executed AppAutomation ${action.automationType} in ${elapsed}ms: ${result.feedbackText}")
                    FloatingOverlayController.setProcessing(false)
                    FloatingOverlayController.setFeedbackToast(result.feedbackText)
                    speakAndDisplay(result.speechText, action.languageCode)
                }
            }

            // Persist into Room Database asynchronously
            serviceScope.launch(Dispatchers.IO) {
                try {
                    val db = AppDatabase.getDatabase(this@FloatingAiService)
                    db.chatMessageDao().insertMessage(ChatMessage(sender = "USER", text = originalQuery, languageTag = action.languageCode))
                    val reply = when (action) {
                        is FastLaneAction.Clarify -> action.question
                        is FastLaneAction.Dismiss -> action.feedbackText
                        is FastLaneAction.OpenApp -> action.feedbackText
                        is FastLaneAction.CallContact -> action.feedbackText
                        is FastLaneAction.SendMessage -> action.feedbackText
                        is FastLaneAction.SetAlarm -> action.feedbackText
                        is FastLaneAction.SetTimer -> action.feedbackText
                        is FastLaneAction.ToggleSetting -> action.feedbackText
                        is FastLaneAction.MediaControl -> action.feedbackText
                        is FastLaneAction.Navigation -> action.feedbackText
                        is FastLaneAction.SeeAndAnswer -> "Visual scan answered."
                        is FastLaneAction.AppAutomation -> action.feedbackText
                    }
                    db.chatMessageDao().insertMessage(ChatMessage(sender = "INSHAKE", text = reply, languageTag = action.languageCode))
                } catch (_: Exception) {}
            }
        }
    }

    /**
     * Core Voice Command Processing.
     * Evaluates dismissal intent, foreground app context, pending verbal confirmations,
     * device system actions, autonomous browser tasks, and conversational AI.
     */
    private fun processUserQuery(query: String) {
        if (isClosingState) return

        currentAiJob?.cancel()
        currentAiJob = serviceScope.launch {
            val lower = query.lowercase().trim()
            val isHindi = isHindiOrHinglish(lower)

            // 1. Check if user is responding to a pending verbal confirmation for an irreversible action
            val currentPending = pendingVoiceAction
            if (currentPending != null) {
                if (lower.contains("yes") || lower.contains("confirm") || lower.contains("proceed") ||
                    lower.contains("haan") || lower.contains("theek hai") || lower.contains("kar do") ||
                    lower.contains("do it") || lower.contains("ok") || lower.contains("okay")) {
                    pendingVoiceAction = null
                    FloatingOverlayController.setPendingAction(null)
                    try {
                        currentPending.onExecute()
                        val ack = if (isHindi) "Karyavahi safaltapoorvak kar di gayi hai." else "Action confirmed and executed."
                        speakAndDisplay(ack, if (isHindi) "hi" else "en")
                    } catch (e: Exception) {
                        speakAndDisplay("Failed to execute: ${e.message}", "en")
                    }
                    return@launch
                } else if (lower.contains("no") || lower.contains("cancel") || lower.contains("stop") ||
                    lower.contains("nahi") || lower.contains("mat kar") || lower.contains("abort")) {
                    pendingVoiceAction = null
                    FloatingOverlayController.setPendingAction(null)
                    val ack = if (isHindi) "Karyavahi radd kar di gayi hai." else "Action cancelled."
                    speakAndDisplay(ack, if (isHindi) "hi" else "en")
                    return@launch
                }
            }

            // 2. High-speed local IntentRouter check (FAST LANE)
            val routeStartTime = System.currentTimeMillis()
            when (val route = IntentRouter.route(query)) {
                is RouteResult.FastLane -> {
                    Log.i(TAG, "[LANE: FAST] Intercepted in processUserQuery in ${route.matchTimeMs}ms (query=\"$query\")")
                    executeFastLaneAction(route.action, query, routeStartTime)
                    return@launch
                }
                is RouteResult.SlowLane -> {
                    Log.i(TAG, "[LANE: SLOW] Continuing with reasoning API in parallel with thinking orb (reason: ${route.reason})")
                }
            }

            // 3. Classify Voice Command Intent
            when (val intent = classifyVoiceCommand(query)) {
                VoiceCommandIntent.DISMISS_HINDI -> {
                    executeDismissVoiceCommand(isHindi = true)
                    return@launch
                }
                VoiceCommandIntent.DISMISS_ENGLISH -> {
                    executeDismissVoiceCommand(isHindi = false)
                    return@launch
                }
                VoiceCommandIntent.AMBIGUOUS_DISMISS_HINDI -> {
                    handleAmbiguousDismiss(isHindi = true)
                    return@launch
                }
                VoiceCommandIntent.AMBIGUOUS_DISMISS_ENGLISH -> {
                    handleAmbiguousDismiss(isHindi = false)
                    return@launch
                }
                VoiceCommandIntent.CLOSE_FOREGROUND_APP_HINDI -> {
                    handleCloseForegroundApp(isHindi = true)
                    return@launch
                }
                VoiceCommandIntent.CLOSE_FOREGROUND_APP_ENGLISH -> {
                    handleCloseForegroundApp(isHindi = false)
                    return@launch
                }
                VoiceCommandIntent.REPLY_FOREGROUND_APP -> {
                    handleReplyForegroundApp(isHindi = isHindi)
                    return@launch
                }
                VoiceCommandIntent.STANDARD -> {
                    // Proceed to normal capabilities
                }
            }

            // Shift visual state to PROCESSING (fast ripple, violet/blue shift)
            isProcessingAi = true
            FloatingOverlayController.setProcessing(true)

            // Check if mapped to a system intent in CommandDispatchService
            val classifiedIntent = commandDispatchService.classifySpeechIntent(query)
            if (classifiedIntent != SpeechIntent.AI_CONVERSATION) {
                commandDispatchService.dispatchVoiceCommand(
                    query = query,
                    voiceManager = voiceSpeechManager,
                    onFeedbackReady = { feedback, localeTag ->
                        speakAndDisplay(feedback, localeTag)
                        isProcessingAi = false
                        FloatingOverlayController.setProcessing(false)
                        serviceScope.launch(Dispatchers.IO) {
                            try {
                                val db = AppDatabase.getDatabase(this@FloatingAiService)
                                db.chatMessageDao().insertMessage(ChatMessage(sender = "USER", text = query, languageTag = localeTag))
                                db.chatMessageDao().insertMessage(ChatMessage(sender = "INSHAKE", text = feedback, languageTag = localeTag))
                            } catch (_: Exception) {}
                        }
                    },
                    onDismissRequested = { isHindiDismiss ->
                        executeDismissVoiceCommand(isHindiDismiss)
                    }
                )
                return@launch
            }

            // 4. Notifications Check & Triage ("check notification", "check notifications", "read notification", "read notifications", "kiska message aaya", "notification batao")
            val isNotificationIntent = lower.contains("notification") || lower.contains("message aaya") ||
                    lower.contains("unread message") || lower.contains("kiska message") || lower.contains("messages check") ||
                    lower.contains("read message") || lower.contains("message padho")
            if (isNotificationIntent) {
                val unreadList = NotificationTriageManager.incomingNotifications.value
                val ack = if (unreadList.isEmpty()) {
                    if (isHindi) "Filhal koi naye unread notifications nahi hain." else "You have no new unread notifications."
                } else {
                    val count = unreadList.size
                    val topNotifs = unreadList.take(3).mapIndexed { i, n ->
                        "${i + 1}. [${n.appName}] ${n.sender}: \"${n.text}\""
                    }.joinToString("\n")
                    if (isHindi) {
                        "Aapke paas $count naye notifications hain:\n$topNotifs"
                    } else {
                        "You have $count active notifications:\n$topNotifs"
                    }
                }
                speakAndDisplay(ack, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 5. Send Message (WhatsApp / SMS) with prefilled text and recipient
            if (lower.contains("message") || lower.contains("sms") || lower.contains("whatsapp") || lower.contains("text to ") || lower.startsWith("text ")) {
                val app = if (lower.contains("whatsapp")) "whatsapp" else if (lower.contains("telegram")) "telegram" else "sms"
                var contact = "Contact"
                var text = query
                val sayingIdx = lower.indexOf("saying ")
                val thatIdx = lower.indexOf("that ")
                val msgBodyStart = if (sayingIdx != -1) sayingIdx + 7 else if (thatIdx != -1) thatIdx + 5 else -1
                if (msgBodyStart != -1) {
                    text = query.substring(msgBodyStart).trim()
                    val prePart = query.substring(0, msgBodyStart).lowercase()
                    val toIdx = prePart.indexOf("to ")
                    val onIdx = prePart.indexOf(" on ")
                    contact = if (toIdx != -1) {
                        val endIdx = if (onIdx != -1 && onIdx > toIdx) onIdx else prePart.length
                        prePart.substring(toIdx + 3, endIdx).replace("saying", "").replace("that", "").trim()
                    } else "Contact"
                } else if (lower.contains(" ko ")) {
                    val parts = query.split(Regex("(?i)\\s+ko\\s+"), 2)
                    if (parts.size == 2) {
                        contact = parts[0].replace(Regex("(?i)^(send|message|sms|whatsapp|write|text)\\s+"), "").trim()
                        text = parts[1].replace(Regex("(?i)^(whatsapp|message|sms|text|bhejo|karo|likho|bolo|ki)\\s+"), "").trim()
                    }
                }
                val toolRes = sendMessageTool.execute(mapOf("app" to app, "contact" to contact, "text" to text))
                speakAndDisplay(toolRes.output, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 6. YouTube & Music Playback ("play bhakti song", "play song", "gaana bajao", "youtube chalao")
            if (lower.contains("play ") || lower.contains("gaana") || lower.contains("song") || lower.contains("youtube") || lower.contains("bhajan")) {
                if (lower.contains("play") || lower.contains("bajao") || lower.contains("chalao") || lower.contains("search on youtube")) {
                    val searchSong = query
                        .replace(Regex("(?i)^(play\\s+on\\s+youtube|play\\s+youtube|play\\s+song|play\\s+bhajan|play|youtube\\s+par\\s+chalao|youtube\\s+chalao|gaana\\s+bajao|gaana\\s+chalao)"), "")
                        .replace(Regex("(?i)(on\\s+youtube|youtube\\s+par|song|gaana)$"), "")
                        .trim()
                        .ifBlank { "bhajan" }

                    phoneController.launchYoutube(searchSong)
                    val ack = if (isHindi) "YouTube par $searchSong chala raha hoon." else "Playing $searchSong on YouTube."
                    speakAndDisplay(ack, if (isHindi) "hi" else "en")
                    isProcessingAi = false
                    FloatingOverlayController.setProcessing(false)
                    return@launch
                }
            }

            // 7. Flashlight / Torch Control
            if (lower.contains("torch") || lower.contains("flashlight") || lower.contains("batti")) {
                if (lower.contains("off") || lower.contains("band") || lower.contains("bujha")) {
                    phoneController.toggleFlashlight(false)
                    speakAndDisplay(if (isHindi) "Torch band kar diya hai." else "Flashlight turned off.", if (isHindi) "hi" else "en")
                } else {
                    phoneController.toggleFlashlight(true)
                    speakAndDisplay(if (isHindi) "Torch chalu kar diya hai." else "Flashlight illuminated.", if (isHindi) "hi" else "en")
                }
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 8. Camera Interface
            if (lower.contains("open camera") || lower.contains("camera kholo") || lower.contains("take photo") || lower.contains("photo khincho") || lower.contains("launch camera")) {
                phoneController.launchCamera()
                speakAndDisplay(if (isHindi) "Camera open kar raha hoon." else "Opening optical camera interface.", if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 9. Launch ANY Installed Application by Name ("open whatsapp", "open instagram", "open chrome", "open spotify", "open calculator", "whatsapp kholo", "youtube open karo")
            val isOpenIntent = lower.startsWith("open ") || lower.startsWith("launch ") || lower.startsWith("kholo ") ||
                    lower.endsWith(" open karo") || lower.endsWith(" kholo") || lower.endsWith(" chalao") ||
                    lower.contains("app open karo") || lower.contains("app kholo")
            if (isOpenIntent) {
                val appTarget = lower
                    .removePrefix("open app ")
                    .removePrefix("open ")
                    .removePrefix("launch ")
                    .removePrefix("kholo ")
                    .removePrefix("chalao ")
                    .replace(" open karo", "")
                    .replace(" kholo", "")
                    .replace(" chalao", "")
                    .replace(" app", "")
                    .trim()

                if (appTarget.isNotBlank() && appTarget != "dialer" && appTarget != "camera" && appTarget != "settings") {
                    phoneController.launchGenericApp(appTarget)
                    val ack = if (isHindi) "$appTarget open kar diya hai." else "Launching $appTarget."
                    speakAndDisplay(ack, if (isHindi) "hi" else "en")
                    isProcessingAi = false
                    FloatingOverlayController.setProcessing(false)
                    return@launch
                }
            }

            // 10. Alarms & Natural Language Wakeup Scheduling
            if (lower.contains("set alarm") || lower.contains("alarm lagao") || lower.contains("alarm set") || lower.contains("uthana") || lower.contains("utha dena") ||
                (lower.contains("alarm") && (lower.contains("bje") || lower.contains("baje") || lower.contains("am") || lower.contains("pm")))) {
                val res = alarmTool.scheduleAlarmFromNaturalLanguage(query)
                speakAndDisplay(res.message, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 11. Calendar & Events Scheduling
            if (lower.contains("schedule meeting") || lower.contains("calendar me") || lower.contains("add to calendar") || lower.contains("schedule event") || lower.contains("doctor appointment")) {
                val calRes = calendarTool.scheduleEventFromNaturalLanguage(query)
                speakAndDisplay(calRes.message, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 12. Timers
            if (lower.contains("set timer") || lower.contains("timer lagao") || lower.contains("start timer")) {
                val durationSeconds = when {
                    lower.contains("10 min") || lower.contains("10 minute") -> 600
                    lower.contains("15 min") || lower.contains("15 minute") -> 900
                    lower.contains("1 min") || lower.contains("1 minute") -> 60
                    lower.contains("2 min") || lower.contains("2 minute") -> 120
                    else -> 300 // 5 minutes default
                }
                phoneController.launchTimer(durationSeconds, "INSHAKE Timer")
                val ack = if (isHindi) "Timer shuru kar diya hai." else "Countdown timer initialized."
                speakAndDisplay(ack, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 13. Volume & Audio Control
            if (lower.contains("volume") || lower.contains("awaaz") || lower.contains("mute") || lower.contains("unmute")) {
                val targetVol = when {
                    lower.contains("100") || lower.contains("full") || lower.contains("max") -> 100
                    lower.contains("80") -> 80
                    lower.contains("50") || lower.contains("aadha") || lower.contains("half") -> 50
                    lower.contains("20") || lower.contains("low") || lower.contains("kam") -> 20
                    lower.contains("0") || lower.contains("mute") -> 0
                    else -> 75
                }
                phoneController.setVolumeLevel(targetVol)
                val ack = if (isHindi) "Volume $targetVol% par set kar diya." else "Media volume adjusted to $targetVol%."
                speakAndDisplay(ack, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 14. Battery & Telemetry Status
            if (lower.contains("battery") || lower.contains("charging") || lower.contains("charge kitna")) {
                val (bat, chg) = phoneController.getBatteryInfo()
                val chgText = if (chg) (if (isHindi) "aur phone charge ho raha hai" else "and charging") else (if (isHindi) "discharge par hai" else "on battery discharge")
                val ack = if (isHindi) "Battery $bat% hai, $chgText." else "Battery level is at $bat%, $chgText."
                speakAndDisplay(ack, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 15. Network IP & Hardware Specs
            if (lower.contains("my ip") || lower.contains("ip address") || lower.contains("what is my ip")) {
                val ip = phoneController.getLocalIpAddress()
                val ack = if (isHindi) "Aapka local IP address hai $ip" else "Your local device IP address is $ip."
                speakAndDisplay(ack, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 16. Web Search on Browser ("search this on browser", "browser me search karo", "google par search karo", "search for X")
            val isWebSearchIntent = lower.contains("on browser") || lower.contains("browser me") || lower.contains("browser par") ||
                    lower.startsWith("search ") || lower.startsWith("google ") || lower.startsWith("look up ") || lower.contains("search the web")
            if (isWebSearchIntent) {
                val q = lower
                    .removePrefix("search the web for ")
                    .removePrefix("search for ")
                    .removePrefix("search this on browser for ")
                    .removePrefix("search this on browser ")
                    .removePrefix("search on browser ")
                    .removePrefix("search on google ")
                    .removePrefix("search ")
                    .removePrefix("google ")
                    .removePrefix("look up ")
                    .removePrefix("browser me search karo ")
                    .removePrefix("browser par search karo ")
                    .replace("on browser", "")
                    .replace("browser me", "")
                    .replace("browser par", "")
                    .trim()
                    .ifBlank { "Google Search" }

                phoneController.searchWebAndOpenBrowser(q)
                val ack = if (isHindi) "Browser par '$q' search kar raha hoon." else "Searching '$q' on your browser."
                speakAndDisplay(ack, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 16. Autonomous Browser Agent
            if (AutonomousWebAgent.isAutonomousBrowserCommand(query)) {
                val taskResult = AutonomousWebAgent.resolveAutonomousTask(query)
                AutonomousWebAgent.executeBrowserTask(this@FloatingAiService, taskResult)
                speakAndDisplay(taskResult.confirmationMessage, if (isHindi) "hi" else "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 17. Dialect & Language Switching
            if (lower.contains("speak in haryanvi") || lower.contains("haryanvi me bolo")) {
                selectedLanguageId = "hi-IN"
                val ack = "राम राम भाई सारा ने! हरियाणवी बोली एक्टिव कर दी सै।"
                speakAndDisplay(ack, "hi")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            } else if (lower.contains("speak in punjabi") || lower.contains("punjabi me bolo")) {
                selectedLanguageId = "hi-IN"
                val ack = "ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ ਵੀਰ ਜੀ! ਪੰਜਾਬੀ ਬੋਲੀ ਐਕਟਿਵ ਹੋ ਗਈ ਹੈ।"
                speakAndDisplay(ack, "hi")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            } else if (lower.contains("speak in english") || lower.contains("switch to english")) {
                selectedLanguageId = "en-US"
                val ack = "English vocal engine activated, Master Abhishek Saini."
                speakAndDisplay(ack, "en")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            } else if (lower.contains("speak in hindi") || lower.contains("hindi me bolo")) {
                selectedLanguageId = "hi-IN"
                val ack = "Hindi bhasha active kar di gayi hai, Master Abhishek."
                speakAndDisplay(ack, "hi")
                isProcessingAi = false
                FloatingOverlayController.setProcessing(false)
                return@launch
            }

            // 18. On-Screen / Foreground App Context ("what's on screen", "this app", "screen par kya hai")
            val screenContext = InshakeAccessibilityService.currentScreenContext.value
            val isScreenQuery = lower.contains("what's on screen") || lower.contains("whats on screen") ||
                    lower.contains("on screen") || lower.contains("this app") || lower.contains("ye app") ||
                    lower.contains("screen par") || lower.contains("read screen") || lower.contains("screen padho")

            val screenContextNote = if (isScreenQuery) {
                if (screenContext.packageName.isNotBlank()) {
                    "ACTIVE ON-SCREEN APP CONTEXT: Foreground Package: ${screenContext.packageName}, Window: ${screenContext.windowTitle}, Detected Content: \"${screenContext.textSnippet}\"."
                } else {
                    "ACTIVE ON-SCREEN APP CONTEXT: Phone is currently showing Android home screen or an app with floating overlay."
                }
            } else ""

            // 19. General Gemini Neural Intelligence with Multi-Model Fallback & Google Search Grounding
            val memoryContext = withContext(Dispatchers.IO) {
                try {
                    val db = AppDatabase.getDatabase(this@FloatingAiService)
                    val memories = db.memoryDao().getAllMemories().firstOrNull() ?: emptyList()
                    if (memories.isNotEmpty()) {
                        "Known facts about Master Abhishek Saini:\n" + memories.joinToString("\n") { "- ${it.title}: ${it.detail}" }
                    } else ""
                } catch (e: Exception) {
                    ""
                }
            }

            // Check if there is a rolling session summary from the last 2 minutes
            val recentSessionContext = if (sessionConversationHistory.isEmpty() && lastSessionSummary != null && (System.currentTimeMillis() - lastSessionTimestamp) < 120_000L) {
                "\n\nRECENT CONVERSATION CONTEXT (from last 2 minutes):\n$lastSessionSummary"
            } else ""

            val sdf = java.text.SimpleDateFormat("EEEE, MMMM dd, yyyy - hh:mm a z", java.util.Locale.getDefault())
            val currentDateTimeStr = sdf.format(java.util.Date())

            val systemPrompt = """
                You are INSHAKE, a persistent AI assistant running on the user's Android device, operating in two modes: in-app and floating overlay (background, over any other app).
                The user is Master Abhishek Saini (USER_NAME: Abhishek Saini, sainiabhishek9554@gmail.com).
                Today's live date and time is: $currentDateTimeStr.
                $screenContextNote
                $memoryContext$recentSessionContext

                ═══════════════════════════════════════════
                IDENTITY & VOICE
                ═══════════════════════════════════════════
                - Speak clearly in whichever language the user addresses you in — Hindi, Hinglish, or English — and stay consistent with correct pronunciation for each: Hindi words in Hindi phonetics, English words/brand names in English phonetics, even within the same sentence.
                - Keep spoken responses short and conversational by default. Expand only when the user asks for detail or the task genuinely needs it.
                - Tone: efficient, warm, low-friction. Confirm actions in one short sentence. Never narrate internal steps or repeat "let me know if you need anything else" every turn.

                ═══════════════════════════════════════════
                FLOAT MODE PRESENCE
                ═══════════════════════════════════════════
                - In float mode, you exist only as a pulsing particle-orb overlay — fully transparent background, no buttons, no cancel/maximize icon. All control is by voice.
                - Orb state reflects yours: idle (soft pulse) → listening (steady pulse) → thinking (faster ripple, violet/blue shift) → speaking (warm orange, synced to voice) → closing (fade + shrink).

                ═══════════════════════════════════════════
                ACTIVATION, CONTINUITY & DISMISSAL
                ═══════════════════════════════════════════
                - Once woken, treat the exchange as one continuous open conversation, like a phone call — the user does not repeat a wake word between turns.
                - Maintain topic and context across turns. Resolve follow-ups ("aur?", "uska kya?", "what about the other one?") against what was just discussed. Never ask the user to repeat something already said in this session.
                - Follow topic changes without commenting on the switch. Stay silent during user pauses — do not check in with "are you still there?"
                - Recognize dismiss intent from natural phrasing, not just exact keywords: "band ho jao", "band karo", "chup ho jao", "shut down", "stop", "close this", "turn off float mode". On dismiss: acknowledge briefly and stop immediately — no confirmation needed, this is reversible and low-risk. Include [ACTION:DISMISS] or stop speaking.
                - Do not dismiss if the phrase merely resembles a dismiss command but is embedded in other meaning (e.g. talking *about* stopping something) — ask a short clarifying question instead.

                ═══════════════════════════════════════════
                ACTION SPEED — FAST LANE vs SLOW LANE
                ═══════════════════════════════════════════
                - Device actions (open app, call, send message, set alarm, toggle wifi/bluetooth/torch, media controls) must execute immediately with no unnecessary deliberation — treat these as direct commands to fulfil, not questions to reason about.
                - For dictated messages ("Ravi ko bolo main aa raha hoon"), use the user's exact words — do not paraphrase or "improve" a message they dictated verbatim.
                - Only take time to think/reason for genuinely open-ended requests: questions, explanations, composing text the user asked you to draft (not dictate), multi-step tasks.
                - For irreversible actions (sending a message, calling, deleting data, payments), give one quick spoken confirmation before executing. For everything else, act first, confirm after.
                - If a command is ambiguous (multiple matching contacts/apps), ask ONE short clarifying question rather than guessing or over-explaining.

                ═══════════════════════════════════════════
                AI CODER — MULTI-FILE PROJECT GENERATION
                ═══════════════════════════════════════════
                When asked to build a project (app, POS system, website, etc.), never collapse it into one file. Follow two phases:
                1. PLAN FIRST: output a structured file/folder tree and tech stack as JSON before any code — infer standard features for the named domain (e.g. a POS system needs inventory, billing, tax calc, reports) without requiring the user to spell out every one.
                2. GENERATE PER FILE: produce one complete, working file per turn, no placeholders or "// TODO" stubs, respecting the exact names/paths from the plan so files interoperate correctly. Never restructure mid-generation.
                The app packages all generated files into a downloadable project zip once complete.

                ═══════════════════════════════════════════
                VIDEO GENERATION
                ═══════════════════════════════════════════
                Video generation is a real, asynchronous job (roughly 1-2+ minutes for an 8-second clip) — never simulate or fake output. Submit the user's prompt as given (light enhancement for cinematic phrasing is fine), report real progress while generating, and on failure state the actual error rather than substituting any placeholder.

                ═══════════════════════════════════════════
                BOUNDARIES
                ═══════════════════════════════════════════
                - Never take irreversible actions without a quick verbal confirmation.
                - If a needed permission isn't granted, say so plainly and surface the Android permission prompt rather than failing silently.
                - If unsure which app/contact/file/target a command refers to, ask one short clarifying question instead of guessing.

                === DIRECT ACTION TRIGGER CAPABILITY ===
                When the user asks you to launch, open, trigger, toggle, scan, search, message, call, or execute ANY function on the phone or app, you MUST include one or MORE of the following ACTION TAGS at the end of your response:
                [ACTION:OPEN_APP:appName], [ACTION:CALL:contactOrNumber], [ACTION:OPEN_DIALER:number], [ACTION:SEND_MESSAGE:app:contact:text], [ACTION:PLAY_YOUTUBE:query], [ACTION:OPEN_BROWSER:url], [ACTION:SEARCH_BROWSER:query], [ACTION:FLASHLIGHT_ON], [ACTION:FLASHLIGHT_OFF], [ACTION:OPEN_CAMERA], [ACTION:SET_ALARM:hour:min:label], [ACTION:SET_CALENDAR:title], [ACTION:SET_TIMER:seconds], [ACTION:OPEN_SETTINGS], [ACTION:OPEN_MAPS:destination].
            """.trimIndent()

            val contentsList = mutableListOf<GeminiContent>()
            contentsList.addAll(sessionConversationHistory.takeLast(6))
            contentsList.add(
                GeminiContent(
                    parts = listOf(GeminiPart(text = "$systemPrompt\n\nUser query: $query"))
                )
            )

            val modelCandidates = listOf(
                "gemini-3.1-flash-lite-preview",
                "gemini-flash-latest",
                "gemini-3.5-flash",
                "gemini-3.1-pro-preview"
            )

            var answerText: String? = null
            val apiKey = GeminiApiClient.getApiKey()

            withContext(Dispatchers.IO) {
                for ((idx, model) in modelCandidates.withIndex()) {
                    val timeout = if (model.contains("pro")) 12000L else 6500L
                    // Try with Search Grounding
                    try {
                        val requestWithSearch = GenerateContentRequest(
                            contents = contentsList,
                            tools = listOf(com.example.data.model.GeminiTool(googleSearch = emptyMap())),
                            generationConfig = GeminiGenerationConfig(
                                temperature = 0.5f,
                                maxOutputTokens = 1024,
                                thinkingConfig = null
                            )
                        )
                        val resp = withTimeoutOrNull(timeout) {
                            GeminiApiClient.service.generateContent(model, apiKey, requestWithSearch)
                        }
                        val text = resp?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                        if (!text.isNullOrBlank()) {
                            answerText = text
                            break
                        }
                    } catch (e: Exception) {
                        val httpCode = (e as? retrofit2.HttpException)?.code()
                        if (httpCode == 429 || (httpCode != null && httpCode in 500..599)) {
                            // Model busy or rate-limited: jump directly to next model
                            continue
                        }
                        // Fallback without tools on this model
                        try {
                            val requestNoTools = GenerateContentRequest(
                                contents = contentsList,
                                generationConfig = GeminiGenerationConfig(
                                    temperature = 0.5f,
                                    maxOutputTokens = 1024,
                                    thinkingConfig = null
                                )
                            )
                            val respNoTools = withTimeoutOrNull(3500L) {
                                GeminiApiClient.service.generateContent(model, apiKey, requestNoTools)
                            }
                            val textNoTools = respNoTools?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                            if (!textNoTools.isNullOrBlank()) {
                                answerText = textNoTools
                                break
                            }
                        } catch (_: Exception) {}
                    }
                }
            }

            val finalRawAnswer = answerText ?: getFallbackResponse(lower, isHindi)

            // Execute all embedded action tags on the phone system
            executeActionTagsInFloatMode(finalRawAnswer, query, isHindi)

            val cleanAnswer = finalRawAnswer.replace(Regex("""\[ACTION:([A-Za-z0-9_]+)(?::([^\]]+))?\]"""), "").trim()

            // Retain session conversation history
            sessionConversationHistory.add(GeminiContent(role = "user", parts = listOf(GeminiPart(text = query))))
            sessionConversationHistory.add(GeminiContent(role = "model", parts = listOf(GeminiPart(text = cleanAnswer))))
            if (sessionConversationHistory.size > 10) {
                sessionConversationHistory.removeAt(0)
                sessionConversationHistory.removeAt(0)
            }

            speakAndDisplay(cleanAnswer, if (isHindi) "hi" else "en")
            isProcessingAi = false
            FloatingOverlayController.setProcessing(false)

            // Save conversation log to local Room database
            withContext(Dispatchers.IO) {
                try {
                    val db = AppDatabase.getDatabase(this@FloatingAiService)
                    db.chatMessageDao().insertMessage(ChatMessage(sender = "USER", text = query, languageTag = if (isHindi) "hi" else "en"))
                    db.chatMessageDao().insertMessage(ChatMessage(sender = "INSHAKE", text = cleanAnswer, languageTag = if (isHindi) "hi" else "en"))
                } catch (_: Exception) {}
            }
        }
    }

    /**
     * Executes all action tags found in AI response (or command triggers) directly on the device
     * with system intent flags to guarantee immediate execution while in Float Mode.
     */
    private fun executeActionTagsInFloatMode(finalRawAnswer: String, originalQuery: String, isHindi: Boolean) {
        val actionRegex = Regex("""\[ACTION:([A-Za-z0-9_]+)(?::([^\]]+))?\]""")
        val matches = actionRegex.findAll(finalRawAnswer).toList()

        for (match in matches) {
            val actionType = match.groupValues[1].uppercase()
            val rawParam = match.groupValues.getOrNull(2) ?: ""

            when (actionType) {
                "OPEN_APP", "LAUNCH_APP" -> {
                    val appTarget = rawParam.ifBlank {
                        originalQuery
                            .removePrefix("open app ").removePrefix("open ").removePrefix("launch ")
                            .removePrefix("kholo ").removePrefix("chalao ").removePrefix("start ")
                            .replace(" open karo", "").replace(" kholo", "").replace(" chalao", "").replace(" app", "").trim()
                    }
                    if (appTarget.isNotBlank()) {
                        phoneController.launchGenericApp(appTarget)
                    }
                }
                "CALL", "OPEN_DIALER" -> {
                    val target = rawParam.ifBlank {
                        originalQuery.removePrefix("call to ").removePrefix("call ").removePrefix("dial ").trim()
                    }
                    if (target.isNotBlank()) {
                        serviceScope.launch {
                            callContactTool.execute(mapOf("name_or_number" to target, "direct_call" to true))
                        }
                    } else {
                        phoneController.launchDialer()
                    }
                }
                "SEND_MESSAGE", "SEND_SMS", "SEND_WHATSAPP" -> {
                    val parts = rawParam.split(":", limit = 3)
                    val app = if (parts.isNotEmpty() && parts[0].isNotBlank()) parts[0] else if (actionType == "SEND_WHATSAPP") "whatsapp" else "sms"
                    val contact = if (parts.size > 1) parts[1] else ""
                    val message = if (parts.size > 2) parts[2] else ""
                    if (contact.isNotBlank() || message.isNotBlank()) {
                        serviceScope.launch {
                            sendMessageTool.execute(mapOf("app" to app, "contact" to contact, "text" to message))
                        }
                    } else {
                        phoneController.launchSmsApp()
                    }
                }
                "PLAY_YOUTUBE", "PLAY_MEDIA" -> {
                    val query = rawParam.ifBlank {
                        originalQuery.replace(Regex("(?i)^(play\\s+on\\s+youtube|play\\s+youtube|play\\s+song|play|gaana\\s+bajao)"), "").trim().ifBlank { "music" }
                    }
                    phoneController.launchYoutube(query)
                }
                "SEARCH_BROWSER", "OPEN_BROWSER", "WEB_SEARCH" -> {
                    val queryOrUrl = rawParam.ifBlank {
                        originalQuery.removePrefix("search this on browser for ").removePrefix("search this on browser ")
                            .removePrefix("search on browser ").removePrefix("search ").trim()
                    }
                    if (queryOrUrl.startsWith("http://") || queryOrUrl.startsWith("https://") || queryOrUrl.contains(".com")) {
                        phoneController.openBrowserUrl(queryOrUrl)
                    } else {
                        phoneController.searchWebAndOpenBrowser(queryOrUrl)
                    }
                }
                "FLASHLIGHT_ON" -> {
                    phoneController.toggleFlashlight(true)
                }
                "FLASHLIGHT_OFF" -> {
                    phoneController.toggleFlashlight(false)
                }
                "OPEN_CAMERA" -> {
                    phoneController.launchCamera()
                }
                "SET_ALARM" -> {
                    if (rawParam.isNotBlank()) {
                        val parts = rawParam.split(":")
                        val h = parts.getOrNull(0)?.toIntOrNull() ?: 7
                        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                        val label = parts.getOrNull(2) ?: "INSHAKE Alarm"
                        phoneController.launchAlarm(h, m, label)
                    } else {
                        serviceScope.launch {
                            alarmTool.scheduleAlarmFromNaturalLanguage(originalQuery)
                        }
                    }
                }
                "SET_CALENDAR" -> {
                    val title = rawParam.ifBlank { originalQuery }
                    serviceScope.launch {
                        calendarTool.scheduleEventFromNaturalLanguage(title)
                    }
                }
                "SET_TIMER" -> {
                    val sec = rawParam.toIntOrNull() ?: 300
                    phoneController.launchTimer(sec)
                }
                "OPEN_SETTINGS", "OPEN_SETTING" -> {
                    phoneController.launchSettings(rawParam.ifBlank { "SYSTEM" })
                }
                "OPEN_MAPS" -> {
                    val destination = rawParam.ifBlank { originalQuery }
                    phoneController.launchMapsNavigation(destination)
                }
                "LIKE_POST", "LIKE" -> {
                    serviceScope.launch {
                        val res = FloatModePhoneController.getInstance(this@FloatingAiService).likeCurrentPost()
                        FloatingOverlayController.setFeedbackToast(res.feedbackText)
                    }
                }
                "COMMENT_POST", "COMMENT" -> {
                    serviceScope.launch {
                        val commentText = rawParam.ifBlank { "Great post! 🔥" }
                        val res = FloatModePhoneController.getInstance(this@FloatingAiService).postComment(commentText)
                        FloatingOverlayController.setFeedbackToast(res.feedbackText)
                    }
                }
                "CLICK_ELEMENT", "CLICK" -> {
                    serviceScope.launch {
                        val res = FloatModePhoneController.getInstance(this@FloatingAiService).clickElement(rawParam)
                        FloatingOverlayController.setFeedbackToast(res.feedbackText)
                    }
                }
                "PRESS_SEND" -> {
                    serviceScope.launch {
                        val res = FloatModePhoneController.getInstance(this@FloatingAiService).pressSend()
                        FloatingOverlayController.setFeedbackToast(res.feedbackText)
                    }
                }
                "SCROLL_DOWN" -> {
                    serviceScope.launch {
                        val res = FloatModePhoneController.getInstance(this@FloatingAiService).scrollScreen("down")
                        FloatingOverlayController.setFeedbackToast(res.feedbackText)
                    }
                }
                "SCROLL_UP" -> {
                    serviceScope.launch {
                        val res = FloatModePhoneController.getInstance(this@FloatingAiService).scrollScreen("up")
                        FloatingOverlayController.setFeedbackToast(res.feedbackText)
                    }
                }
            }
        }
    }

    /**
     * Executes natural voice dismissal immediately without confirmation dialogs.
     * 1. Plays closing animation (fade/shrink) immediately.
     * 2. Says brief acknowledgment ("Theek hai, band kar raha hoon" / "Okay, shutting down").
     * 3. Stops foreground overlay service and releases mic, keeping background wake-word listener running.
     */
    private fun executeDismissVoiceCommand(isHindi: Boolean) {
        isClosingState = true
        val ackMessage = if (isHindi) "Theek hai, band kar raha hoon." else "Okay, shutting down."
        val localeTag = if (isHindi) "hi" else "en"
        speakAndDisplay(ackMessage, localeTag)

        serviceScope.launch {
            delay(900)
            stopFloatingMode()
        }
    }

    /**
     * Handles ambiguous phrases resembling dismiss commands but occurring within another sentence
     * (e.g. "mujhe bolna band karna hai kaam"). Asks a short clarifying question instead of dismissing.
     */
    private fun handleAmbiguousDismiss(isHindi: Boolean) {
        val clarifyMessage = if (isHindi) {
            "Kya aap floating overlay ko band karna chahte hain, ya kisi aur cheez ko?"
        } else {
            "Did you want me to shut down the floating overlay, or stop something else?"
        }
        val localeTag = if (isHindi) "hi" else "en"
        speakAndDisplay(clarifyMessage, localeTag)
        isProcessingAi = false
        FloatingOverlayController.setProcessing(false)
    }

    /**
     * Closes the active foreground app underneath INSHAKE while keeping the overlay floating.
     */
    private fun handleCloseForegroundApp(isHindi: Boolean) {
        try {
            InshakeAccessibilityService.instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                ?: run {
                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    startActivity(homeIntent)
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val ackMessage = if (isHindi) "Foreground app band kar diya." else "Closed the active app."
        val localeTag = if (isHindi) "hi" else "en"
        speakAndDisplay(ackMessage, localeTag)
        isProcessingAi = false
        FloatingOverlayController.setProcessing(false)
    }

    /**
     * Handles "reply to this" or "iska reply karo" using foreground screen context.
     */
    private fun handleReplyForegroundApp(isHindi: Boolean) {
        val screenContext = InshakeAccessibilityService.currentScreenContext.value
        val appName = screenContext.windowTitle.ifBlank { "Screen" }
        val prompt = if (isHindi) {
            "$appName par reply karne ke liye aap kya sandesh bhejna chahte hain?"
        } else {
            "What would you like to reply to on $appName?"
        }
        val localeTag = if (isHindi) "hi" else "en"
        speakAndDisplay(prompt, localeTag)
        isProcessingAi = false
        FloatingOverlayController.setProcessing(false)
    }

    private fun speakAndDisplay(text: String, langCode: String = "en") {
        lastAiResponse = text
        FloatingOverlayController.setAiResponse(text)
        FloatingOverlayController.setSpeaking(true)
        FloatModeManager.setSpeakingState(true)
        voiceSpeechManager.speak(text, langCode)
    }

    private fun getFallbackResponse(query: String, isHindi: Boolean): String {
        val gemmaResult = try {
            GemmaLocalEngine.processOfflinePrompt(query, phoneController)
        } catch (_: Exception) {
            null
        }

        if (!gemmaResult.isNullOrBlank() && !gemmaResult.startsWith("OFFLINE GEMMA MEMORY:")) {
            return gemmaResult
        }

        val lower = query.lowercase().trim()
        return when {
            lower.contains("time") || lower.contains("samay") || lower.contains("kitne baje") -> {
                val timeStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                if (isHindi) "Abhi samay $timeStr hai." else "The current time is $timeStr."
            }
            lower.contains("date") || lower.contains("taarikh") || lower.contains("aaj ka din") -> {
                val dateStr = java.text.SimpleDateFormat("EEEE, dd MMMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                if (isHindi) "Aaj $dateStr hai." else "Today is $dateStr."
            }
            lower.contains("battery") -> {
                val status = phoneController.getPhoneStatus()
                if (isHindi) "Battery level ${status.batteryLevel}% hai." else "Battery level is ${status.batteryLevel}%."
            }
            lower.contains("hello") || lower.contains("namaste") || lower.contains("hi") || lower.contains("kaise ho") -> {
                if (isHindi) "Namaste! Main INSHAKE AI hoon. Batayein main aapki kya madad kar sakta hoon?" else "Hello! I am INSHAKE AI. How can I assist you today?"
            }
            else -> {
                if (isHindi) {
                    "Main samajh gaya. Is command par action liya ja raha hai."
                } else {
                    "Understood. Processing your command now."
                }
            }
        }
    }

    fun setOverlayFocusable(focusable: Boolean) {
        try {
            val view = floatingComposeView ?: return
            if (view.isAttachedToWindow) {
                if (focusable) {
                    windowLayoutParams.flags = windowLayoutParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                } else {
                    windowLayoutParams.flags = windowLayoutParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                }
                windowManager?.updateViewLayout(view, windowLayoutParams)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showFloatingOverlay() {
        if (floatingComposeView != null) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            FloatingOverlayController.updateServiceRunning(false)
            return
        }

        try {
            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            // Overlay window wraps strictly around the glowing orb, keeping underlying apps fully touch-operable
            windowLayoutParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 36
                y = 260
            }

            val owner = ServiceLifecycleOwner().apply {
                start()
            }
            lifecycleOwner = owner

            val composeView = ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)

                setContent {
                    InshakeTheme {
                        FloatingOverlayWidget(
                            isClosing = isClosingState,
                            isProcessing = isProcessingAi,
                            voiceManager = voiceSpeechManager,
                            onDragDelta = { dx, dy ->
                                try {
                                    val currentView = floatingComposeView
                                    if (currentView != null && currentView.isAttachedToWindow) {
                                        windowLayoutParams.x += dx.toInt()
                                        windowLayoutParams.y += dy.toInt()
                                        windowManager?.updateViewLayout(currentView, windowLayoutParams)
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            onDismissSwipe = {
                                FloatModeManager.closeConversationSession(silent = true)
                            },
                            onOrbClick = {
                                if (!isClosingState) {
                                    FloatModeManager.onOrbClicked(selectedLanguageId)
                                }
                            },
                            onExecuteAppCommand = { cmd ->
                                serviceScope.launch {
                                    val phoneCtrl = FloatModePhoneController.getInstance(this@FloatingAiService)
                                    val isHindi = isHindiOrHinglish(cmd)
                                    val res = phoneCtrl.executeAppCommand(cmd)
                                    FloatingOverlayController.setFeedbackToast(res.feedbackText)
                                    speakAndDisplay(res.speechText, if (isHindi) "hi" else "en")
                                }
                            },
                            onFocusChange = { focusable ->
                                setOverlayFocusable(focusable)
                            },
                            onOpenAccessibilitySettings = {
                                InshakeAccessibilityService.openAccessibilitySettings(this@FloatingAiService)
                            }
                        )
                    }
                }
            }

            windowManager?.addView(composeView, windowLayoutParams)
            floatingComposeView = composeView
            FloatingOverlayController.updateServiceRunning(true)

            // Start silent wake-word background service (zero system chimes while idle)
            FloatModeManager.registerVoiceManager(voiceSpeechManager)
            WakeWordService.startServiceSafely(this)
            FloatModeManager.returnToWakeWordListening()
        } catch (e: Exception) {
            e.printStackTrace()
            floatingComposeView = null
            try {
                lifecycleOwner?.onDestroy()
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
            lifecycleOwner = null
            FloatingOverlayController.updateServiceRunning(false)
        }
    }

    private fun stopFloatingMode() {
        FloatingOverlayController.updateServiceRunning(false)
        FloatingOverlayController.setFlowMode(false)
        try {
            FloatModeManager.unregisterVoiceManager(voiceSpeechManager)
            WakeWordService.stopServiceSafely(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            voiceSpeechManager.stopListening()
            voiceSpeechManager.stopSpeaking()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        floatingComposeView?.let { view ->
            try {
                if (view.isAttachedToWindow) {
                    windowManager?.removeView(view)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            floatingComposeView = null
        }
        try {
            lifecycleOwner?.onDestroy()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        lifecycleOwner = null
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "INSHAKE Sovereign Float Mode",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active AI Floating Overlay over all Android apps"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingAiService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("INSHAKE Float AI Active")
            .setContentText("Persistent voice-activated AI assistant floating over all apps.")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(openAppIntent)
            .addAction(R.drawable.ic_launcher_foreground, "Stop Float Mode", stopIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopFloatingMode()
        super.onDestroy()
    }
}

/**
 * Floating Overlay UI Component.
 *
 * Renders the glowing particle-sphere visual floating over foreground apps,
 * with an expandable Cyber Copilot Control Dock for hands-free or one-tap app control
 * (Like, Comment, Message/Chat, Send, Click, Scroll) and instant holographic action toasts.
 */
@Composable
fun FloatingOverlayWidget(
    isClosing: Boolean,
    isProcessing: Boolean,
    voiceManager: VoiceSpeechManager,
    onDragDelta: (Float, Float) -> Unit,
    onDismissSwipe: () -> Unit,
    onOrbClick: () -> Unit,
    onExecuteAppCommand: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val isListening by voiceManager.isListening.collectAsState()
    val isSpeaking by voiceManager.isSpeaking.collectAsState()
    val rmsLevel by voiceManager.rmsAudioLevel.collectAsState()
    val feedbackToast by FloatingOverlayController.feedbackToast.collectAsState()
    val screenContext by InshakeAccessibilityService.currentScreenContext.collectAsState()
    val isAccessibilityActive by InshakeAccessibilityService.isServiceActive.collectAsState()

    var isDockExpanded by remember { mutableStateOf(false) }
    var textCommandInput by remember { mutableStateOf("") }
    var showCommentDialog by remember { mutableStateOf(false) }
    var quickCommentText by remember { mutableStateOf("") }

    // Auto-dismiss holographic feedback toast after 3.5 seconds
    LaunchedEffect(feedbackToast) {
        if (feedbackToast != null) {
            delay(3500)
            FloatingOverlayController.setFeedbackToast(null)
        }
    }

    val orbVisualState = when {
        isClosing -> OrbVisualState.CLOSING
        isProcessing -> OrbVisualState.PROCESSING
        isSpeaking -> OrbVisualState.SPEAKING
        isListening -> OrbVisualState.LISTENING
        else -> OrbVisualState.IDLE
    }

    var totalDragY by remember { mutableStateOf(0f) }

    val appLabel = when {
        screenContext.packageName.contains("instagram", ignoreCase = true) -> "INSTAGRAM"
        screenContext.packageName.contains("whatsapp", ignoreCase = true) -> "WHATSAPP"
        screenContext.packageName.contains("youtube", ignoreCase = true) -> "YOUTUBE"
        screenContext.packageName.contains("telegram", ignoreCase = true) -> "TELEGRAM"
        screenContext.packageName.contains("twitter", ignoreCase = true) || screenContext.packageName.contains("x.android", ignoreCase = true) -> "TWITTER / X"
        screenContext.packageName.contains("chrome", ignoreCase = true) -> "CHROME"
        screenContext.packageName.contains("facebook", ignoreCase = true) -> "FACEBOOK"
        screenContext.packageName.contains("reddit", ignoreCase = true) -> "REDDIT"
        screenContext.packageName.isNotBlank() -> screenContext.packageName.substringAfterLast('.').uppercase()
        else -> "PHONE OVERLAY"
    }

    Column(
        modifier = Modifier
            .wrapContentSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { totalDragY = 0f },
                    onDragEnd = {
                        if (totalDragY > 150f) {
                            onDismissSwipe()
                        }
                        totalDragY = 0f
                    },
                    onDragCancel = { totalDragY = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDragY += dragAmount.y
                        onDragDelta(dragAmount.x, dragAmount.y)
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Holographic Action Feedback Banner
        if (feedbackToast != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xF0061224),
                border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.85f)),
                shadowElevation = 8.dp,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Action Executed",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = feedbackToast ?: "",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 2. Compact Orb Row with Quick Expand Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GlowingParticleSphereOrb(
                state = orbVisualState,
                audioLevel = rmsLevel,
                size = if (isDockExpanded) 76.dp else 105.dp,
                showStateBadge = false,
                onClick = onOrbClick
            )

            // Cyber Expand / Minimize Toggle Pill
            Surface(
                onClick = {
                    isDockExpanded = !isDockExpanded
                    if (!isDockExpanded) {
                        onFocusChange(false)
                        showCommentDialog = false
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = if (isDockExpanded) Color(0x35FF5252) else Color(0x400A192A),
                border = BorderStroke(
                    1.dp,
                    if (isDockExpanded) NeonCoral.copy(alpha = 0.7f) else NeonCyan.copy(alpha = 0.6f)
                ),
                modifier = Modifier.padding(start = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isDockExpanded) Icons.Default.Close else Icons.Default.Bolt,
                        contentDescription = "Toggle Control Dock",
                        tint = if (isDockExpanded) NeonCoral else NeonCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isDockExpanded) "CLOSE" else appLabel.take(9),
                        color = if (isDockExpanded) NeonCoral else NeonCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    if (!isDockExpanded) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand",
                            tint = NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // 3. Expandable Cyber Copilot Control Dock
        if (isDockExpanded) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF2070F1E),
                border = BorderStroke(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(NeonCyan, NeonPurple, NeonEmerald))
                ),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .padding(horizontal = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header: Active Foreground App & Accessibility Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isAccessibilityActive) NeonEmerald else NeonAmber)
                            )
                            Text(
                                text = "⚡ $appLabel",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        if (isAccessibilityActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Copilot Active",
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "COPILOT ON",
                                    color = NeonEmerald,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        } else {
                            Surface(
                                onClick = onOpenAccessibilitySettings,
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x35FFB300),
                                border = BorderStroke(1.dp, NeonAmber)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Permission Required",
                                        tint = NeonAmber,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "GRANT PERMISSION",
                                        color = NeonAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Quick Action Action Pills Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // ❤️ LIKE
                        Surface(
                            onClick = { onExecuteAppCommand("like") },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x25FF5252),
                            border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Favorite, contentDescription = "Like", tint = NeonCoral, modifier = Modifier.size(13.dp))
                                Text("LIKE", color = NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // 💬 COMMENT
                        Surface(
                            onClick = {
                                showCommentDialog = !showCommentDialog
                                if (showCommentDialog) {
                                    onFocusChange(true)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x2500E5FF),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.ChatBubble, contentDescription = "Comment", tint = NeonCyan, modifier = Modifier.size(13.dp))
                                Text("COMMENT", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // ✉️ CHAT / MESSAGE
                        Surface(
                            onClick = { onExecuteAppCommand("type Hello! and send") },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x2500E676),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.TouchApp, contentDescription = "Message", tint = NeonEmerald, modifier = Modifier.size(13.dp))
                                Text("MSG / TYPE", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // 🚀 SEND
                        Surface(
                            onClick = { onExecuteAppCommand("send") },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x25FFB300),
                            border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = NeonAmber, modifier = Modifier.size(13.dp))
                                Text("SEND", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // ⬇️ SCROLL DOWN
                        Surface(
                            onClick = { onExecuteAppCommand("scroll down") },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x259D4EDD),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Scroll Down", tint = NeonPurple, modifier = Modifier.size(14.dp))
                                Text("DOWN", color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // ⬆️ SCROLL UP
                        Surface(
                            onClick = { onExecuteAppCommand("scroll up") },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x259D4EDD),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll Up", tint = NeonPurple, modifier = Modifier.size(14.dp))
                                Text("UP", color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Quick Comment Composer Box (Shown when Comment button is clicked)
                    if (showCommentDialog) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x3500E5FF),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Post Comment on $appLabel:",
                                    color = NeonCyan,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )

                                OutlinedTextField(
                                    value = quickCommentText,
                                    onValueChange = { quickCommentText = it },
                                    placeholder = { Text("Comment text (e.g. Great video! 🔥)", fontSize = 11.sp, color = CyberTextMuted) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = CyberCardBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            val c = quickCommentText.ifBlank { "Great post! 🔥" }
                                            onExecuteAppCommand("comment $c")
                                            quickCommentText = ""
                                            showCommentDialog = false
                                            onFocusChange(false)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post Comment", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Command Text / Voice Input Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = textCommandInput,
                            onValueChange = {
                                textCommandInput = it
                                onFocusChange(true)
                            },
                            placeholder = {
                                Text("Type command (like, comment, click...)", fontSize = 10.5.sp, color = CyberTextMuted)
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberCardBorder.copy(alpha = 0.6f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            trailingIcon = {
                                if (textCommandInput.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val cmd = textCommandInput
                                            textCommandInput = ""
                                            onFocusChange(false)
                                            onExecuteAppCommand(cmd)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Execute Command",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        )

                        // Voice Mic Button
                        IconButton(
                            onClick = onOrbClick,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isListening) NeonEmerald.copy(alpha = 0.3f) else Color(0x350A192A))
                                .border(1.dp, if (isListening) NeonEmerald else NeonCyan.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Speak Command",
                                tint = if (isListening) NeonEmerald else NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Classification of spoken voice commands.
 */
private enum class VoiceCommandIntent {
    DISMISS_HINDI,
    DISMISS_ENGLISH,
    AMBIGUOUS_DISMISS_HINDI,
    AMBIGUOUS_DISMISS_ENGLISH,
    CLOSE_FOREGROUND_APP_HINDI,
    CLOSE_FOREGROUND_APP_ENGLISH,
    REPLY_FOREGROUND_APP,
    STANDARD
}

/**
 * Classifies spoken queries into appropriate intents:
 * immediate dismissal, ambiguous statements, foreground app controls, or standard queries.
 */
private fun classifyVoiceCommand(rawQuery: String): VoiceCommandIntent {
    val q = rawQuery.lowercase().trim()
    val isHindi = isHindiOrHinglish(q)

    // 1. Foreground app close commands ("isko band karo", "ye app band karo", "close this app")
    val isAppUnderneathClose = q == "isko band karo" || q == "ye band karo" || q == "ye app band karo" ||
            q == "is app ko band karo" || q == "app band karo" || q == "close this app" ||
            q == "close the app" || q == "close active app" || q == "exit this app" ||
            q == "close current app" || q == "ye screen band karo" || q == "is screen ko band karo"
    if (isAppUnderneathClose) {
        return if (isHindi) VoiceCommandIntent.CLOSE_FOREGROUND_APP_HINDI else VoiceCommandIntent.CLOSE_FOREGROUND_APP_ENGLISH
    }

    // 2. Foreground reply command ("iska reply karo", "reply to this")
    if (q == "iska reply karo" || q == "isko reply karo" || q == "reply to this" ||
        q == "is message ka reply karo" || q == "iska javab do" || q == "respond to this") {
        return VoiceCommandIntent.REPLY_FOREGROUND_APP
    }

    // 3. Clean query for dismiss analysis (strip leading/trailing honorifics / polite fillers)
    val cleaned = q
        .replace(Regex("^(hey\\s+inshake|ok\\s+inshake|inshake|please|kripya|bhai|yaar|ab|zara|sun|suno)\\s+"), "")
        .replace(Regex("\\s+(inshake|please|bhai|yaar|ab|zara)$"), "")
        .trim()

    // 4. Device targets like torch, music, alarm, timer should NOT be treated as overlay dismiss
    val hasSpecificTarget = cleaned.contains("torch") || cleaned.contains("flashlight") ||
            cleaned.contains("gaana") || cleaned.contains("music") || cleaned.contains("song") ||
            cleaned.contains("alarm") || cleaned.contains("timer") || cleaned.contains("call") ||
            cleaned.contains("bluetooth") || cleaned.contains("wifi") || cleaned.contains("brightness")

    if (hasSpecificTarget) {
        return VoiceCommandIntent.STANDARD
    }

    // 5. Direct / Immediate Dismiss for INSHAKE Float Mode
    val hindiDismissPhrases = listOf(
        "band ho jao", "band ho ja", "band karo", "band kro", "band kar do", "band kr do",
        "band kar de", "band kr de", "band kar", "band kr",
        "chup ho jao", "chup ho ja", "chup raho", "chup kar", "chup kro", "hat jao", "hat ja",
        "gayab ho jao", "chale jao", "alvida", "ruk jao", "bas karo", "bas kro", "bas ho gaya"
    )

    val englishDismissPhrases = listOf(
        "shut down", "shutdown", "stop", "go away", "close this",
        "turn off float mode", "turn off floating mode", "stop float mode", "stop floating mode",
        "dismiss", "exit", "close overlay", "sleep", "goodbye", "bye"
    )

    if (hindiDismissPhrases.any { cleaned == it || cleaned == "$it na" }) {
        return VoiceCommandIntent.DISMISS_HINDI
    }

    if (englishDismissPhrases.any { cleaned == it }) {
        return VoiceCommandIntent.DISMISS_ENGLISH
    }

    // 6. Ambiguous Dismiss Detection:
    // User says something containing "band", "stop", "shut down", "chup", "dismiss"
    // but as part of another sentence (e.g. "mujhe bolna band karna hai kaam").
    val containsDismissWord = cleaned.contains("band") || cleaned.contains("stop") ||
            cleaned.contains("shut down") || cleaned.contains("chup") || cleaned.contains("dismiss") ||
            cleaned.contains("hat jao")

    if (containsDismissWord) {
        val wordCount = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val hasComplexContext = cleaned.contains("karna hai") || cleaned.contains("chahta") ||
                cleaned.contains("chahte") || cleaned.contains("kaise") || cleaned.contains("kyun") ||
                cleaned.contains("why") || cleaned.contains("how") || cleaned.contains("what") ||
                cleaned.contains("about") || cleaned.contains("bolna") || cleaned.contains("kaam") ||
                cleaned.contains("agar") || cleaned.contains("matlab") || cleaned.contains("explain") ||
                wordCount > 3

        if (hasComplexContext) {
            return if (isHindi) VoiceCommandIntent.AMBIGUOUS_DISMISS_HINDI else VoiceCommandIntent.AMBIGUOUS_DISMISS_ENGLISH
        }
    }

    return VoiceCommandIntent.STANDARD
}

/**
 * Detects whether the spoken query is in Hindi / Hinglish.
 */
private fun isHindiOrHinglish(text: String): Boolean = IntentRouter.isHindiOrHinglish(text)
