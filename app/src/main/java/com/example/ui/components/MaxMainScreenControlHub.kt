package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.api.GeminiApiClient
import com.example.system.max.telecom.MaxAiReceptionistController
import com.example.ui.InshakeViewModel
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
import kotlinx.coroutines.launch

/**
 * Master Main Screen Control Hub.
 * Provides complete system control directly on the primary Chat screen:
 * 1. Live Gemini Neural API status + Direct API Key Configurator & Connection Tester
 * 2. AI Receptionist One-Tap Active/Standby Switch & "How to Enable" Guide
 * 3. Quick Hardware & Voice Copilot Controls (Kill Switch, Flow Mode, Flashlight, Voice Lock)
 * 4. 1-Tap Sub-system launcher to seamlessly access all modules from the home screen
 */
@Composable
fun MaxMainScreenControlHub(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val isReceptionistOn by viewModel.isReceptionistEnabled.collectAsState()
    val isFlowMode by viewModel.isFlowMode.collectAsState()
    val isVoiceLocked by viewModel.isVoiceLocked.collectAsState()
    val isVoiceListening by viewModel.voiceManager.isListening.collectAsState()
    val phoneStatus by viewModel.phoneStatus.collectAsState()
    val apiKeyInput by viewModel.apiKeyInput.collectAsState()
    val preferredModelOption by viewModel.preferredAiModelOption.collectAsState()
    val activeAiModel by viewModel.activeAiModel.collectAsState()
    val isFastThinkingMode by viewModel.isFastThinkingMode.collectAsState()

    var isExpanded by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showModelSelectDialog by remember { mutableStateOf(false) }
    var showReceptionistHelpDialog by remember { mutableStateOf(false) }
    var showReceptionistSettingsDialog by remember { mutableStateOf(false) }

    val isApiConfigured = remember(apiKeyInput) {
        GeminiApiClient.isApiKeyConfigured(context)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "HubPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HubPulseAlpha"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("max_main_control_hub"),
        shape = RoundedCornerShape(14.dp),
        color = CyberDarkSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, if (isExpanded) NeonCyan else CyberCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Primary Control Ribbon (Always Visible on Main Screen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // System Identity & Status
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable { isExpanded = !isExpanded }
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (isApiConfigured) NeonEmerald.copy(alpha = pulseAlpha)
                                else NeonAmber.copy(alpha = pulseAlpha)
                            )
                    )
                    Text(
                        text = "MAX MASTER CONTROL",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = if (isExpanded) "▲" else "▼",
                        color = CyberTextMuted,
                        fontSize = 10.sp
                    )
                }

                // Quick Action Chips in Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 0. MAX COMMAND MIC QUICK CHIP
                    Surface(
                        onClick = { viewModel.triggerMic() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isVoiceListening) NeonAmber.copy(alpha = 0.3f) else CyberBlack,
                        border = BorderStroke(
                            1.dp,
                            if (isVoiceListening) NeonAmber else NeonAmber.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("max_command_mic_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "MAX Command Mic",
                                tint = if (isVoiceListening) NeonAmber else NeonAmber.copy(alpha = 0.9f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isVoiceListening) "LISTENING..." else "MAX MIC",
                                color = NeonAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // 1. AI RECEPTIONIST QUICK CHIP
                    Surface(
                        onClick = { viewModel.toggleReceptionist() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isReceptionistOn) NeonEmerald.copy(alpha = 0.2f) else CyberBlack,
                        border = BorderStroke(
                            1.dp,
                            if (isReceptionistOn) NeonEmerald else CyberCardBorder
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("receptionist_quick_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = if (isReceptionistOn) NeonEmerald else CyberTextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isReceptionistOn) "RECEPTIONIST ON" else "RECEPTIONIST OFF",
                                color = if (isReceptionistOn) NeonEmerald else CyberTextMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // 2. GEMINI API CONNECTION STATUS CHIP
                    Surface(
                        onClick = { showApiKeyDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isApiConfigured) NeonPurple.copy(alpha = 0.2f) else NeonAmber.copy(alpha = 0.2f),
                        border = BorderStroke(
                            1.dp,
                            if (isApiConfigured) NeonPurple.copy(alpha = 0.7f) else NeonAmber
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("api_key_status_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = if (isApiConfigured) NeonPurple else NeonAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isApiConfigured) "API CONNECTED" else "SET API KEY",
                                color = if (isApiConfigured) NeonPurple else NeonAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // 2.5 AI MODEL SELECTOR & AUTO-SWITCH CHIP
                    Surface(
                        onClick = { showModelSelectDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        color = NeonCyan.copy(alpha = 0.2f),
                        border = BorderStroke(
                            1.dp,
                            NeonCyan.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("ai_model_selector_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = preferredModelOption.icon, fontSize = 11.sp)
                            Text(
                                text = if (preferredModelOption == com.example.data.model.AiModelOption.AUTO) "AUTO ⚡" else preferredModelOption.speedBadge,
                                color = NeonCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // 3. EMERGENCY KILL SWITCH
                    Surface(
                        onClick = {
                            viewModel.cancelAllScreenAutomations()
                            viewModel.phoneController.hapticTick()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = NeonCoral.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, NeonCoral),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("main_screen_kill_switch")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🛑 STOP",
                                color = NeonCoral,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Expanded Master Command Center Deck
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = CyberCardBorder, thickness = 0.8.dp)

                    // SECTION 1: AI RECEPTIONIST COMMAND SUITE
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = CyberBlack.copy(alpha = 0.7f)),
                        border = BorderStroke(1.dp, if (isReceptionistOn) NeonEmerald.copy(alpha = 0.6f) else CyberCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "AI Call Receptionist (Hands-Free Call Defense)",
                                        color = CyberTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Switch(
                                    checked = isReceptionistOn,
                                    onCheckedChange = { viewModel.toggleReceptionist() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NeonEmerald,
                                        checkedTrackColor = NeonEmerald.copy(alpha = 0.3f),
                                        uncheckedThumbColor = CyberTextMuted,
                                        uncheckedTrackColor = CyberDarkSurface
                                    ),
                                    modifier = Modifier.testTag("receptionist_master_switch")
                                )
                            }

                            Text(
                                text = if (isReceptionistOn)
                                    "🟢 ACTIVE: MAX will screen incoming calls, talk to callers using natural AI voice in Hindi/English, record transcriptions, and silence spam."
                                else
                                    "⚪ STANDBY: Tap switch above or say 'MAX, enable AI receptionist' to activate automated call answering.",
                                color = if (isReceptionistOn) NeonEmerald else CyberTextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { showReceptionistHelpDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("📖 How to Enable & Use", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }

                                OutlinedButton(
                                    onClick = { showReceptionistSettingsDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonPurple),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("⚙️ Receptionist Rules & Logs", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    // SECTION 2: SYSTEM TOGGLES & HARDWARE CONTROLS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Flashlight Toggle
                        Surface(
                            onClick = {
                                viewModel.phoneController.toggleFlashlight()
                                viewModel.refreshPhoneStatus()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, if (phoneStatus.isFlashlightOn) NeonAmber else CyberCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FlashlightOn,
                                    contentDescription = null,
                                    tint = if (phoneStatus.isFlashlightOn) NeonAmber else CyberTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (phoneStatus.isFlashlightOn) "Torch ON" else "Torch OFF",
                                    color = if (phoneStatus.isFlashlightOn) NeonAmber else CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Flow Mode Toggle (Hands-free voice loop)
                        Surface(
                            onClick = { viewModel.toggleFlowMode() },
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, if (isFlowMode) NeonEmerald else CyberCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = if (isFlowMode) NeonEmerald else CyberTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isFlowMode) "Voice Loop ON" else "Voice Loop OFF",
                                    color = if (isFlowMode) NeonEmerald else CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Voice Lock Toggle
                        Surface(
                            onClick = { viewModel.toggleVoiceLock() },
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, if (isVoiceLocked) NeonCyan else CyberCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (isVoiceLocked) NeonCyan else CyberTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isVoiceLocked) "Bio-Lock ON" else "Bio-Lock OFF",
                                    color = if (isVoiceLocked) NeonCyan else CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // SECTION 3: 1-TAP ALL SUB-SYSTEM MODULES LAUNCHER
                    Text(
                        text = "DIRECT SUB-SYSTEM CONTROLLERS (1-TAP ACCESS):",
                        color = CyberTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            ModuleLauncherChip(
                                title = "Hacker Deck",
                                icon = Icons.Default.Security,
                                tint = NeonCyan,
                                onClick = { viewModel.selectTab(3) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "Creative Studio",
                                icon = Icons.Default.Movie,
                                tint = NeonPurple,
                                onClick = { viewModel.selectTab(11) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "GPS Navigation",
                                icon = Icons.Default.Explore,
                                tint = NeonEmerald,
                                onClick = { viewModel.selectTab(9) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "Live Sight AR",
                                icon = Icons.Default.Visibility,
                                tint = NeonAmber,
                                onClick = { viewModel.selectTab(4) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "USB PC Bridge",
                                icon = Icons.Default.Usb,
                                tint = NeonCyan,
                                onClick = { viewModel.selectTab(8) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "World Command",
                                icon = Icons.Default.Public,
                                tint = NeonPurple,
                                onClick = { viewModel.selectTab(2) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "Memory Vault",
                                icon = Icons.Default.Memory,
                                tint = NeonEmerald,
                                onClick = { viewModel.selectTab(6) }
                            )
                        }
                        item {
                            ModuleLauncherChip(
                                title = "System Settings",
                                icon = Icons.Default.Settings,
                                tint = CyberTextSecondary,
                                onClick = { viewModel.selectTab(7) }
                            )
                        }
                    }
                }
            }
        }
    }

    // DIALOG 0: AI MODEL ENGINE SELECTOR & AUTO-SWITCH CONTROLLER
    if (showModelSelectDialog) {
        AiModelSelectionDialog(
            selectedOption = preferredModelOption,
            activeModelId = activeAiModel,
            isFastThinkingMode = isFastThinkingMode,
            onSelectOption = { viewModel.selectAiModel(it) },
            onToggleFastThinkingMode = { viewModel.toggleFastThinkingMode() },
            onDismissRequest = { showModelSelectDialog = false }
        )
    }

    // DIALOG 1: DIRECT GEMINI API KEY CONFIGURATOR & CONNECTION TESTER
    if (showApiKeyDialog) {
        Dialog(onDismissRequest = { showApiKeyDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.5.dp, NeonCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                var keyInput by remember { mutableStateOf(GeminiApiClient.getApiKey(context)) }
                var isTesting by remember { mutableStateOf(false) }
                var testResult by remember { mutableStateOf<String?>(null) }
                var isTestSuccess by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = NeonCyan)
                            Text(
                                text = "GEMINI API CONNECTION",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        IconButton(
                            onClick = { showApiKeyDialog = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                        }
                    }

                    Text(
                        text = "Enter your Google Gemini API Key below. This key is securely persisted to your device's private storage and enables full cloud reasoning, speech, vision, and video planning.",
                        color = CyberTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = {
                            keyInput = it
                            testResult = null
                        },
                        label = { Text("Gemini API Key (AIzaSy...)", fontSize = 11.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_api_key_input_field"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary
                        )
                    )

                    // Test Result Feedback Banner
                    if (testResult != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isTestSuccess) NeonEmerald.copy(alpha = 0.15f) else NeonCoral.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, if (isTestSuccess) NeonEmerald else NeonCoral),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isTestSuccess) Icons.Default.Check else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (isTestSuccess) NeonEmerald else NeonCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = testResult!!,
                                    color = if (isTestSuccess) NeonEmerald else NeonCoral,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Action Buttons: Test Connection & Save Key
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                isTesting = true
                                testResult = null
                                coroutineScope.launch {
                                    val res = GeminiApiClient.testConnection(keyInput)
                                    isTesting = false
                                    if (res.isSuccess) {
                                        isTestSuccess = true
                                        testResult = "Connection Verified! Gemini 2.5 is online."
                                    } else {
                                        isTestSuccess = false
                                        val err = res.exceptionOrNull()?.localizedMessage ?: "Unknown error"
                                        testResult = if (err.contains("429") || err.contains("quota") || err.contains("resource_exhausted", ignoreCase = true)) {
                                            "Quota Exceeded (429): Your key's free quota limit has been reached on Google AI Studio. Please use a key with available tokens."
                                        } else if (err.contains("400") || err.contains("API_KEY_INVALID")) {
                                            "Invalid API Key: Please verify that you copied the complete key."
                                        } else {
                                            "Connection Failed: $err"
                                        }
                                    }
                                }
                            },
                            enabled = !isTesting && keyInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("test_gemini_api_connection_btn"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeonAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber)
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonAmber, strokeWidth = 2.dp)
                            } else {
                                Text("Test Connection", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.saveApiKey(keyInput)
                                showApiKeyDialog = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("save_gemini_api_key_btn"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            Text("Save & Apply", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Text(
                        text = "💡 Don't have a key? Get a free key in 10 seconds at aistudio.google.com/apikey (no credit card required).",
                        color = CyberTextMuted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }

    // DIALOG 2: COMPLETE GUIDE ON HOW TO ENABLE & USE AI RECEPTIONIST
    if (showReceptionistHelpDialog) {
        Dialog(onDismissRequest = { showReceptionistHelpDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.5.dp, NeonEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = NeonEmerald)
                            Text(
                                text = "HOW TO ENABLE RECEPTIONIST",
                                color = NeonEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        IconButton(
                            onClick = { showReceptionistHelpDialog = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                        }
                    }

                    Text(
                        text = "MAX AI Receptionist answers phone calls on your behalf using natural Hindi & English speech synthesis, defends against spammers, and transcribes messages from important callers.",
                        color = CyberTextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    // Step 1
                    GuideStepCard(
                        step = "1",
                        title = "One-Tap Main Screen Toggle",
                        description = "Tap the 'RECEPTIONIST ON / OFF' button on the Master Control bar at the top of the chat screen anytime. A green indicator means MAX is actively listening for incoming calls."
                    )

                    // Step 2
                    GuideStepCard(
                        step = "2",
                        title = "Hands-Free Voice Command",
                        description = "Simply say to your phone: 'MAX, enable AI receptionist' or 'AI receptionist on karo'. MAX will immediately acknowledge and arm call defense."
                    )

                    // Step 3
                    GuideStepCard(
                        step = "3",
                        title = "How MAX Handles an Incoming Call",
                        description = "When a call arrives:\n• If unknown or spam: MAX answers automatically.\n• MAX speaks in a natural human voice: 'Namaste, main Abhishek Saini ka AI assistant MAX hoon. Aap kaun bol rahe hain?'\n• Transcribes the caller's audio into text.\n• If urgent, notifies you immediately; if telemarketer/spam, terminates the call gracefully."
                    )

                    Button(
                        onClick = {
                            if (!isReceptionistOn) viewModel.toggleReceptionist()
                            showReceptionistHelpDialog = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                    ) {
                        Text(
                            text = if (isReceptionistOn) "Receptionist Already Active (OK)" else "Turn ON Receptionist Now",
                            color = CyberBlack,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }

    // DIALOG 3: FULL RECEPTIONIST RULES & LOGS
    if (showReceptionistSettingsDialog) {
        MaxReceptionistSettingsDialog(
            onDismissRequest = { showReceptionistSettingsDialog = false }
        )
    }
}

@Composable
private fun ModuleLauncherChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = CyberBlack,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(13.dp))
            Text(text = title, color = CyberTextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun GuideStepCard(
    step: String,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CyberBlack.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(NeonEmerald.copy(alpha = 0.2f), CircleShape)
                    .border(1.dp, NeonEmerald, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = step, color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(text = title, color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text(text = description, color = CyberTextSecondary, fontSize = 10.5.sp, lineHeight = 15.sp)
            }
        }
    }
}
