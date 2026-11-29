package com.example.system.max.core

import android.content.Context
import android.util.Log
import com.example.system.InshakeAccessibilityService
import com.example.system.PhoneSystemController
import com.example.system.max.accessibility.MaxCancelAutomationTool
import com.example.system.max.accessibility.MaxPerformScreenActionTool
import com.example.system.max.accessibility.MaxReadScreenTool
import com.example.system.max.accessibility.MaxScreenLoopAutomationTool
import com.example.system.max.accessibility.MaxScreenLoopExecutor
import com.example.system.max.accessibility.MaxScreenReader
import com.example.system.max.accessibility.MaxWaitForScreenTool
import com.example.system.max.voice.MaxGetVoiceStatusTool
import com.example.system.max.voice.MaxSetWakePhraseTool
import com.example.system.max.voice.MaxToggleVoiceLockTool
import com.example.system.max.voice.MaxVoiceExperienceCoordinator
import com.example.system.max.voice.MaxVoiceSettingsTool
import com.example.system.max.voice.MaxSetVoicePersonaTool
import com.example.system.max.voice.MaxGetHardwareAcousticsTool
import com.example.system.max.device.MaxDeviceSettingsControlTool
import com.example.system.max.device.MaxFocusModeTool
import com.example.system.max.device.MaxVoiceFileManagerTool
import com.example.system.max.orchestrator.MaxGenerateCodeOrchestratorTool
import com.example.system.max.orchestrator.MaxGenerateImageOrchestratorTool
import com.example.system.max.orchestrator.MaxGenerateVideoOrchestratorTool
import com.example.system.max.telecom.MaxAiReceptionistController
import com.example.system.max.telecom.MaxGetReceptionistStatusTool
import com.example.system.max.telecom.MaxToggleReceptionistTool
import com.example.system.max.vision.MaxVisionTool
import com.example.system.max.intents.MaxIntentController
import com.example.system.max.intents.MaxNavigateToLocationTool
import com.example.system.max.intents.MaxOpenAppTool
import com.example.system.max.intents.MaxOpenSettingsTool
import com.example.system.max.intents.MaxPlayMusicIntentTool
import com.example.system.max.intents.MaxSendEmailIntentTool
import com.example.system.max.intents.MaxSendSmsIntentTool
import com.example.system.max.intents.MaxSendWhatsAppIntentTool
import com.example.system.max.intents.MaxSetAlarmIntentTool
import com.example.system.max.intents.MaxSetTimerIntentTool
import com.example.system.max.intents.MaxShareContentIntentTool
import com.example.system.max.matcher.MaxFastIntentType
import com.example.system.max.matcher.MaxFastPathMatcher
import com.example.system.max.matcher.MaxFastPathResult
import com.example.system.max.notifications.MaxDismissSpamNotificationsTool
import com.example.system.max.notifications.MaxNotificationController
import com.example.system.max.notifications.MaxReadNotificationsTool
import com.example.system.max.notifications.MaxReplyNotificationTool
import com.example.system.max.notifications.MaxSummarizeNotificationsTool
import com.example.system.max.security.MaxActionAuditManager
import com.example.system.max.security.MaxBackendProxyClient
import com.example.system.max.security.MaxEmergencyKillSwitch
import com.example.system.max.security.MaxSecurityPolicy
import com.example.system.max.security.MaxTaintManager
import com.example.system.max.telecom.MaxTelecomController
import com.example.system.max.memory.MaxPersonalMemoryManager
import com.example.system.max.routines.MaxRoutineEngine
import com.example.system.max.optimization.MaxModelRouter
import com.example.system.max.optimization.MaxResponseCache
import com.example.system.max.optimization.MaxApiBudgetManager
import com.example.system.max.optimization.MaxTelemetryReporter
import com.example.system.max.optimization.ModelTarget
import com.example.system.social.ScreenAutomationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * State of the MAX voice assistant engine.
 */
data class MaxEngineState(
    val isReady: Boolean = true,
    val isExecuting: Boolean = false,
    val lastPrompt: String = "",
    val lastExecutionPath: String = "IDLE", // "FAST_PATH", "CLAUDE_BRAIN", "CONFIRMATION_PENDING"
    val lastLatencyMs: Long = 0L,
    val lastSpeechReply: String = "",
    val pendingConfirmation: MaxConfirmationRequest? = null
)

/**
 * Pending user confirmation for medium/high risk operations.
 */
data class MaxConfirmationRequest(
    val id: String = java.util.UUID.randomUUID().toString(),
    val toolName: String,
    val parameters: Map<String, Any?>,
    val riskLevel: MaxRiskLevel,
    val explanation: String,
    val onConfirmed: suspend () -> MaxToolResult,
    val onCancelled: () -> Unit
)

/**
 * MAX: Advanced Voice Assistant Engine.
 * Integrates Ears, Brain (Claude Tool Calling), and Hands (System, Telecom, Notifications, & Intents).
 */
class MaxEngine(
    val context: Context,
    val phoneController: PhoneSystemController,
    private val speechNarrator: (String, String) -> Unit // (text, langTag) -> Unit
) {
    companion object {
        private const val TAG = "MaxEngine"
    }

    private val telecomController = MaxTelecomController(context)
    val voiceCoordinator = MaxVoiceExperienceCoordinator(context)
    val taintManager = MaxTaintManager()
    val proxyClient = MaxBackendProxyClient(context)
    private val _engineState = MutableStateFlow(MaxEngineState())
    val engineState: StateFlow<MaxEngineState> = _engineState.asStateFlow()

    init {
        registerBuiltInTools()
        MaxEmergencyKillSwitch.onEmergencyStopTriggered = {
            triggerEmergencyKillSwitch()
        }
    }

    private fun registerBuiltInTools() {
        // Phase 3 Notifications Tools
        MaxToolRegistry.registerTool(MaxReadNotificationsTool())
        MaxToolRegistry.registerTool(MaxSummarizeNotificationsTool())
        MaxToolRegistry.registerTool(MaxReplyNotificationTool())
        MaxToolRegistry.registerTool(MaxDismissSpamNotificationsTool())

        // Phase 3 Intent & App Control Tools
        MaxToolRegistry.registerTool(MaxOpenAppTool())
        MaxToolRegistry.registerTool(MaxSendWhatsAppIntentTool())
        MaxToolRegistry.registerTool(MaxSendSmsIntentTool())
        MaxToolRegistry.registerTool(MaxSendEmailIntentTool())
        MaxToolRegistry.registerTool(MaxNavigateToLocationTool())
        MaxToolRegistry.registerTool(MaxSetAlarmIntentTool())
        MaxToolRegistry.registerTool(MaxSetTimerIntentTool())
        MaxToolRegistry.registerTool(MaxPlayMusicIntentTool())
        MaxToolRegistry.registerTool(MaxShareContentIntentTool())
        MaxToolRegistry.registerTool(MaxOpenSettingsTool())

        // Phase 4 Screen Loop & Accessibility Tools
        MaxToolRegistry.registerTool(MaxReadScreenTool())
        MaxToolRegistry.registerTool(MaxPerformScreenActionTool())
        MaxToolRegistry.registerTool(MaxWaitForScreenTool())
        MaxToolRegistry.registerTool(MaxScreenLoopAutomationTool())
        MaxToolRegistry.registerTool(MaxCancelAutomationTool())

        // Phase 5 Voice Experience & Voice-Lock Tools
        MaxToolRegistry.registerTool(MaxSetWakePhraseTool())
        MaxToolRegistry.registerTool(MaxToggleVoiceLockTool())
        MaxToolRegistry.registerTool(MaxVoiceSettingsTool(voiceCoordinator))
        MaxToolRegistry.registerTool(MaxGetVoiceStatusTool())
        MaxToolRegistry.registerTool(MaxSetVoicePersonaTool(voiceCoordinator))
        MaxToolRegistry.registerTool(MaxGetHardwareAcousticsTool(voiceCoordinator))

        // Phase 6 Device Control, Vision, Orchestration & AI Receptionist Tools
        MaxToolRegistry.registerTool(MaxFocusModeTool())
        MaxToolRegistry.registerTool(MaxVoiceFileManagerTool())
        MaxToolRegistry.registerTool(MaxDeviceSettingsControlTool(phoneController))
        MaxToolRegistry.registerTool(MaxVisionTool())
        MaxToolRegistry.registerTool(MaxGenerateImageOrchestratorTool())
        MaxToolRegistry.registerTool(MaxGenerateCodeOrchestratorTool())
        MaxToolRegistry.registerTool(MaxGenerateVideoOrchestratorTool())
        MaxToolRegistry.registerTool(MaxToggleReceptionistTool())
        MaxToolRegistry.registerTool(MaxGetReceptionistStatusTool())
        MaxToolRegistry.registerTool(com.example.system.max.forensics.MaxForensicTheftLocatorTool())
    }

    /**
     * Main entry point for user voice or text input in Hindi, English, or Hinglish.
     * Returns a MaxToolResult.
     */
    suspend fun processCommand(
        prompt: String,
        isVoiceLocked: Boolean = true,
        languageTag: String = "en-IN"
    ): MaxToolResult = withContext(Dispatchers.Default) {
        val totalStartTime = System.currentTimeMillis()
        _engineState.value = _engineState.value.copy(
            isExecuting = true,
            lastPrompt = prompt
        )

        Log.d(TAG, "MAX processing command: '$prompt' [VoiceLocked: $isVoiceLocked]")

        // ==========================================
        // 0. ROUTINES & ALIAS RESOLUTION (Phase C)
        // ==========================================
        val routineEngine = MaxRoutineEngine.getInstance(context)
        val matchedRoutine = routineEngine.findMatchingRoutine(prompt)
        if (matchedRoutine != null) {
            Log.i(TAG, "Matched Voice Routine: '${matchedRoutine.displayName}'")
            val routineResults = routineEngine.executeRoutine(matchedRoutine, this@MaxEngine)
            val totalLatency = System.currentTimeMillis() - totalStartTime
            val speechReply = "Executed ${matchedRoutine.displayName} (${routineResults.size} steps)."
            _engineState.value = _engineState.value.copy(
                isExecuting = false,
                lastExecutionPath = "VOICE_ROUTINE",
                lastLatencyMs = totalLatency,
                lastSpeechReply = speechReply
            )
            withContext(Dispatchers.Main) {
                speechNarrator(speechReply, languageTag)
            }
            return@withContext MaxToolResult(
                success = true,
                output = "Routine executed: ${matchedRoutine.displayName}",
                speechResponse = speechReply,
                actionTag = "ROUTINE_EXECUTION",
                latencyMs = totalLatency
            )
        }

        val memoryManager = MaxPersonalMemoryManager.getInstance(context)
        val resolvedPrompt = memoryManager.resolveAlias(prompt)

        // ==========================================
        // 1. FAST PATH: Local Multilingual Intent (<1s)
        // ==========================================
        val fastResult = MaxFastPathMatcher.match(resolvedPrompt)
        if (fastResult.matched) {
            val executionResult = executeFastPathAction(fastResult, prompt, languageTag)
            val totalLatency = System.currentTimeMillis() - totalStartTime

            _engineState.value = _engineState.value.copy(
                isExecuting = false,
                lastExecutionPath = "FAST_PATH",
                lastLatencyMs = totalLatency,
                lastSpeechReply = executionResult.speechResponse
            )

            // Speak instant response
            if (executionResult.speechResponse.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    speechNarrator(executionResult.speechResponse, languageTag)
                }
            }

            MaxTelemetryReporter.recordLatency(ModelTarget.FAST_LOCAL, totalLatency)
            return@withContext executionResult.copy(latencyMs = totalLatency)
        }

        // ==========================================
        // 1.5 RESPONSE CACHE & BUDGET CHECK (Phase D)
        // ==========================================
        val responseCache = MaxResponseCache.getInstance(context)
        val cachedResponse = responseCache.getCachedResponse(resolvedPrompt)
        if (cachedResponse != null) {
            val totalLatency = System.currentTimeMillis() - totalStartTime
            _engineState.value = _engineState.value.copy(
                isExecuting = false,
                lastExecutionPath = "RESPONSE_CACHE_HIT",
                lastLatencyMs = totalLatency,
                lastSpeechReply = cachedResponse.responseText
            )
            withContext(Dispatchers.Main) {
                speechNarrator(cachedResponse.responseText, languageTag)
            }
            MaxTelemetryReporter.recordLatency(ModelTarget.FAST_LOCAL, totalLatency)
            return@withContext MaxToolResult(
                success = true,
                output = "Cache Hit: ${cachedResponse.responseText}",
                speechResponse = cachedResponse.responseText,
                actionTag = cachedResponse.actionTag,
                latencyMs = totalLatency
            )
        }

        val budgetManager = MaxApiBudgetManager.getInstance(context)
        val routingDecision = MaxModelRouter.classifyPrompt(resolvedPrompt)

        if (!budgetManager.canCallApi()) {
            val totalLatency = System.currentTimeMillis() - totalStartTime
            val fallbackMsg = "Daily API budget limit reached. Executing local fast-path commands only."
            _engineState.value = _engineState.value.copy(
                isExecuting = false,
                lastExecutionPath = "BUDGET_EXHAUSTED_FALLBACK",
                lastLatencyMs = totalLatency,
                lastSpeechReply = fallbackMsg
            )
            withContext(Dispatchers.Main) {
                speechNarrator(fallbackMsg, languageTag)
            }
            return@withContext MaxToolResult(
                success = false,
                output = "Daily API Budget Limit Exceeded.",
                speechResponse = fallbackMsg,
                actionTag = "BUDGET_EXHAUSTED",
                latencyMs = totalLatency
            )
        }

        budgetManager.recordApiCost(routingDecision.estimatedCostUsd)

        // ==========================================
        // 2. BRAIN: Route to Registered MAX Tools
        // ==========================================
        val targetTool = findRegisteredToolForPrompt(prompt)
        if (targetTool != null) {
            // Voice-Lock Biometric Gate Check for high-risk tools (calls, messages, device modifications)
            val (isAuthorized, authReason) = voiceCoordinator.voiceLockGate.checkAuthorization(
                riskLevel = targetTool.riskLevel,
                callerVoiceVerified = isVoiceLocked,
                actionName = targetTool.name
            )
            if (!isAuthorized) {
                val totalLatency = System.currentTimeMillis() - totalStartTime
                _engineState.value = _engineState.value.copy(
                    isExecuting = false,
                    lastExecutionPath = "VOICE_LOCK_BLOCKED",
                    lastLatencyMs = totalLatency,
                    lastSpeechReply = "Voice-Lock security: Unverified speaker voice."
                )
                withContext(Dispatchers.Main) {
                    speechNarrator("Voice-Lock active: Speaker voice not recognized.", languageTag)
                }
                return@withContext MaxToolResult(
                    success = false,
                    output = authReason,
                    speechResponse = "Voice-Lock security: Unverified speaker voice.",
                    actionTag = "VOICE_LOCK_BLOCKED",
                    latencyMs = totalLatency
                )
            }

            val isTainted = taintManager.isTainted.value
            val requiresTaintConfirm = MaxSecurityPolicy.requiresTaintConfirmation(
                toolName = targetTool.name,
                riskLevel = targetTool.riskLevel,
                isTainted = isTainted
            )

            if (requiresTaintConfirm || targetTool.requiresConfirmation) {
                // High risk tool or Tainted Context -> require fresh explicit confirmation
                val confirmationExplanation = if (isTainted) {
                    "Security Notice: Context contains untrusted external data. Do you confirm executing ${targetTool.name}?"
                } else {
                    "Are you sure you want to execute ${targetTool.name}?"
                }
                val result = MaxToolResult(
                    success = false,
                    output = "🛡️ **Taint Security Gate**: Confirmation required to execute '${targetTool.name}' following external data exposure.\nSources: ${taintManager.taintedSources.value.joinToString()}",
                    speechResponse = confirmationExplanation,
                    actionTag = "CONFIRMATION_REQUIRED",
                    requiresFollowUp = true
                )
                _engineState.value = _engineState.value.copy(
                    isExecuting = false,
                    lastExecutionPath = "CONFIRMATION_PENDING",
                    lastSpeechReply = confirmationExplanation
                )
                withContext(Dispatchers.Main) {
                    speechNarrator(confirmationExplanation, languageTag)
                }
                MaxActionAuditManager.recordAction(
                    context = context,
                    toolName = targetTool.name,
                    resultOutput = "Security confirmation requested: $confirmationExplanation",
                    isSuccess = false,
                    isConfirmed = false,
                    riskLevel = targetTool.riskLevel.name,
                    isTainted = isTainted
                )
                return@withContext result
            }

            val execContext = MaxExecutionContext(
                context = context,
                callerVoiceVerified = isVoiceLocked,
                languageCode = languageTag
            )
            val result = targetTool.execute(emptyMap(), execContext)
            val totalLatency = System.currentTimeMillis() - totalStartTime

            MaxActionAuditManager.recordAction(
                context = context,
                toolName = targetTool.name,
                resultOutput = result.output,
                isSuccess = result.success,
                isConfirmed = false,
                riskLevel = targetTool.riskLevel.name,
                isTainted = isTainted
            )

            _engineState.value = _engineState.value.copy(
                isExecuting = false,
                lastExecutionPath = "MAX_TOOL_${targetTool.name}",
                lastLatencyMs = totalLatency,
                lastSpeechReply = result.speechResponse
            )

            if (result.speechResponse.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    speechNarrator(result.speechResponse, languageTag)
                }
            }
            return@withContext result.copy(latencyMs = totalLatency)
        }

        // ==========================================
        // 3. Fallback: Prompt routed to Claude Tool Brain
        // ==========================================
        val totalLatency = System.currentTimeMillis() - totalStartTime
        _engineState.value = _engineState.value.copy(
            isExecuting = false,
            lastExecutionPath = "CLAUDE_BRAIN",
            lastLatencyMs = totalLatency
        )

        return@withContext MaxToolResult(
            success = true,
            output = "MAX parsed intent for Claude Tool Calling Brain: $prompt",
            speechResponse = "",
            actionTag = "ROUTE_TO_CLAUDE",
            latencyMs = totalLatency
        )
    }

    /**
     * Executes the local fast-path action immediately without remote latency.
     */
    private suspend fun executeFastPathAction(
        fastResult: MaxFastPathResult,
        rawPrompt: String,
        languageTag: String
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val reply = fastResult.directSpeechReply ?: "Done."
        when (fastResult.intentType) {
            MaxFastIntentType.EMERGENCY_STOP -> {
                ScreenAutomationTracker.cancelAllAutomations("Voice Kill Switch Activated")
                InshakeAccessibilityService.performGlobalHome()
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🛑 **EMERGENCY STOP**: All ongoing actions, speech, and automations terminated.",
                    speechResponse = "All operations stopped immediately.",
                    actionTag = "KILL_SWITCH"
                )
            }
            MaxFastIntentType.CANCEL_AUTOMATION -> {
                ScreenAutomationTracker.cancelAllAutomations("User Commanded Cancel")
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🛑 **Screen Automation Cancelled**: Ongoing tasks halted.",
                    speechResponse = "Screen automations stopped.",
                    actionTag = "CANCEL_AUTOMATION"
                )
            }
            MaxFastIntentType.READ_SCREEN -> {
                val snapshot = MaxScreenReader.captureScreen(compact = true)
                taintManager.markTainted("screen_hierarchy:${snapshot.packageName}")
                phoneController.hapticTick()
                val speech = if (snapshot.isAccessibilityActive) {
                    "Visible on screen: ${snapshot.packageName}. Found ${snapshot.nodes.size} elements."
                } else {
                    "Accessibility service is inactive."
                }
                val wrapped = MaxSecurityPolicy.wrapUntrustedData(
                    content = snapshot.toStructuredSummary(),
                    source = "accessibility_screen:${snapshot.packageName}",
                    category = "ui_node_hierarchy"
                )
                MaxActionAuditManager.recordAction(
                    context = context,
                    toolName = "read_screen",
                    resultOutput = "Captured screen nodes from ${snapshot.packageName}",
                    isSuccess = snapshot.isAccessibilityActive,
                    riskLevel = "READ_ONLY",
                    isTainted = true
                )
                MaxToolResult(
                    success = snapshot.isAccessibilityActive,
                    output = wrapped,
                    speechResponse = speech,
                    actionTag = "READ_SCREEN"
                )
            }
            MaxFastIntentType.SCREEN_SCROLL_DOWN -> {
                val scrolled = InshakeAccessibilityService.scrollPaced(forward = true)
                phoneController.hapticTick()
                MaxToolResult(
                    success = scrolled,
                    output = if (scrolled) "⬇️ Scrolled down active window" else "⚠️ Could not scroll down",
                    speechResponse = if (scrolled) "Scrolled down." else "Could not scroll.",
                    actionTag = "SCROLL_DOWN"
                )
            }
            MaxFastIntentType.SCREEN_SCROLL_UP -> {
                val scrolled = InshakeAccessibilityService.scrollPaced(forward = false)
                phoneController.hapticTick()
                MaxToolResult(
                    success = scrolled,
                    output = if (scrolled) "⬆️ Scrolled up active window" else "⚠️ Could not scroll up",
                    speechResponse = if (scrolled) "Scrolled up." else "Could not scroll.",
                    actionTag = "SCROLL_UP"
                )
            }
            MaxFastIntentType.SCREEN_LIKE_POST -> {
                phoneController.hapticTick()
                val loopRes = MaxScreenLoopExecutor.executeTask(context, "instagram", "like")
                MaxToolResult(
                    success = loopRes.success,
                    output = loopRes.summary,
                    speechResponse = loopRes.speechReply,
                    actionTag = "SCREEN_LIKE"
                )
            }
            MaxFastIntentType.SUMMARIZE_NOTIFICATIONS -> {
                val isHindi = languageTag.startsWith("hi") || rawPrompt.contains("hindi") || rawPrompt.contains("kiske")
                val langCode = if (isHindi) "hi" else "en"
                val summary = MaxNotificationController.summarizeNotifications(4, langCode)
                taintManager.markTainted("notifications")
                phoneController.hapticTick()
                val wrapped = MaxSecurityPolicy.wrapUntrustedData(
                    content = summary.detailedSummary,
                    source = "notification_listener",
                    category = "incoming_notifications"
                )
                MaxActionAuditManager.recordAction(
                    context = context,
                    toolName = "summarize_notifications",
                    resultOutput = "Summarized notifications (taint marked)",
                    isSuccess = true,
                    riskLevel = "READ_ONLY",
                    isTainted = true
                )
                MaxToolResult(
                    success = true,
                    output = wrapped,
                    speechResponse = summary.speechSummary,
                    actionTag = "SUMMARIZE_NOTIFICATIONS"
                )
            }
            MaxFastIntentType.DISMISS_SPAM_NOTIFICATIONS -> {
                val count = MaxNotificationController.autoDismissSpam()
                phoneController.hapticTick()
                val speech = if (languageTag.startsWith("hi")) {
                    if (count > 0) "$count spam notifications hata diye gaye." else "Koi naya spam notification nahi mila."
                } else {
                    if (count > 0) "Dismissed $count spam notifications." else "No spam notifications found."
                }
                MaxToolResult(
                    success = true,
                    output = "🧹 Dismissed **$count** promotional/spam notifications.",
                    speechResponse = speech,
                    actionTag = "DISMISS_SPAM"
                )
            }
            MaxFastIntentType.NAVIGATE -> {
                val dest = fastResult.target ?: "home"
                val navRes = MaxIntentController.navigateTo(dest, "d", context)
                phoneController.hapticTick()
                MaxToolResult(
                    success = navRes.success,
                    output = navRes.message,
                    speechResponse = navRes.speechResponse,
                    actionTag = "NAVIGATE"
                )
            }
            MaxFastIntentType.SET_TIMER -> {
                val sec = fastResult.value?.toIntOrNull() ?: 300
                val timerRes = MaxIntentController.setTimer(sec, "MAX Timer", true, context)
                phoneController.hapticTick()
                MaxToolResult(
                    success = timerRes.success,
                    output = timerRes.message,
                    speechResponse = timerRes.speechResponse,
                    actionTag = "SET_TIMER"
                )
            }
            MaxFastIntentType.SET_ALARM -> {
                val parts = fastResult.value?.split(":")
                val hour = parts?.getOrNull(0)?.toIntOrNull() ?: 7
                val min = parts?.getOrNull(1)?.toIntOrNull() ?: 0
                val alarmRes = MaxIntentController.setAlarm(hour, min, "MAX Alarm", true, context)
                phoneController.hapticTick()
                MaxToolResult(
                    success = alarmRes.success,
                    output = alarmRes.message,
                    speechResponse = alarmRes.speechResponse,
                    actionTag = "SET_ALARM"
                )
            }
            MaxFastIntentType.PLAY_MUSIC -> {
                val query = fastResult.target ?: "songs"
                val service = fastResult.value ?: "auto"
                val musicRes = MaxIntentController.playMusic(query, service, context)
                phoneController.hapticTick()
                MaxToolResult(
                    success = musicRes.success,
                    output = musicRes.message,
                    speechResponse = musicRes.speechResponse,
                    actionTag = "PLAY_MUSIC"
                )
            }
            MaxFastIntentType.LAUNCH_APP -> {
                val appName = fastResult.target ?: "app"
                val appRes = MaxIntentController.openApp(appName, context)
                phoneController.hapticTick()
                MaxToolResult(
                    success = appRes.success,
                    output = appRes.message,
                    speechResponse = appRes.speechResponse,
                    actionTag = "LAUNCH_APP"
                )
            }
            MaxFastIntentType.PHONE_CALL -> {
                val targetName = fastResult.target ?: ""
                val intent = android.content.Intent(android.content.Intent.ACTION_DIAL).apply {
                    data = android.net.Uri.parse("tel:${targetName.replace(Regex("[^0-9+]"), "")}")
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {}
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "📞 Initiating call to $targetName...",
                    speechResponse = "Calling $targetName.",
                    actionTag = "PHONE_CALL"
                )
            }
            MaxFastIntentType.CALL_ANSWER -> {
                val ansSuccess = telecomController.answerIncomingCall()
                phoneController.hapticTick()
                MaxToolResult(
                    success = ansSuccess,
                    output = if (ansSuccess) "📞 Answering incoming call..." else "⚠️ No active ringing call to answer",
                    speechResponse = if (ansSuccess) "Answering call." else "No incoming call found.",
                    actionTag = "CALL_ANSWER"
                )
            }
            MaxFastIntentType.CALL_REJECT -> {
                val rejSuccess = telecomController.rejectOrEndCall()
                phoneController.hapticTick()
                MaxToolResult(
                    success = rejSuccess,
                    output = if (rejSuccess) "📞 Incoming call rejected" else "⚠️ No active call to reject",
                    speechResponse = if (rejSuccess) "Call rejected." else "No active call found.",
                    actionTag = "CALL_REJECT"
                )
            }
            MaxFastIntentType.CALL_SPEAKER_ON -> {
                telecomController.setSpeakerphone(true)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔊 Speakerphone turned ON",
                    speechResponse = "Speaker turned on.",
                    actionTag = "SPEAKER_ON"
                )
            }
            MaxFastIntentType.CALL_SPEAKER_OFF -> {
                telecomController.setSpeakerphone(false)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔈 Speakerphone turned OFF",
                    speechResponse = "Speaker turned off.",
                    actionTag = "SPEAKER_OFF"
                )
            }
            MaxFastIntentType.CALL_MUTE -> {
                telecomController.setMicrophoneMute(true)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔇 Call microphone MUTED",
                    speechResponse = "Microphone muted.",
                    actionTag = "CALL_MUTE"
                )
            }
            MaxFastIntentType.CALL_UNMUTE -> {
                telecomController.setMicrophoneMute(false)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🎙️ Call microphone UNMUTED",
                    speechResponse = "Microphone unmuted.",
                    actionTag = "CALL_UNMUTE"
                )
            }
            MaxFastIntentType.TORCH_ON -> {
                phoneController.toggleFlashlight(true)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔦 Flashlight turned ON",
                    speechResponse = "Flashlight turned on.",
                    actionTag = "TORCH_ON"
                )
            }
            MaxFastIntentType.TORCH_OFF -> {
                phoneController.toggleFlashlight(false)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔦 Flashlight turned OFF",
                    speechResponse = "Flashlight turned off.",
                    actionTag = "TORCH_OFF"
                )
            }
            MaxFastIntentType.VOLUME_UP -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                am?.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_RAISE, android.media.AudioManager.FLAG_SHOW_UI)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔊 Volume increased",
                    speechResponse = "Volume increased.",
                    actionTag = "VOLUME_UP"
                )
            }
            MaxFastIntentType.VOLUME_DOWN -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                am?.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_LOWER, android.media.AudioManager.FLAG_SHOW_UI)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔉 Volume decreased",
                    speechResponse = "Volume decreased.",
                    actionTag = "VOLUME_DOWN"
                )
            }
            MaxFastIntentType.SILENT_MODE -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                am?.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔕 Phone switched to Silent Mode",
                    speechResponse = "Phone set to silent mode.",
                    actionTag = "SILENT_MODE"
                )
            }
            MaxFastIntentType.VIBRATE_MODE -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                am?.ringerMode = android.media.AudioManager.RINGER_MODE_VIBRATE
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "📳 Phone switched to Vibrate Mode",
                    speechResponse = "Phone set to vibrate mode.",
                    actionTag = "VIBRATE_MODE"
                )
            }
            MaxFastIntentType.ENABLE_VOICE_LOCK -> {
                com.example.system.VoiceBiometricManager.getInstance(context).setVoiceLockEnabled(true)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔒 **Voice-Lock Enabled**: Only your enrolled voice will trigger phone actions.",
                    speechResponse = "Voice-Lock enabled.",
                    actionTag = "VOICE_LOCK_ON"
                )
            }
            MaxFastIntentType.DISABLE_VOICE_LOCK -> {
                com.example.system.VoiceBiometricManager.getInstance(context).setVoiceLockEnabled(false)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔓 **Voice-Lock Disabled**: Open access mode active.",
                    speechResponse = "Voice-Lock disabled.",
                    actionTag = "VOICE_LOCK_OFF"
                )
            }
            MaxFastIntentType.SPEAK_FASTER -> {
                voiceCoordinator.ttsSynthesizer.speechRate = 1.25f
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "⚡ TTS Speech Rate set to 1.25x",
                    speechResponse = "I will speak faster from now on.",
                    actionTag = "SPEAK_FASTER"
                )
            }
            MaxFastIntentType.SPEAK_SLOWER -> {
                voiceCoordinator.ttsSynthesizer.speechRate = 0.85f
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🐢 TTS Speech Rate set to 0.85x",
                    speechResponse = "I will speak more slowly.",
                    actionTag = "SPEAK_SLOWER"
                )
            }
            MaxFastIntentType.GET_VOICE_STATUS -> {
                val phrase = voiceCoordinator.getCustomWakePhrase()
                val locked = com.example.system.VoiceBiometricManager.getInstance(context).isVoiceLockEnabled.value
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🎙️ Wake phrase is **\"$phrase\"**. Voice-Lock is **${if (locked) "ACTIVE" else "OFF"}**.",
                    speechResponse = "Wake phrase is $phrase. Voice-Lock is ${if (locked) "active" else "off"}.",
                    actionTag = "VOICE_STATUS"
                )
            }
            MaxFastIntentType.START_FOCUS_MODE -> {
                val mins = fastResult.value?.toLongOrNull() ?: 30L
                val defaultDistractions = listOf(
                    "com.instagram.android", "com.google.android.youtube", "com.twitter.android"
                )
                com.example.system.AppUsageManager.startFocusMode(context, mins, defaultDistractions)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🎯 **Focus Mode Started**: Blocking social apps for $mins minutes.",
                    speechResponse = "Focus mode started for $mins minutes.",
                    actionTag = "FOCUS_MODE"
                )
            }
            MaxFastIntentType.STOP_FOCUS_MODE -> {
                com.example.system.AppUsageManager.stopFocusMode()
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔓 **Focus Mode Ended**: App restrictions lifted.",
                    speechResponse = "Focus mode turned off.",
                    actionTag = "FOCUS_MODE_STOPPED"
                )
            }
            MaxFastIntentType.SCREEN_TIME_REPORT -> {
                val report = com.example.system.AppUsageManager.getScreenTimeReport(context)
                phoneController.hapticTick()
                val speech = if (languageTag.startsWith("hi")) report.speechSummaryHi else report.speechSummaryEn
                val topAppsText = report.topApps.take(3).joinToString("\n") { "• ${it.appName}: ${it.formattedDuration}" }
                MaxToolResult(
                    success = true,
                    output = "📊 **Screen Time**: ${report.formattedTotalTime}\n$topAppsText",
                    speechResponse = speech,
                    actionTag = "SCREEN_TIME"
                )
            }
            MaxFastIntentType.SHARE_LAST_SCREENSHOT -> {
                phoneController.hapticTick()
                val screenshots = com.example.system.InshakeFileManager.findFiles(
                    context = context,
                    category = com.example.system.FileCategory.SCREENSHOT,
                    recency = "RECENT",
                    limit = 1
                )
                val lastScreenshot = screenshots.firstOrNull()
                if (lastScreenshot != null) {
                    val (shareSuccess, _) = com.example.system.InshakeFileManager.sendFile(
                        context = context,
                        fileItem = lastScreenshot,
                        targetApp = "com.whatsapp"
                    )
                    MaxToolResult(
                        success = shareSuccess,
                        output = "📸 **Latest Screenshot**: ${lastScreenshot.displayName} (${lastScreenshot.formattedSize})\nOpened in WhatsApp.",
                        speechResponse = "Sending your latest screenshot on WhatsApp.",
                        actionTag = "SHARE_SCREENSHOT"
                    )
                } else {
                    MaxToolResult(
                        success = false,
                        output = "⚠️ No recent screenshot found in storage.",
                        speechResponse = "No recent screenshot found.",
                        actionTag = "SHARE_SCREENSHOT"
                    )
                }
            }
            MaxFastIntentType.CAMERA_VISION_QUERY -> {
                val q = fastResult.target ?: "What do you see?"
                phoneController.hapticTick()
                val camRes = com.example.system.CameraVisionTool.getInstance(context).execute(mapOf("question" to q, "camera_facing" to "back"))
                MaxToolResult(
                    success = camRes.success,
                    output = "👁️ ${camRes.output}",
                    speechResponse = camRes.output,
                    actionTag = "CAMERA_VISION"
                )
            }
            MaxFastIntentType.ORCHESTRATE_IMAGE -> {
                val prompt = fastResult.target ?: "futuristic landscape"
                phoneController.hapticTick()
                val imgRes = com.example.data.api.GeminiImageService.generateImage(prompt)
                val isSuccess = imgRes.isSuccess
                val speech = if (isSuccess) "Generated image inline for $prompt." else "Image generation failed."
                MaxToolResult(
                    success = isSuccess,
                    output = if (isSuccess) "🎨 **Image Generated Inline**: \"$prompt\"" else "⚠️ Could not generate image.",
                    speechResponse = speech,
                    actionTag = "ORCHESTRATE_IMAGE"
                )
            }
            MaxFastIntentType.ORCHESTRATE_CODE -> {
                val idea = fastResult.target ?: "Android utility"
                phoneController.hapticTick()
                val codeRes = com.example.data.api.AICoderStudioService().generateProject(idea)
                val isSuccess = codeRes.isSuccess
                val speech = if (isSuccess) "Architecture and source files generated for $idea." else "Code generation failed."
                MaxToolResult(
                    success = isSuccess,
                    output = if (isSuccess) "💻 **AI Coder Solution Ready**: \"$idea\"" else "⚠️ Code generation failed.",
                    speechResponse = speech,
                    actionTag = "ORCHESTRATE_CODE"
                )
            }
            MaxFastIntentType.ORCHESTRATE_VIDEO -> {
                val topic = fastResult.target ?: "futuristic cinematic scene"
                phoneController.hapticTick()
                val scenePlanner = com.example.system.max.video.MaxScenePlannerAndReviewEngine.getInstance(context)
                val plan = scenePlanner.planVideoScenes(topic)

                val charSummary = if (plan.charactersInvolved.isNotEmpty()) {
                    "• **Consistent Characters**: ${plan.charactersInvolved.joinToString(", ")}"
                } else "• **Style**: ${plan.stylePreset.displayName}"

                val scenesSummary = plan.scenes.joinToString("\n") { scene ->
                    "  🎬 **Scene ${scene.sceneNumber}**: ${scene.title}\n     • Visual: ${scene.visualPrompt.take(120)}...\n     • Camera: ${scene.cameraMovement} | Duration: ${scene.durationSec}s\n     • Narration: \"${scene.narrationText}\""
                }

                val output = """
                    🎬 **Pre-Render Video Scene Plan Ready (Phase 5 Review)**:
                    • **Project Title**: ${plan.title}
                    $charSummary
                    • **Total Duration**: ${plan.totalDurationSec}s | **Scenes**: ${plan.scenes.size}
                    
                    $scenesSummary
                    
                    ✨ *Character consistency anchors and preview thumbnails generated. Tap **Approve & Render** to initiate Veo 3.1 video synthesis.*
                """.trimIndent()

                val speech = "Maine ${plan.scenes.size} scenes ka plan aur character anchors taiyar kar diye hain for $topic. Review karke render approve kijiye."
                MaxToolResult(
                    success = true,
                    output = output,
                    speechResponse = speech,
                    actionTag = "ORCHESTRATE_VIDEO"
                )
            }
            MaxFastIntentType.ENABLE_RECEPTIONIST -> {
                MaxAiReceptionistController.setReceptionistEnabled(true)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🎙️ **AI Receptionist Enabled**: Will answer incoming calls with TTS and speakerphone.",
                    speechResponse = "AI Receptionist mode enabled.",
                    actionTag = "RECEPTIONIST_ON"
                )
            }
            MaxFastIntentType.DISABLE_RECEPTIONIST -> {
                MaxAiReceptionistController.setReceptionistEnabled(false)
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔕 **AI Receptionist Disabled**.",
                    speechResponse = "AI Receptionist turned off.",
                    actionTag = "RECEPTIONIST_OFF"
                )
            }
            MaxFastIntentType.NORMAL_SOUND_MODE -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                am?.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
                phoneController.hapticTick()
                MaxToolResult(
                    success = true,
                    output = "🔔 Phone switched to Normal Sound Mode",
                    speechResponse = "Phone set to normal sound mode.",
                    actionTag = "NORMAL_MODE"
                )
            }
            MaxFastIntentType.QUERY_TIME -> {
                val now = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                MaxToolResult(
                    success = true,
                    output = "🕒 Current Time: $now",
                    speechResponse = "The time is $now.",
                    actionTag = "QUERY_TIME"
                )
            }
            MaxFastIntentType.QUERY_BATTERY -> {
                val status = phoneController.getBatteryInfo().first
                MaxToolResult(
                    success = true,
                    output = "🔋 Battery: $status%",
                    speechResponse = "Battery is at $status percent.",
                    actionTag = "QUERY_BATTERY"
                )
            }
            else -> {
                MaxToolResult(
                    success = true,
                    output = reply,
                    speechResponse = reply,
                    actionTag = "FAST_PATH"
                )
            }
        }
    }

    private fun findRegisteredToolForPrompt(prompt: String): MaxTool? {
        val lower = prompt.lowercase().trim()
        for (tool in MaxToolRegistry.getAllTools()) {
            if (lower.contains(tool.name.lowercase())) {
                return tool
            }
        }
        return null
    }

    /**
     * Direct execution of a registered tool by name and parameters (for Routines & Multi-step Plans).
     */
    suspend fun executeSingleToolDirect(
        toolName: String,
        parameters: Map<String, Any> = emptyMap()
    ): MaxToolResult {
        val tool = MaxToolRegistry.getTool(toolName)
            ?: return MaxToolResult(
                success = false,
                output = "Tool '$toolName' is not registered.",
                speechResponse = "Tool '$toolName' is missing.",
                actionTag = "TOOL_NOT_FOUND"
            )

        val execContext = MaxExecutionContext(
            context = context,
            callerVoiceVerified = true,
            languageCode = "en-IN"
        )

        val result = tool.execute(parameters, execContext)
        MaxActionAuditManager.recordAction(
            context = context,
            toolName = tool.name,
            resultOutput = result.output,
            isSuccess = result.success,
            isConfirmed = true,
            riskLevel = tool.riskLevel.name,
            isTainted = taintManager.isTainted.value
        )
        return result
    }

    /**
     * Emergency Kill Switch.
     */
    fun triggerEmergencyKillSwitch() {
        ScreenAutomationTracker.cancelAllAutomations("Hardware/Voice Kill Switch")
        InshakeAccessibilityService.performGlobalHome()
        voiceCoordinator.ttsSynthesizer.stop()
        taintManager.resetTaint("Emergency Kill Switch Triggered")
        phoneController.hapticTick()
        speechNarrator("Emergency stop executed. All actions and audio terminated.", "en-IN")
        MaxActionAuditManager.recordAction(
            context = context,
            toolName = "emergency_kill_switch",
            resultOutput = "Hardware/Voice kill switch triggered: all operations cancelled and taint cleared.",
            isSuccess = true,
            isConfirmed = true,
            riskLevel = "HIGH",
            isTainted = false
        )
    }
}
