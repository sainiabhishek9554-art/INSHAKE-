package com.example.ui.screens

import com.example.ui.components.MaxMainScreenControlHub
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.filled.Timeline
import com.example.ui.components.ImfGlobalTelemetryVisualizer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import com.example.system.UsbConnectionState
import com.example.system.UsbVsCodeBridge
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.foundation.text.selection.SelectionContainer
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VolumeOff
import com.example.data.model.CouncilTopicCategory
import com.example.data.model.CouncilDialogueTurn
import com.example.data.model.AiAgentPersona
import com.example.system.DefaultAssistantManager
import com.example.ui.components.CalendarCard
import com.example.ui.components.WeatherCard
import com.example.ui.components.AiGeneratedImageBubble
import com.example.ui.components.SearchCitationsBubble
import com.example.ui.components.GoogleMapBubbleCard
import com.example.ui.components.QuantumImageStudioDialog
import com.example.ui.components.PersonalScheduleCard
import com.example.ui.components.AlarmCard
import com.example.ui.components.ScreenAutomationDashboardCard
import com.example.ui.components.SelfHealingCard
import com.example.ui.components.WorkspaceFilesCard
import com.example.ui.components.CodeRunnerCard
import com.example.ui.components.ProjectCard
import com.example.ui.components.AiSelfEvolutionCard
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.WakeWordDiagnosticCard
import com.example.system.WakeWordService
import com.example.system.FloatModeManager
import com.example.ui.components.SuggestedReplyCard
import com.example.ui.components.RecentNotificationsTriageModal
import com.example.ui.components.PermissionBrokerDialog
import com.example.ui.components.BackgroundActivityLogDialog
import com.example.ui.components.OemBatteryGuideDialog
import com.example.system.PermissionBroker
import com.example.system.InshakeSiriGlowOverlayManager
import com.example.ui.components.OrbVisualState
import com.example.ui.components.SplitScreenAiDebateView
import com.example.ui.components.GeminiLiveDuplexHudDialog
import com.example.ui.components.MaxFrontierAiMatrixDialog
import com.example.ui.components.AmbientPredictiveInterventionCard
import com.example.system.NotificationTriageManager
import com.example.ui.components.RagRelevanceMetricsCard
import com.example.ui.components.DecisionPlanCard
import com.example.ui.components.SuggestionCard
import com.example.ui.components.DecisionRationaleCard
import com.example.ui.components.AttachmentPreviewBanner
import com.example.ui.components.CyberUploadSourceDialog
import com.example.data.model.MediaAttachmentHelper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material.icons.filled.Collections
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.example.data.model.AiCapabilityParser
import com.example.data.model.AiModelOption
import com.example.ui.components.AiModelSelectionDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.repository.LanguageRepository
import com.example.ui.InshakeViewModel
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.CreateRoutineReminderDialog
import com.example.ui.components.HologramOrb
import com.example.ui.components.HolographicBridgeStatusHud
import com.example.ui.components.NeonBadge
import com.example.ui.components.QuickActionChip
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import com.example.ui.components.GeminiLiveDuplexHudDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatVoiceScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.messages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val isFlowMode by viewModel.isFlowModeActive.collectAsState()
    val isFloatingServiceRunning by viewModel.isFloatingServiceRunning.collectAsState()
    val isListening by viewModel.voiceManager.isListening.collectAsState()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsState()
    val isBargeInActive by viewModel.isBargeInActive.collectAsState()
    val isAecSupported by viewModel.isAecSupported.collectAsState()
    val audioLevel by viewModel.voiceManager.rmsAudioLevel.collectAsState()
    val recognizedText by viewModel.voiceManager.recognizedText.collectAsState()
    val voiceTriggerStatus by viewModel.voiceManager.lastVoiceTriggerStatus.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val phoneStatus by viewModel.phoneStatus.collectAsState()
    val isImfTelemetryExpanded by viewModel.isImfTelemetryExpanded.collectAsState()
    val isSyncingTelemetry by viewModel.isSyncingLiveTelemetry.collectAsState()
    val liveTelemetrySyncStatus by viewModel.liveTelemetrySyncStatus.collectAsState()
    val isSearchGroundingEnabled by viewModel.isGoogleSearchGroundingEnabled.collectAsState()
    val isImageStudioOpen by viewModel.isImageStudioOpen.collectAsState()
    val stagedImageForEdit by viewModel.stagedImageForEdit.collectAsState()
    val isGeneratingImage by viewModel.isGeneratingImage.collectAsState()
    val aiKnowledgeVersion by viewModel.aiKnowledgeVersion.collectAsState()
    val ingestedFilesCount by viewModel.ingestedFilesCount.collectAsState()
    val pendingAttachment by viewModel.pendingAttachment.collectAsState()
    val isCreateRoutineOpen by viewModel.isCreateRoutineOpen.collectAsState()
    val isForegroundServiceRunning by viewModel.isForegroundServiceRunning.collectAsState()
    val suggestedReplies by viewModel.suggestedReplies.collectAsState()
    val backgroundActivityLogs by viewModel.backgroundActivityLogs.collectAsState()
    val activePermissionPrompt by viewModel.activePermissionPrompt.collectAsState()
    val todayWeather by viewModel.todayWeatherState.collectAsState()
    val nextEvent by viewModel.nextUpcomingEvent.collectAsState()
    val modelSwitchToast by viewModel.modelSwitchToastMessage.collectAsState()
    val preferredModelOption by viewModel.preferredAiModelOption.collectAsState()
    val activeAiModel by viewModel.activeAiModel.collectAsState()
    val isFastThinkingMode by viewModel.isFastThinkingMode.collectAsState()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var inputState by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var isUploadSourceDialogOpen by remember { mutableStateOf(false) }
    var showAllLanguagesModal by remember { mutableStateOf(false) }
    var showQuickOptionsModal by remember { mutableStateOf(false) }
    var showModelSelectionDialog by remember { mutableStateOf(false) }
    var showBackgroundLogModal by remember { mutableStateOf(false) }
    var showOemBatteryModal by remember { mutableStateOf(false) }
    var showNotificationsTriageModal by remember { mutableStateOf(false) }
    var showWakeWordDiagnosticsDialog by remember { mutableStateOf(false) }
    var isWeatherChipExpanded by remember { mutableStateOf(false) }
    var isNextEventChipExpanded by remember { mutableStateOf(false) }
    var isMultiAiChatExpanded by remember { mutableStateOf(false) }
    var isMultiAiSplitScreenMode by remember { mutableStateOf(true) }
    var showGeminiLiveDuplexDialog by remember { mutableStateOf(false) }
    var showFrontierAiMatrixDialog by remember { mutableStateOf(false) }
    var showForensicTargetModal by remember { mutableStateOf(false) }
    var multiAiInterveneText by remember { mutableStateOf("") }
    val isDefaultAssistant = remember { DefaultAssistantManager.isDefaultAssistant(context) }
    var showDefaultAssistantBanner by remember { mutableStateOf(!isDefaultAssistant) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "Permission granted", Toast.LENGTH_SHORT).show()
        }
    }

    val handleSelectedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (_: Exception) {}

            Toast.makeText(context, "Scanning & attaching file...", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                try {
                    val attachment = MediaAttachmentHelper.processUri(context, uri)
                    if (attachment != null) {
                        viewModel.setPendingAttachment(attachment)
                        Toast.makeText(context, "Attached: ${attachment.fileName}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Could not parse selected file", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Upload error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handleSelectedUri
    )

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleSelectedUri
    )

    val docxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleSelectedUri
    )

    val txtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleSelectedUri
    )

    val allFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleSelectedUri
    )

    val connectionState by UsbVsCodeBridge.connectionState.collectAsState()


    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // High-Tech Cyber Wallpaper Background - Clean, Unobstructed, Attractive View
        Image(
            painter = painterResource(id = R.drawable.img_clean_main_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Refined translucent cyber scrim overlay: lets wallpaper shine through vibrantly while ensuring crisp text contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CyberBlack.copy(alpha = 0.35f),
                            CyberBlack.copy(alpha = 0.45f),
                            CyberBlack.copy(alpha = 0.68f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Sleek Floating Compact Top Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                color = CyberDarkSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Logo & Master Status
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HologramOrb(
                            isListening = isListening,
                            isSpeaking = isSpeaking,
                            isThinking = isThinking,
                            audioLevel = audioLevel,
                            size = 32.dp,
                            onClick = { viewModel.triggerMic() }
                        )
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "INSHAKE",
                                    color = NeonCyan,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSpeaking || isListening) NeonEmerald else NeonCyan)
                                )
                            }
                            Text(
                                text = "${selectedLang.flagOrIcon} ${selectedLang.name.take(12)}",
                                color = CyberTextSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Compact Action Icons Row: Float Over All Apps, Flow Mode, Float HUD, All Languages, Options
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. FLOAT OVER ALL APPS (System Overlay with Golden Radar)
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = {
                                    viewModel.toggleFloatService(context)
                                    viewModel.phoneController.hapticTick()
                                },
                                shape = CircleShape,
                                color = if (isFloatingServiceRunning) NeonAmber.copy(alpha = 0.25f) else CyberCardSurface.copy(alpha = 0.8f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isFloatingServiceRunning) NeonAmber else CyberCardBorder
                                ),
                                modifier = Modifier
                                    .testTag("float_overlay_service_switch")
                                    .testTag("icon_float_all_apps")
                                    .size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = "Float Over All Apps",
                                        tint = if (isFloatingServiceRunning) NeonAmber else CyberTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (isFloatingServiceRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(NeonAmber)
                                        .border(1.dp, CyberBlack, CircleShape)
                                )
                            }
                        }

                        // 2. FLOW MODE (Hands-free Voice Loop)
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = {
                                    viewModel.toggleFlowMode()
                                    viewModel.phoneController.hapticTick()
                                },
                                shape = CircleShape,
                                color = if (isFlowMode) NeonEmerald.copy(alpha = 0.25f) else CyberCardSurface.copy(alpha = 0.8f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isFlowMode) NeonEmerald else CyberCardBorder
                                ),
                                modifier = Modifier
                                    .testTag("flow_mode_switch")
                                    .testTag("icon_flow_mode")
                                    .size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Flow Mode Voice Loop",
                                        tint = if (isFlowMode) NeonEmerald else CyberTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (isFlowMode) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(NeonEmerald)
                                        .border(1.dp, CyberBlack, CircleShape)
                                )
                            }
                        }

                        // 2.5 AI COUNCIL & WEALTH (Opens Multi-Agent Council & Proposals)
                        val pendingCouncilProposals by viewModel.pendingCouncilProposals.collectAsState()
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = {
                                    viewModel.selectTab(12)
                                    viewModel.phoneController.hapticTick()
                                },
                                shape = CircleShape,
                                color = NeonPurple.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonPurple),
                                modifier = Modifier
                                    .testTag("icon_ai_council_hub")
                                    .size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = "AI Council & Wealth Hub",
                                        tint = NeonPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (pendingCouncilProposals.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(NeonAmber),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${pendingCouncilProposals.size}",
                                        color = CyberBlack,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 2.6 GEMINI MULTIMODAL LIVE DUPLEX
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = {
                                    showGeminiLiveDuplexDialog = true
                                    viewModel.phoneController.hapticTick()
                                },
                                shape = CircleShape,
                                color = NeonCyan.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier
                                    .testTag("icon_gemini_live_duplex")
                                    .size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Gemini Live Duplex",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // 2.7 FRONTIER AI MATRIX (6 Advanced Upgrades)
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = {
                                    showFrontierAiMatrixDialog = true
                                    viewModel.phoneController.hapticTick()
                                },
                                shape = CircleShape,
                                color = NeonEmerald.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonEmerald),
                                modifier = Modifier
                                    .testTag("icon_frontier_ai_matrix")
                                    .size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Frontier AI Matrix",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // 3. FLOAT HUD (HUD Window Screen)
                        Surface(
                            onClick = {
                                viewModel.setFloatMode(true)
                                viewModel.phoneController.hapticTick()
                            },
                            shape = CircleShape,
                            color = CyberCardSurface.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .testTag("open_float_mode_button")
                                .testTag("icon_float_hud")
                                .size(36.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = "Float HUD",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // 4. ALL LANGUAGES (Opens Full Language Selector)
                        Surface(
                            onClick = {
                                showAllLanguagesModal = true
                                viewModel.phoneController.hapticTick()
                            },
                            shape = CircleShape,
                            color = NeonPurple.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, NeonPurple),
                            modifier = Modifier
                                .testTag("icon_all_languages")
                                .size(36.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = selectedLang.flagOrIcon,
                                    fontSize = 16.sp
                                )
                            }
                        }

                        // 4.5 NOTIFICATION BADGE (Only shows when pending suggested replies exist)
                        if (suggestedReplies.isNotEmpty()) {
                            Surface(
                                onClick = {
                                    showNotificationsTriageModal = true
                                    viewModel.phoneController.hapticTick()
                                },
                                shape = CircleShape,
                                color = NeonEmerald.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, NeonEmerald),
                                modifier = Modifier
                                    .testTag("icon_notification_triage")
                                    .size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Notifications",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 2.dp, end = 2.dp)
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(NeonCoral),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${suggestedReplies.size}",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // 5. OPTIONS & TOOLS (Opens Quick Options Modal)
                        Surface(
                            onClick = {
                                showQuickOptionsModal = true
                                viewModel.phoneController.hapticTick()
                            },
                            shape = CircleShape,
                            color = if (showQuickOptionsModal) NeonCyan.copy(alpha = 0.28f) else CyberCardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                if (showQuickOptionsModal) NeonCyan else CyberCardBorder
                            ),
                            modifier = Modifier
                                .testTag("icon_options_menu")
                                .size(36.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Options & Tools",
                                    tint = if (showQuickOptionsModal) NeonCyan else CyberTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

        // Master Main Screen Control Hub (Gemini API Config, AI Receptionist, Voice Loop, Bio-Lock & Diagnostics)
        MaxMainScreenControlHub(
            viewModel = viewModel,
            modifier = Modifier.padding(bottom = 2.dp)
        )

        // ⚡ Autonomous AI Model Auto-Switch Notification Banner
        AnimatedVisibility(
            visible = !modelSwitchToast.isNullOrBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                shape = RoundedCornerShape(10.dp),
                color = NeonAmber.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.85f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = modelSwitchToast ?: "",
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearModelSwitchToast() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = NeonAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // 🏆 Default Assistant Setup Alert (Replaces Google Assistant)
        if (showDefaultAssistantBanner && !isDefaultAssistant) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0x3500E5FF),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Set INSHAKE as Default Assistant (Replaces Google in phone)",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { DefaultAssistantManager.requestSetAsDefaultAssistant(context) },
                            shape = RoundedCornerShape(6.dp),
                            color = NeonCyan
                        ) {
                            Text(
                                text = "ACTIVATE",
                                color = Color.Black,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { showDefaultAssistantBanner = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = CyberTextMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // 🏛️ MULTI-AGENT AI CONVERSATION & DEBATE CHAMBER
        val isCouncilDebating by viewModel.isCouncilDebating.collectAsState()
        val pendingCouncilProposals by viewModel.pendingCouncilProposals.collectAsState()
        val activeCouncilSession by viewModel.activeCouncilSession.collectAsState()
        val currentCouncilSpeaker by viewModel.currentCouncilSpeaker.collectAsState()
        val isAutoForwardCouncil by viewModel.isAutoForwardCouncilToMainAi.collectAsState()
        val speedMultiplier by viewModel.debateSpeedMultiplier.collectAsState()
        val isCouncilSpeechEnabled by viewModel.isCouncilSpeechEnabled.collectAsState()
        val councilTurns = activeCouncilSession?.turns ?: emptyList()

        LaunchedEffect(isCouncilDebating) {
            if (isCouncilDebating) {
                isMultiAiChatExpanded = true
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    1.dp,
                    if (isCouncilDebating) NeonPurple else CyberCardBorder,
                    RoundedCornerShape(12.dp)
                ),
            shape = RoundedCornerShape(12.dp),
            color = CyberDarkSurface.copy(alpha = 0.95f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Bar (Clickable to toggle expand / collapse)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isCouncilDebating) NeonPurple.copy(alpha = 0.18f) else Color(0x30140D24)
                        )
                        .clickable { isMultiAiChatExpanded = !isMultiAiChatExpanded }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isCouncilDebating) NeonPurple else NeonAmber)
                        )
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = if (isCouncilDebating) NeonPurple else NeonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = if (isCouncilDebating) "⚡ LIVE MULTI-AI CONVERSATION" else "🏛️ ALL AI CHAT & DEBATE CHAMBER",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (isCouncilDebating) "Speaker: ${currentCouncilSpeaker ?: "Deliberating..."}" else "5 Personas: BioMax • Atlas • Forge • Nexus • Prime",
                                color = if (isCouncilDebating) NeonPurple else CyberTextSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pendingCouncilProposals.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = NeonAmber.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, NeonAmber)
                            ) {
                                Text(
                                    text = "${pendingCouncilProposals.size} PROP",
                                    color = NeonAmber,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = if (isMultiAiChatExpanded) "CLOSE ▲" else "EXPAND ▼",
                            color = NeonCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Expandable Chamber Body
                AnimatedVisibility(
                    visible = isMultiAiChatExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Deck Controls: Auto-Forward Toggle, TTS, Speed, Fullscreen
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Auto-Send to Main AI:",
                                    color = CyberTextSecondary,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Switch(
                                    checked = isAutoForwardCouncil,
                                    onCheckedChange = { viewModel.setAutoForwardCouncilToMainAi(it) },
                                    modifier = Modifier.scale(0.7f),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = CyberBlack,
                                        checkedTrackColor = NeonEmerald,
                                        uncheckedTrackColor = CyberDarkSurface
                                    )
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // TTS Toggle
                                Surface(
                                    onClick = { viewModel.setCouncilSpeechEnabled(!isCouncilSpeechEnabled) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isCouncilSpeechEnabled) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                                    border = BorderStroke(1.dp, if (isCouncilSpeechEnabled) NeonCyan else CyberCardBorder)
                                ) {
                                    Icon(
                                        imageVector = if (isCouncilSpeechEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                        contentDescription = "TTS Voice",
                                        tint = if (isCouncilSpeechEnabled) NeonCyan else CyberTextMuted,
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(13.dp)
                                    )
                                }

                                // Speed Multiplier
                                Surface(
                                    onClick = {
                                        val next = when (speedMultiplier) {
                                            1.0f -> 1.5f
                                            1.5f -> 2.0f
                                            else -> 1.0f
                                        }
                                        viewModel.setDebateSpeedMultiplier(next)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyberDarkSurface,
                                    border = BorderStroke(1.dp, CyberCardBorder)
                                ) {
                                    Text(
                                        text = "${speedMultiplier}x",
                                        color = NeonAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                // Split Screen vs Stream View Mode Switcher
                                Surface(
                                    onClick = { isMultiAiSplitScreenMode = !isMultiAiSplitScreenMode },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isMultiAiSplitScreenMode) NeonPurple.copy(alpha = 0.25f) else CyberDarkSurface,
                                    border = BorderStroke(1.dp, if (isMultiAiSplitScreenMode) NeonPurple else CyberCardBorder)
                                ) {
                                    Text(
                                        text = if (isMultiAiSplitScreenMode) "◫ SPLIT-SCREEN" else "📋 STREAM",
                                        color = if (isMultiAiSplitScreenMode) Color.White else CyberTextSecondary,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                // Fullscreen Switch
                                Surface(
                                    onClick = { viewModel.selectTab(12) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = NeonPurple.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NeonPurple)
                                ) {
                                    Text(
                                        text = "FULL DECK ➔",
                                        color = NeonPurple,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Debate Category Quick Starters
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { viewModel.startAiCouncilMeeting(CouncilTopicCategory.PROFITABLE_VENTURE) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x30FFB300),
                                border = BorderStroke(1.dp, NeonAmber)
                            ) {
                                Text(
                                    text = "💰 Wealth Arbitrage",
                                    color = NeonAmber,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { viewModel.startAiCouncilMeeting(CouncilTopicCategory.HEALTH_LONGEVITY) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x3000E676),
                                border = BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Text(
                                    text = "🧬 Bio-Health & Sleep",
                                    color = NeonEmerald,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { viewModel.startAiCouncilMeeting(CouncilTopicCategory.PROFITABLE_VENTURE, "Develop the most scalable serverless venture and automated software infrastructure.") },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x3000E5FF),
                                border = BorderStroke(1.dp, NeonCyan)
                            ) {
                                Text(
                                    text = "🚀 Tech Architecture",
                                    color = NeonCyan,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { viewModel.startAiCouncilMeeting(CouncilTopicCategory.HOLISTIC_LIFE_MATRIX) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x309D4EDD),
                                border = BorderStroke(1.dp, NeonPurple)
                            ) {
                                Text(
                                    text = "🛡️ Feasibility Audit",
                                    color = NeonPurple,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Live Multi-AI Debate Chamber (Split-Screen or Stream Feed)
                        if (isMultiAiSplitScreenMode) {
                            SplitScreenAiDebateView(
                                turns = councilTurns,
                                isDeliberating = isCouncilDebating,
                                currentSpeaker = currentCouncilSpeaker,
                                onSendTurnToMainAi = { turn ->
                                    viewModel.sendCouncilDialogueTurnToMainAi(turn)
                                    Toast.makeText(context, "Transmitted to Main AI screen! ✅", Toast.LENGTH_SHORT).show()
                                },
                                onSpeakTurn = { text ->
                                    viewModel.voiceManager.speak(text, selectedLang.ttsLocaleTag)
                                },
                                onIntervene = { text ->
                                    viewModel.interveneInCouncilDebate(text)
                                },
                                isEmbeddedInChat = true
                            )
                        } else if (councilTurns.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = CyberBlack.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "Tap any topic above or type a mandate below to initiate an autonomous conversation between all AI personas.",
                                    color = CyberTextMuted,
                                    fontSize = 10.5.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    modifier = Modifier.padding(12.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(councilTurns) { turn ->
                                    val speakerColor = Color(turn.speakerColorHex)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = CyberBlack.copy(alpha = 0.75f),
                                        border = BorderStroke(1.dp, speakerColor.copy(alpha = 0.5f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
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
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(speakerColor)
                                                    )
                                                    Text(
                                                        text = turn.speakerName,
                                                        color = speakerColor,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                    Text(
                                                        text = "• ${turn.speakerRole}",
                                                        color = CyberTextSecondary,
                                                        fontSize = 9.sp
                                                    )
                                                }

                                                // Direct Send to Main AI Screen Button
                                                Surface(
                                                    onClick = {
                                                        viewModel.sendCouncilDialogueTurnToMainAi(turn)
                                                        Toast.makeText(context, "Transmitted to Main AI screen! ✅", Toast.LENGTH_SHORT).show()
                                                    },
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = NeonCyan.copy(alpha = 0.15f),
                                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Send,
                                                            contentDescription = "Send to Main AI",
                                                            tint = NeonCyan,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Text(
                                                            text = "SEND TO MAIN AI",
                                                            color = NeonCyan,
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = turn.messageText,
                                                color = CyberTextPrimary,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )

                                            if (!turn.keyTakeaway.isNullOrBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = speakerColor.copy(alpha = 0.12f),
                                                    border = BorderStroke(0.5.dp, speakerColor.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "💡 Takeaway: ${turn.keyTakeaway}",
                                                        color = speakerColor,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Boss Intervene Text Input Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = multiAiInterveneText,
                                onValueChange = { multiAiInterveneText = it },
                                placeholder = {
                                    Text(
                                        "Intervene or give mandate to all AIs...",
                                        color = CyberTextMuted,
                                        fontSize = 11.sp
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = CyberCardBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = CyberBlack,
                                    unfocusedContainerColor = CyberBlack
                                ),
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    if (multiAiInterveneText.isNotBlank()) {
                                        viewModel.interveneInCouncilDebate(multiAiInterveneText)
                                        multiAiInterveneText = ""
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Send Mandate", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Persistent Affordance Chips: Today's Weather & Next Event
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. TODAY'S WEATHER CHIP (Refreshes automatically, expands inline on tap)
            val curWeather = todayWeather?.current
            Surface(
                onClick = {
                    viewModel.phoneController.hapticTick()
                    isWeatherChipExpanded = !isWeatherChipExpanded
                    if (isWeatherChipExpanded) isNextEventChipExpanded = false
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chip_today_weather"),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, if (isWeatherChipExpanded) NeonAmber else NeonAmber.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = curWeather?.iconSymbol ?: "☀️",
                        fontSize = 16.sp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (todayWeather != null) "${curWeather?.temperatureC?.toInt()}°C • ${curWeather?.conditionText?.take(10)}" else "Weather Loading...",
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (todayWeather != null) "💧 ${curWeather?.rainProbabilityPercent}% Rain • ${todayWeather?.cityName?.take(12)}" else "Tap to expand",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // 2. NEXT EVENT CHIP (Refreshes on ContentObserver, expands inline on tap)
            Surface(
                onClick = {
                    viewModel.phoneController.hapticTick()
                    isNextEventChipExpanded = !isNextEventChipExpanded
                    if (isNextEventChipExpanded) isWeatherChipExpanded = false
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chip_next_event"),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, if (isNextEventChipExpanded) NeonCyan else NeonCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Next Event",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nextEvent != null) nextEvent!!.title.take(14) else "No Events",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (nextEvent != null) nextEvent!!.formattedTime else "Tap to expand schedule",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Inline Expandable Panels for Persistent Chips
        AnimatedVisibility(
            visible = isWeatherChipExpanded && todayWeather != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🌤️ LIVE WEATHER INTELLIGENCE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonAmber,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(
                        onClick = { isWeatherChipExpanded = false },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Collapse Weather",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                todayWeather?.let { WeatherCard(cardData = it) }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { viewModel.refreshWeather() },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🔄 Refresh", fontSize = 11.sp, color = NeonAmber)
                    }
                    Button(
                        onClick = {
                            isWeatherChipExpanded = false
                            viewModel.handleUserMessage("do I need an umbrella today")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("☔ Umbrella Check", fontSize = 11.sp, color = NeonAmber)
                    }
                    Button(
                        onClick = {
                            isWeatherChipExpanded = false
                            viewModel.handleUserMessage("what's the weather this weekend")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📅 7-Day Forecast", fontSize = 11.sp, color = NeonAmber)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isNextEventChipExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val todayEvents by viewModel.todayCalendarEvents.collectAsState()
            val calendarCardData = remember(nextEvent, todayEvents) {
                val events = if (todayEvents.isNotEmpty()) todayEvents else if (nextEvent != null) listOf(nextEvent!!) else emptyList()
                com.example.data.model.CalendarCardData(
                    title = "📅 Native Calendar Sync",
                    actionType = "LIST",
                    confirmationMessage = if (events.isNotEmpty()) "Loaded ${events.size} event(s) from device calendar" else "No events scheduled for today",
                    events = events,
                    isSuccess = true
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📅 ON-DEVICE SCHEDULE MATRIX",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(
                        onClick = { isNextEventChipExpanded = false },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Collapse Calendar",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                CalendarCard(
                    cardData = calendarCardData,
                    onEventClick = {},
                    onFreeSlotClick = {}
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { viewModel.refreshCalendar() },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🔄 Sync", fontSize = 11.sp, color = NeonCyan)
                    }
                    Button(
                        onClick = {
                            isNextEventChipExpanded = false
                            viewModel.handleUserMessage("am I free Thursday afternoon")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🕒 Free Slots", fontSize = 11.sp, color = NeonCyan)
                    }
                    Button(
                        onClick = {
                            isNextEventChipExpanded = false
                            viewModel.handleUserMessage("will it rain during my 5pm meeting")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🌧️ Rain Check", fontSize = 11.sp, color = NeonCyan)
                    }
                }
            }
        }

        // Live Screen Automation Pipeline Status & Emergency Cancel Dashboard
        val activeAutomationTask by viewModel.activeScreenAutomationTask.collectAsState()
        AnimatedVisibility(
            visible = activeAutomationTask != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                ScreenAutomationDashboardCard(
                    onCancelAll = { viewModel.cancelAllScreenAutomations() },
                    onDismiss = { com.example.system.social.ScreenAutomationTracker.clearCurrentTask() }
                )
            }
        }

        // Proactive Pattern-Based Suggestions Banner
        val patternSuggestions by viewModel.pendingPatternSuggestions.collectAsState()
        AnimatedVisibility(
            visible = patternSuggestions.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                patternSuggestions.forEach { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "💡 PROACTIVE SUGGESTION: ${suggestion.title}",
                                    color = NeonAmber,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                IconButton(
                                    onClick = { viewModel.declinePatternSuggestion(suggestion.id) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Decline", tint = CyberTextMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = suggestion.suggestionPrompt,
                                color = CyberTextPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.declinePatternSuggestion(suggestion.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.5.dp, CyberTextMuted),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberTextMuted),
                                    modifier = Modifier.height(28.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("No Thanks", fontSize = 10.sp)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = { viewModel.acceptPatternSuggestion(suggestion.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                    modifier = Modifier.height(28.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                ) {
                                    Text("Create Automation", fontSize = 10.sp, color = CyberBlack, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phase 5 Video Engine: Inline Scene Review & Live Synthesis Progress Card
        val isGeneratingVideo by viewModel.isGeneratingVideo.collectAsState()
        val videoProgressStep by viewModel.videoProgressStep.collectAsState()
        val videoProgressFraction by viewModel.videoProgressFraction.collectAsState()
        val currentVideoProject by viewModel.currentVideoProject.collectAsState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
        ) {
            com.example.ui.components.MaxInlineVideoReviewCard(
                planner = viewModel.videoScenePlanner,
                isGenerating = isGeneratingVideo,
                progressStep = videoProgressStep,
                progressFraction = videoProgressFraction,
                currentVideo = currentVideoProject,
                onApproveAndRender = { viewModel.approveAndRenderCurrentScenePlan() },
                onNavigateToStudio = { /* stays inline */ }
            )
        }

        // Messages Conversation Stream (Main screen is completely clean and free)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && !isThinking) {
                // Empty state greeting
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    HologramOrb(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = isThinking,
                        audioLevel = audioLevel,
                        size = 120.dp,
                        onClick = { viewModel.triggerMic() }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "INSHAKE NEURAL CORE ONLINE",
                        color = NeonCyan,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "I am your omniscient Android cyber controller. Tap Mic or enable Flow Mode to talk in Haryanvi, UP, Punjabi, Bhojpuri, English, and more.",
                        color = CyberTextSecondary,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Surface(
                            onClick = { viewModel.handleUserMessage("Ram Ram bhai! Aaj ka kya plan hai?") },
                            shape = RoundedCornerShape(16.dp),
                            color = CyberCardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "🌾 Ram Ram bhai!",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            onClick = { viewModel.handleUserMessage("Set an alarm for 7:00 AM tomorrow") },
                            shape = RoundedCornerShape(16.dp),
                            color = CyberCardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "⏰ Set 7 AM Alarm",
                                color = NeonPurple,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            onClick = { viewModel.openCreateRoutineDialog() },
                            shape = RoundedCornerShape(16.dp),
                            color = CyberCardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "⚡ Create Routine",
                                color = NeonAmber,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        MessageItemBubble(
                            message = msg,
                            onSpeak = { viewModel.voiceManager.speak(msg.text, selectedLang.ttsLocaleTag) },
                            onSaveImage = { b64, cap -> viewModel.saveImageToGallery(context, b64, cap) },
                            onEditImage = { b64 -> viewModel.stageImageForEdit(b64) },
                            onNavigateInApp = { viewModel.selectTab(9) },
                            onToggleScheduleTask = { taskId, completed ->
                                viewModel.toggleScheduleItemComplete(taskId, completed)
                            },
                            onToggleAlarm = { alarmId, enabled ->
                                viewModel.toggleAlarm(alarmId, enabled)
                            },
                            onDeleteAlarm = { alarmId ->
                                viewModel.deleteAlarm(alarmId)
                            },
                            onRunSelfHealing = {
                                viewModel.handleUserMessage("self healing auto fix")
                            },
                            onRunWorkspaceFile = { fileName ->
                                viewModel.handleUserMessage("run script $fileName")
                            },
                            onRunCodeSnippet = { code, lang ->
                                viewModel.viewModelScope.launch {
                                    viewModel.handleCodeGenerationAndRun(code, lang)
                                }
                            },
                            onRunProjectPipeline = { projectId ->
                                viewModel.viewModelScope.launch {
                                    viewModel.handleProjectPipelineRun(projectId)
                                }
                            },
                            onDownloadProjectZip = {
                                val proj = viewModel.activeGeneratedProject.value
                                if (proj != null) {
                                    viewModel.saveProjectZip(context, proj)
                                } else {
                                    viewModel.handleUserMessage("Export project zip")
                                }
                            },
                            onOpenCoderStudio = {
                                viewModel.selectTab(11) // Switch to AI Coder Studio tab
                            },
                            onRerunEvolution = {
                                viewModel.handleUserMessage("Update my AI with self-editing scaffolding, AutoML and fine-tuning")
                            },
                            onResetEvolutionBaseline = {
                                viewModel.selfEvolutionEngine.resetToBaselineScaffolding()
                                viewModel.handleUserMessage("Baseline prompts reset ho gaye hain status batao")
                            },
                            onToggleDecisionItem = { msgId, itemId, isChecked ->
                                viewModel.toggleDecisionChecklistItem(msgId, itemId, isChecked)
                            },
                            onDecisionQuickAction = { actionType, payload ->
                                viewModel.handleDecisionQuickAction(actionType, payload)
                            },
                            onFeedback = { isPositive ->
                                viewModel.submitMessageFeedback(msg.id, isPositive, msg.text)
                            },
                            onOpenAiCouncil = {
                                viewModel.selectTab(12)
                            }
                        )
                    }

                    if (isThinking) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CyberCardSurface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = NeonPurple,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "INSHAKE neural brain synthesizing...",
                                            color = CyberTextSecondary,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Audio Waveform & Speech status bar
        if (isListening || isSpeaking || isFlowMode || isBargeInActive) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showWakeWordDiagnosticsDialog = true }
                    .testTag("live_audio_status_bar"),
                color = CyberDarkSurface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isBargeInActive) NeonAmber else if (isListening) NeonEmerald else if (isSpeaking) NeonCyan else NeonPurple.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isBargeInActive) Icons.Default.AutoAwesome else if (isListening) Icons.Default.Mic else if (isSpeaking) Icons.Default.VolumeUp else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isBargeInActive) NeonAmber else if (isListening) NeonEmerald else if (isSpeaking) NeonCyan else NeonPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (isBargeInActive) {
                                    "⚡ Interrupted! Listening for new command..."
                                } else if (isListening) {
                                    if (recognizedText.isNotBlank()) "🗣️ \"$recognizedText\"" else "🎙️ Listening hands-free for commands..."
                                } else if (isSpeaking) {
                                    if (isAecSupported) "🔊 INSHAKE Speaking (Interrupt by voice or tap)" else "🔊 INSHAKE Speaking (Tap mic to interrupt)"
                                } else {
                                    "✨ Hands-Free Voice Listener Armed (Tap for Diagnostics)"
                                },
                                color = if (isBargeInActive) NeonAmber else if (isListening) NeonEmerald else if (isSpeaking) NeonCyan else CyberTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = if (isBargeInActive) "AEC Full-Duplex Barge-in Triggered" else voiceTriggerStatus,
                                color = CyberTextMuted,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }

                    AudioWaveformVisualizer(
                        isListening = isListening || isBargeInActive,
                        isSpeaking = isSpeaking,
                        audioLevel = audioLevel,
                        barCount = 12
                    )
                }
            }
        }

        // Bottom Input Toolbar: Text Box, Pulse Mic Button & Load Gallery / Upload Icon
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pending Attachment Preview Banner (if user selected image/pdf/file)
                if (pendingAttachment != null) {
                    AttachmentPreviewBanner(
                        attachment = pendingAttachment!!,
                        onRemove = { viewModel.clearPendingAttachment() }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Load Gallery / Upload Files & PDFs Icon
                    IconButton(
                        onClick = { isUploadSourceDialogOpen = true },
                        modifier = Modifier
                            .testTag("chat_load_gallery_button")
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (pendingAttachment != null) NeonCyan else CyberCardSurface)
                            .border(
                                1.dp,
                                if (pendingAttachment != null) NeonCyan else NeonCyan.copy(alpha = 0.5f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = "Load Gallery & Upload Files",
                            tint = if (pendingAttachment != null) CyberBlack else NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Mic Button (Always live, tappable at all times to speak or interrupt mid-speech)
                    IconButton(
                        onClick = { viewModel.triggerMic() },
                        modifier = Modifier
                            .testTag("chat_mic_button")
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isBargeInActive -> NeonAmber
                                    isListening -> NeonEmerald
                                    isSpeaking -> CyberCardSurface
                                    else -> CyberCardSurface
                                }
                            )
                            .border(
                                1.5.dp,
                                when {
                                    isBargeInActive -> NeonAmber
                                    isListening -> NeonEmerald
                                    isSpeaking -> NeonCyan
                                    else -> NeonCyan.copy(alpha = 0.5f)
                                },
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isBargeInActive) Icons.Default.AutoAwesome else if (isListening) Icons.Default.Mic else if (isSpeaking) Icons.Default.VolumeUp else Icons.Default.Mic,
                            contentDescription = if (isSpeaking) "Interrupt AI and Speak" else if (isListening) "Stop Listening" else "Start Microphone",
                            tint = when {
                                isBargeInActive -> CyberBlack
                                isListening -> CyberBlack
                                isSpeaking -> NeonCyan
                                else -> NeonCyan
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Text Input Field
                    OutlinedTextField(
                        value = inputState,
                        onValueChange = { inputState = it },
                        placeholder = {
                            Text(
                                text = if (pendingAttachment != null) "Ask about this file or tap send to scan..." else "Ask INSHAKE or upload files...",
                                color = CyberTextMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .testTag("chat_text_input")
                            .weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberCardSurface,
                            unfocusedContainerColor = CyberCardSurface,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary
                        ),
                        maxLines = 3
                    )

                    // Send Button
                    val canSend = inputState.isNotBlank() || pendingAttachment != null
                    IconButton(
                        onClick = {
                            val attachment = pendingAttachment
                            if (attachment != null) {
                                viewModel.handleUserMessageWithAttachment(inputState, attachment)
                                inputState = ""
                            } else if (inputState.isNotBlank()) {
                                viewModel.handleUserMessage(inputState)
                                inputState = ""
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .testTag("chat_send_button")
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (canSend) NeonCyan else CyberCardSurface)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send Message",
                            tint = if (canSend) CyberBlack else CyberTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

        // Floating HUD overlay removed from main screen to give a 100% clean, unobstructed layout.
        // PC-to-Android Bridge is directly accessible via the Options menu or Bottom Nav Bridge tab.

        if (isImageStudioOpen) {
            QuantumImageStudioDialog(
                stagedImageBase64 = stagedImageForEdit,
                isGenerating = isGeneratingImage,
                onDismiss = { viewModel.setImageStudioOpen(false) },
                onGenerate = { prompt, aspect, hq ->
                    viewModel.generateImageFromPrompt(prompt, aspect, hq)
                    viewModel.setImageStudioOpen(false)
                },
                onEdit = { base64, prompt, aspect ->
                    viewModel.editImageFromPrompt(base64, prompt, aspect)
                    viewModel.setImageStudioOpen(false)
                },
                onClearStaged = { viewModel.clearStagedImage() }
            )
        }

        if (isUploadSourceDialogOpen) {
            CyberUploadSourceDialog(
                onDismiss = { isUploadSourceDialogOpen = false },
                onPickGallery = {
                    try {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    } catch (_: Exception) {
                        allFilesLauncher.launch(arrayOf("image/*", "*/*"))
                    }
                },
                onPickPdf = {
                    pdfLauncher.launch(arrayOf("application/pdf", "application/x-pdf", "application/octet-stream", "*/*"))
                },
                onPickDocx = {
                    docxLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/msword",
                            "application/octet-stream",
                            "*/*"
                        )
                    )
                },
                onPickTxt = {
                    txtLauncher.launch(
                        arrayOf(
                            "text/*",
                            "application/json",
                            "application/xml",
                            "text/plain",
                            "*/*"
                        )
                    )
                },
                onPickAllFiles = {
                    allFilesLauncher.launch(arrayOf("*/*"))
                },
                currentVersion = aiKnowledgeVersion
            )
        }

        if (showQuickOptionsModal) {
            QuickOptionsMenuModal(
                phoneStatus = phoneStatus,
                isSearchGroundingEnabled = isSearchGroundingEnabled,
                isForegroundServiceRunning = isForegroundServiceRunning,
                pendingRepliesCount = suggestedReplies.size,
                activityLogsCount = backgroundActivityLogs.size,
                onToggleForegroundService = { viewModel.toggleForegroundService() },
                onOpenKeepAliveGuide = {
                    showQuickOptionsModal = false
                    showOemBatteryModal = true
                },
                onOpenNotificationsTriage = {
                    showQuickOptionsModal = false
                    showNotificationsTriageModal = true
                },
                onOpenActivityLogs = {
                    showQuickOptionsModal = false
                    showBackgroundLogModal = true
                },
                onToggleSearchGrounding = { viewModel.toggleGoogleSearchGrounding() },
                onOpenImageStudio = {
                    showQuickOptionsModal = false
                    viewModel.setImageStudioOpen(true)
                },
                onOpenCreateRoutine = {
                    showQuickOptionsModal = false
                    viewModel.openCreateRoutineDialog()
                },
                onOpenMaps = {
                    showQuickOptionsModal = false
                    viewModel.selectTab(9)
                },
                onOpenHackerDeck = {
                    showQuickOptionsModal = false
                    viewModel.selectTab(3)
                },
                onOpenBridge = {
                    showQuickOptionsModal = false
                    viewModel.selectTab(8)
                },
                onToggleFlashlight = {
                    viewModel.phoneController.toggleFlashlight()
                    viewModel.refreshPhoneStatus()
                },
                onLaunchCamera = {
                    showQuickOptionsModal = false
                    viewModel.phoneController.launchCamera()
                },
                onLaunchDialer = {
                    showQuickOptionsModal = false
                    viewModel.phoneController.launchDialer()
                },
                onClearChat = {
                    viewModel.clearChat()
                    showQuickOptionsModal = false
                },
                onOpenForensicLocator = {
                    showQuickOptionsModal = false
                    showForensicTargetModal = true
                },
                onDismiss = { showQuickOptionsModal = false }
            )
        }

        if (showModelSelectionDialog) {
            AiModelSelectionDialog(
                selectedOption = preferredModelOption,
                activeModelId = activeAiModel,
                isFastThinkingMode = isFastThinkingMode,
                onSelectOption = { viewModel.selectAiModel(it) },
                onToggleFastThinkingMode = { viewModel.toggleFastThinkingMode() },
                onDismissRequest = { showModelSelectionDialog = false }
            )
        }

        if (showAllLanguagesModal) {
            AllLanguagesSelectorDialog(
                selectedLanguage = selectedLang,
                onSelectLanguage = { lang ->
                    viewModel.selectLanguage(lang)
                    showAllLanguagesModal = false
                },
                onDismiss = { showAllLanguagesModal = false }
            )
        }

        if (isCreateRoutineOpen) {
            CreateRoutineReminderDialog(
                onDismiss = { viewModel.closeCreateRoutineDialog() },
                onSchedule = { title, message, triggerTimestamp, timeDisplay, speakWithVoice ->
                    viewModel.scheduleRoutineReminder(
                        title = title,
                        message = message,
                        triggerTimestamp = triggerTimestamp,
                        timeDisplay = timeDisplay,
                        speakWithVoice = speakWithVoice
                    )
                }
            )
        }

        // Active Permission Broker Dialog
        activePermissionPrompt?.let { prompt ->
            PermissionBrokerDialog(
                prompt = prompt,
                onGrantAction = {
                    PermissionBroker.dismissPrompt()
                    if (prompt.permission == "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") {
                        viewModel.openNotificationListenerSettings()
                    } else if (prompt.permission == "android.settings.ACCESSIBILITY_SETTINGS") {
                        viewModel.openAccessibilitySettings()
                    } else if (prompt.permission == "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS") {
                        viewModel.openBatteryOptimizationSettings()
                    } else {
                        permissionLauncher.launch(prompt.permission)
                    }
                },
                onDismiss = {
                    PermissionBroker.dismissPrompt()
                }
            )
        }

        // Background Activity Logs Dialog ("What INSHAKE did while you were away")
        if (showBackgroundLogModal) {
            BackgroundActivityLogDialog(
                onDismiss = { showBackgroundLogModal = false }
            )
        }

        // OEM Battery Whitelist & Autostart Guide Dialog
        if (showOemBatteryModal) {
            OemBatteryGuideDialog(
                onOpenOemSettings = {
                    val opened = viewModel.openOemAutostartSettings()
                    if (!opened) {
                        viewModel.activateKeepAlive(context as? android.app.Activity)
                    }
                },
                onOpenBatteryOptSettings = {
                    viewModel.activateKeepAlive(context as? android.app.Activity)
                },
                onDismiss = { showOemBatteryModal = false }
            )
        }

        // Gemini Multimodal Live Duplex Cockpit HUD
        GeminiLiveDuplexHudDialog(
            isOpen = showGeminiLiveDuplexDialog,
            onDismiss = { showGeminiLiveDuplexDialog = false }
        )

        // All-In-One Frontier AI Matrix Dialog (6 Recommendations)
        MaxFrontierAiMatrixDialog(
            isOpen = showFrontierAiMatrixDialog,
            onDismiss = { showFrontierAiMatrixDialog = false }
        )

        // Forensic IMEI & Family Locator Dialog
        com.example.ui.components.ForensicTargetInputModal(
            isOpen = showForensicTargetModal,
            onDismiss = { showForensicTargetModal = false },
            onExecuteTracking = { mode, input, extra ->
                viewModel.executeForensicTracking(mode, input, extra)
            }
        )

        // Recent Notifications & AI Suggested Replies Modal (Clean, floating popup with cancel/hide/clear all)
        if (showNotificationsTriageModal) {
            RecentNotificationsTriageModal(
                suggestedReplies = suggestedReplies,
                onSendViaApp = { appName, recipient, text ->
                    viewModel.sendSuggestedReplyViaApp(appName, recipient, text)
                },
                onSendViaSms = { recipient, text ->
                    viewModel.sendSuggestedReplyViaSms(recipient, text)
                },
                onDismissReply = { id ->
                    viewModel.dismissSuggestedReply(id)
                },
                onDismissAll = {
                    NotificationTriageManager.clearAll()
                },
                onClose = { showNotificationsTriageModal = false }
            )
        }

        // Porcupine / Silent Wake Word Diagnostics Dialog
        if (showWakeWordDiagnosticsDialog) {
            Dialog(
                onDismissRequest = { showWakeWordDiagnosticsDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC050B14))
                        .clickable { showWakeWordDiagnosticsDialog = false }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp)
                            .clickable(enabled = false) {}
                    ) {
                        WakeWordDiagnosticCard(
                            onTestWakeTrigger = {
                                viewModel.triggerManualWakeWordTest()
                                showWakeWordDiagnosticsDialog = false
                            },
                            onRestartEngine = {
                                WakeWordService.stopServiceSafely(context)
                                WakeWordService.startServiceSafely(context)
                                FloatModeManager.returnToWakeWordListening(context)
                            },
                            onTogglePause = { viewModel.togglePauseFloatMode(context) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickToolCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(12.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = CyberTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = CyberTextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun QuickOptionsMenuModal(
    phoneStatus: com.example.system.PhoneStatus,
    isSearchGroundingEnabled: Boolean,
    isForegroundServiceRunning: Boolean,
    pendingRepliesCount: Int,
    activityLogsCount: Int,
    onToggleForegroundService: () -> Unit,
    onOpenKeepAliveGuide: () -> Unit,
    onOpenNotificationsTriage: () -> Unit,
    onOpenActivityLogs: () -> Unit,
    onToggleSearchGrounding: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenCreateRoutine: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenHackerDeck: () -> Unit,
    onOpenBridge: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onLaunchCamera: () -> Unit,
    onLaunchDialer: () -> Unit,
    onClearChat: () -> Unit,
    onOpenForensicLocator: () -> Unit,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(NeonCyan, NeonPurple, NeonCyan))
                    ),
                    RoundedCornerShape(20.dp)
                ),
            color = CyberDarkSurface.copy(alpha = 0.98f)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .padding(bottom = 44.dp)
                        .verticalScroll(scrollState)
                ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "COMMAND HUB & TOOLS",
                            color = NeonCyan,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.8.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section 0: Background Copilot & System Triage
                Text(
                    text = "ALWAYS-ON COPILOT & TRIAGE",
                    color = NeonEmerald,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = if (isForegroundServiceRunning) "Copilot [ACTIVE]" else "Copilot [PAUSED]",
                        subtitle = if (isForegroundServiceRunning) "Tap to pause" else "Tap to activate",
                        icon = Icons.Default.Security,
                        accentColor = if (isForegroundServiceRunning) NeonEmerald else CyberTextMuted,
                        onClick = onToggleForegroundService,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Keep Alive",
                        subtitle = "Battery & Autostart",
                        icon = Icons.Default.BatteryChargingFull,
                        accentColor = NeonAmber,
                        onClick = onOpenKeepAliveGuide,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = "AI Replies ($pendingRepliesCount)",
                        subtitle = if (pendingRepliesCount > 0) "Pending drafts" else "All caught up",
                        icon = Icons.Default.Notifications,
                        accentColor = if (pendingRepliesCount > 0) NeonCoral else NeonCyan,
                        onClick = onOpenNotificationsTriage,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Copilot Logs ($activityLogsCount)",
                        subtitle = "Background tasks",
                        icon = Icons.Default.Timeline,
                        accentColor = NeonPurple,
                        onClick = onOpenActivityLogs,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 1: AI & Creative
                Text(
                    text = "AI ENGINE & CREATIVE STUDIO",
                    color = NeonEmerald,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = if (isSearchGroundingEnabled) "Google Search [ON]" else "Google Search [OFF]",
                        subtitle = "Real-time web grounding",
                        icon = Icons.Default.Public,
                        accentColor = if (isSearchGroundingEnabled) NeonEmerald else CyberTextMuted,
                        onClick = onToggleSearchGrounding,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Image Studio",
                        subtitle = "AI Generation & 80s Retro",
                        icon = Icons.Default.Palette,
                        accentColor = NeonPurple,
                        onClick = onOpenImageStudio,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = "Maps & GPS",
                        subtitle = "Turn-by-turn & places",
                        icon = Icons.Default.Navigation,
                        accentColor = NeonCyan,
                        onClick = onOpenMaps,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Voice Routine",
                        subtitle = "Schedule reminders",
                        icon = Icons.Default.EventNote,
                        accentColor = NeonAmber,
                        onClick = onOpenCreateRoutine,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 2: Developer & Hardware Deck
                Text(
                    text = "TERMINAL & PC USB BRIDGE",
                    color = NeonPurple,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = "Hacker Deck",
                        subtitle = "Console, Python & Fix",
                        icon = Icons.Default.Terminal,
                        accentColor = NeonEmerald,
                        onClick = onOpenHackerDeck,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "PC USB Bridge",
                        subtitle = "VS Code adb sync & HUD",
                        icon = Icons.Default.Usb,
                        accentColor = NeonCyan,
                        onClick = onOpenBridge,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = "Theft & Family Radar",
                        subtitle = "IMEI & GPS locator",
                        icon = Icons.Default.Navigation,
                        accentColor = NeonCoral,
                        onClick = onOpenForensicLocator,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Siri Glow Edge",
                        subtitle = "Test Ambient Border",
                        icon = Icons.Default.AutoAwesome,
                        accentColor = NeonCyan,
                        onClick = {
                            InshakeSiriGlowOverlayManager.triggerDebugPreview(context, 6000L, OrbVisualState.LISTENING)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 3: Phone Quick Controls
                Text(
                    text = "PHONE QUICK HARDWARE CONTROLS",
                    color = NeonAmber,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = if (phoneStatus.isFlashlightOn) "Flashlight [ON]" else "Flashlight [OFF]",
                        subtitle = "Toggle rear LED",
                        icon = if (phoneStatus.isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        accentColor = if (phoneStatus.isFlashlightOn) NeonAmber else CyberTextMuted,
                        onClick = onToggleFlashlight,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Camera",
                        subtitle = "Snap photo / scan",
                        icon = Icons.Default.PhotoCamera,
                        accentColor = NeonCyan,
                        onClick = onLaunchCamera,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolCard(
                        title = "Phone Dialer",
                        subtitle = "Quick call keypad",
                        icon = Icons.Default.Call,
                        accentColor = NeonEmerald,
                        onClick = onLaunchDialer,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolCard(
                        title = "Clear Chat",
                        subtitle = "Reset active stream",
                        icon = Icons.Default.DeleteSweep,
                        accentColor = NeonCoral,
                        onClick = onClearChat,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Dynamic Scroll To Top / Bottom Overlay Button
                val isScrollable = scrollState.maxValue > 0
                if (isScrollable) {
                    val isAtBottom = scrollState.value >= scrollState.maxValue - 40
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    if (isAtBottom) {
                                        scrollState.animateScrollTo(0)
                                    } else {
                                        scrollState.animateScrollTo(scrollState.maxValue)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = CyberBlack.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .testTag("quick_menu_scroll_btn")
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAtBottom) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = if (isAtBottom) "Scroll to Top" else "Scroll to Bottom",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isAtBottom) "SCROLL TO TOP" else "SCROLL TO BOTTOM",
                                    color = NeonCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllLanguagesSelectorDialog(
    selectedLanguage: com.example.data.model.LanguageProfile,
    onSelectLanguage: (com.example.data.model.LanguageProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val categories = listOf("ALL", "INDIA 🇮🇳", "GLOBAL 🌐")

    val filteredLanguages = remember(searchQuery, selectedCategory) {
        LanguageRepository.supportedLanguages.filter { lang ->
            val matchesCategory = when (selectedCategory) {
                "INDIA 🇮🇳" -> lang.countryCode.equals("IN", ignoreCase = true) || lang.country.contains("India", ignoreCase = true)
                "GLOBAL 🌐" -> !lang.countryCode.equals("IN", ignoreCase = true) && !lang.country.contains("India", ignoreCase = true)
                else -> true
            }
            val matchesSearch = if (searchQuery.isBlank()) true else {
                lang.name.contains(searchQuery, ignoreCase = true) ||
                lang.region.contains(searchQuery, ignoreCase = true) ||
                lang.nativeScript.contains(searchQuery, ignoreCase = true) ||
                lang.country.contains(searchQuery, ignoreCase = true)
            }
            matchesCategory && matchesSearch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(NeonCyan, NeonPurple, NeonCyan))
                    ),
                    RoundedCornerShape(20.dp)
                ),
            color = CyberDarkSurface.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NeonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonPurple),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = NeonPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "ALL TARGET LANGUAGES",
                                color = NeonCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${LanguageRepository.supportedLanguages.size} dialects & world languages",
                                color = CyberTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_languages_input"),
                    placeholder = {
                        Text(
                            "Search Hindi, Haryanvi, UP, English...",
                            color = CyberTextMuted,
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = CyberTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        cursorColor = NeonCyan
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Category Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isCatSelected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCatSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (isCatSelected) NeonCyan else CyberCardBorder),
                            modifier = Modifier
                                .clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                color = if (isCatSelected) NeonCyan else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Languages List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredLanguages) { lang ->
                        val isSelected = lang.id == selectedLanguage.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.15f) else CyberCardSurface.copy(alpha = 0.8f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NeonCyan else CyberCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lang_dialog_item_${lang.id}")
                                .clickable { onSelectLanguage(lang) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = lang.flagOrIcon,
                                        fontSize = 24.sp
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = lang.name,
                                                color = if (isSelected) NeonCyan else CyberTextPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "• ${lang.region}",
                                                color = CyberTextMuted,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = lang.description,
                                            color = CyberTextSecondary,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            maxLines = 2
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = NeonCyan,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = CyberBlack,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessageItemBubble(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onSaveImage: (String, String) -> Unit = { _, _ -> },
    onEditImage: (String) -> Unit = {},
    onNavigateInApp: () -> Unit = {},
    onToggleScheduleTask: (Long, Boolean) -> Unit = { _, _ -> },
    onToggleAlarm: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteAlarm: (Long) -> Unit = {},
    onRunSelfHealing: () -> Unit = {},
    onRunWorkspaceFile: (String) -> Unit = {},
    onRunCodeSnippet: (String, String) -> Unit = { _, _ -> },
    onRunProjectPipeline: (Long) -> Unit = {},
    onDownloadProjectZip: (Long) -> Unit = {},
    onOpenCoderStudio: (Long) -> Unit = {},
    onRerunEvolution: () -> Unit = {},
    onResetEvolutionBaseline: () -> Unit = {},
    onToggleDecisionItem: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    onDecisionQuickAction: (String, String) -> Unit = { _, _ -> },
    onFeedback: (Boolean) -> Unit = {},
    onOpenAiCouncil: () -> Unit = {}
) {
    val isUser = message.sender == "USER"
    val context = LocalContext.current
    var showWhyDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) NeonCyan.copy(alpha = 0.22f) else CyberDarkSurface.copy(alpha = 0.95f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isUser) NeonCyan.copy(alpha = 0.6f) else NeonEmerald.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(if (isUser) 0.86f else 0.94f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Header badge
                val isCouncilSender = message.sender.contains("COUNCIL")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isUser) Icons.Default.Public else if (isCouncilSender) Icons.Default.Psychology else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isUser) NeonCyan else if (isCouncilSender) NeonPurple else NeonEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isUser) "MASTER ABHISHEK" else if (isCouncilSender) message.sender else "INSHAKE NEURAL CORE",
                            color = if (isUser) NeonCyan else if (isCouncilSender) NeonPurple else NeonEmerald,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.6.sp
                        )
                    }
                    if (!isUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("AI Reply", message.text))
                                    Toast.makeText(context, "AI Reply Copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Text",
                                    tint = CyberTextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            IconButton(
                                onClick = onSpeak,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Speak Text",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                SelectionContainer {
                    Text(
                        text = message.text,
                        color = CyberTextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                // Generated AI Image
                if (!message.generatedImageBase64.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AiGeneratedImageBubble(
                        imageBase64 = message.generatedImageBase64,
                        caption = message.generatedImageCaption,
                        onEditImage = { onEditImage(message.generatedImageBase64) },
                        onSaveImage = { onSaveImage(message.generatedImageBase64, message.generatedImageCaption ?: "AI Image") }
                    )
                }

                // Google Search Grounding Citations
                if (!message.searchSourcesJson.isNullOrBlank()) {
                    val citations = remember(message.searchSourcesJson) {
                        AiCapabilityParser.parseCitations(message.searchSourcesJson)
                    }
                    if (citations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SearchCitationsBubble(citations = citations)
                    }
                }

                // Real-Time Google Maps / Directions Card
                if (!message.mapCardDataJson.isNullOrBlank()) {
                    val mapData = remember(message.mapCardDataJson) {
                        AiCapabilityParser.parseMapCard(message.mapCardDataJson)
                    }
                    if (mapData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        GoogleMapBubbleCard(
                            mapData = mapData,
                            onOpenInCyberMap = onNavigateInApp
                        )
                    }
                }

                // Interactive Personal Schedule & Routine Card
                if (!message.scheduleCardJson.isNullOrBlank()) {
                    val scheduleData = remember(message.scheduleCardJson) {
                        AiCapabilityParser.parseScheduleCard(message.scheduleCardJson)
                    }
                    if (scheduleData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        PersonalScheduleCard(
                            scheduleData = scheduleData,
                            onToggleTask = { taskId, isCompleted ->
                                onToggleScheduleTask(taskId, isCompleted)
                            }
                        )
                    }
                }

                // Alarm & Reminder Card
                if (!message.alarmCardJson.isNullOrBlank()) {
                    val alarmData = remember(message.alarmCardJson) {
                        AiCapabilityParser.parseAlarmCard(message.alarmCardJson)
                    }
                    if (alarmData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AlarmCard(
                            cardData = alarmData,
                            onToggleAlarm = onToggleAlarm,
                            onDeleteAlarm = onDeleteAlarm
                        )
                    }
                }

                // Self-Healing & Diagnostics Card
                if (!message.diagnosticCardJson.isNullOrBlank()) {
                    val diagData = remember(message.diagnosticCardJson) {
                        AiCapabilityParser.parseSelfHealingReport(message.diagnosticCardJson)
                    }
                    if (diagData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SelfHealingCard(
                            report = diagData,
                            onRerun = onRunSelfHealing
                        )
                    }
                }

                // Workspace Files Card
                if (!message.fileCardJson.isNullOrBlank()) {
                    val fileData = remember(message.fileCardJson) {
                        AiCapabilityParser.parseWorkspaceFilesCard(message.fileCardJson)
                    }
                    if (fileData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        WorkspaceFilesCard(
                            cardData = fileData,
                            onRunFile = onRunWorkspaceFile
                        )
                    }
                }

                // Interactive Code Runner Card
                if (!message.codeSnippetJson.isNullOrBlank()) {
                    val codeData = remember(message.codeSnippetJson) {
                        AiCapabilityParser.parseCodeSnippetCard(message.codeSnippetJson)
                    }
                    if (codeData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CodeRunnerCard(
                            snippetData = codeData,
                            onRunCode = { code, lang -> onRunCodeSnippet(code, lang) }
                        )
                    }
                }

                // Autonomous Project & Pipeline Card
                if (!message.projectCardJson.isNullOrBlank()) {
                    val projData = remember(message.projectCardJson) {
                        AiCapabilityParser.parseProjectCard(message.projectCardJson)
                    }
                    if (projData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ProjectCard(
                            cardData = projData,
                            onRunProject = onRunProjectPipeline,
                            onDownloadZip = onDownloadProjectZip,
                            onOpenStudio = { onOpenCoderStudio(projData.projects.firstOrNull()?.id ?: 1L) }
                        )
                    }
                }

                // AI Recursive Self-Evolution Card (Scaffolding, AutoML, Fine-Tuning)
                if (!message.evolutionCardJson.isNullOrBlank()) {
                    val evoData = remember(message.evolutionCardJson) {
                        AiCapabilityParser.parseEvolutionReport(message.evolutionCardJson)
                    }
                    if (evoData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AiSelfEvolutionCard(
                            report = evoData,
                            onRerunCycle = onRerunEvolution,
                            onResetBaseline = onResetEvolutionBaseline
                        )
                    }
                }

                // Document RAG Grounding & Confidence Relevance Metrics Visualization
                if (!message.ragMetricsJson.isNullOrBlank()) {
                    val ragMetrics = remember(message.ragMetricsJson) {
                        AiCapabilityParser.parseRagMetrics(message.ragMetricsJson)
                    }
                    if (ragMetrics != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        RagRelevanceMetricsCard(metrics = ragMetrics)
                    }
                }

                // Proactive Autonomous Executive Decision Plan Card (Alarms, Transit Matrix, Wardrobe, Packing, Quick Actions)
                if (!message.decisionPlanCardJson.isNullOrBlank()) {
                    val decisionPlan = remember(message.decisionPlanCardJson) {
                        AiCapabilityParser.parseDecisionPlanCard(message.decisionPlanCardJson)
                    }
                    if (decisionPlan != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        DecisionPlanCard(
                            planData = decisionPlan,
                            onToggleChecklistItem = { itemId, isChecked ->
                                onToggleDecisionItem(message.id, itemId, isChecked)
                            },
                            onExecuteAction = { actionType, payload ->
                                onDecisionQuickAction(actionType, payload)
                            }
                        )
                    }
                }

                // Structured Travel Suggestion Card (Trains, Flights, Cabs, Live Destination Weather & One-tap Actions)
                if (!message.suggestionCardJson.isNullOrBlank()) {
                    val suggestionData = remember(message.suggestionCardJson) {
                        AiCapabilityParser.parseSuggestionCard(message.suggestionCardJson)
                    }
                    if (suggestionData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SuggestionCard(
                            suggestionData = suggestionData,
                            onExecuteAction = { actionType, payload ->
                                onDecisionQuickAction(actionType, payload)
                            }
                        )
                    }
                }

                // Native Android Calendar Event / Schedule Card
                if (!message.calendarCardJson.isNullOrBlank()) {
                    val calData = remember(message.calendarCardJson) {
                        AiCapabilityParser.parseCalendarCard(message.calendarCardJson)
                    }
                    if (calData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CalendarCard(
                            cardData = calData,
                            onEventClick = {},
                            onFreeSlotClick = {}
                        )
                    }
                }

                // Real-Time Open-Meteo Weather & Forecast Card
                if (!message.weatherCardJson.isNullOrBlank()) {
                    val weatherData = remember(message.weatherCardJson) {
                        AiCapabilityParser.parseWeatherCard(message.weatherCardJson)
                    }
                    if (weatherData != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        WeatherCard(cardData = weatherData)
                    }
                }

                // AI Council Consensus Action Card
                if (message.actionType == "AI_COUNCIL_CONSENSUS" || message.sender == "INSHAKE NEURAL COUNCIL") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF140D24),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonPurple)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🏛️ AI SYNDICATE CONSENSUS",
                                    color = NeonPurple,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "5 AIS LINKED",
                                    color = NeonEmerald,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenAiCouncil,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NeonPurple)
                                ) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("OPEN DEBATE ROOM", color = NeonPurple, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onOpenAiCouncil,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("REVIEW BLUEPRINT", color = CyberBlack, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (message.actionType != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    NeonBadge(
                        text = "ACTION: ${message.actionType}",
                        color = NeonAmber
                    )
                }

                if (message.actionType == "ORCHESTRATE_VIDEO") {
                    Spacer(modifier = Modifier.height(10.dp))
                    com.example.ui.components.MaxSceneReviewGrid(
                        sceneScriptDescription = message.text,
                        onApprovedForRender = { plan ->
                            val fullScript = plan.scenes
                                .filter { it.isApproved }
                                .joinToString("\n\n") { "Scene ${it.sceneNumber} (${it.title}): ${it.visualPrompt}" }
                            onDecisionQuickAction("RENDER_VIDEO", fullScript.ifBlank { plan.topic })
                        }
                    )
                }

                // Bottom Row: Explainability [💡 Why] + Feedback [👍 / 👎]
                if (!isUser) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!message.explainabilityReason.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CyberDarkSurface.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { showWhyDialog = !showWhyDialog }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("💡 WHY?", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    if (showWhyDialog) {
                                        Text(text = message.explainabilityReason, color = CyberTextPrimary, fontSize = 9.5.sp)
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onFeedback(true) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Text(
                                    text = if (message.userFeedback == 1) "👍" else "👍🏼",
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(
                                onClick = { onFeedback(false) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Text(
                                    text = if (message.userFeedback == -1) "👎" else "👎🏼",
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * ChatScreen UI using Jetpack Compose that observes messages from the local Room database,
 * displays them in a scrollable list, and provides an input field for sending new messages.
 */
@Composable
fun ChatScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    ChatVoiceScreen(viewModel = viewModel, modifier = modifier)
}

