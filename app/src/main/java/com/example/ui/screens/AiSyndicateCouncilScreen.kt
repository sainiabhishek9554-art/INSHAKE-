package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import com.example.data.model.AiAgentPersona
import com.example.data.model.AiCouncilProposal
import com.example.data.model.CouncilDialogueTurn
import com.example.data.model.CouncilMilestoneItem
import com.example.data.model.CouncilTopicCategory
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import com.example.ui.components.SplitScreenAiDebateView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AiSyndicateCouncilScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val allProposals by viewModel.allCouncilProposals.collectAsState()
    val pendingProposals by viewModel.pendingCouncilProposals.collectAsState()
    val activeProposals by viewModel.activeAcceptedProjects.collectAsState()
    val activeSession by viewModel.activeCouncilSession.collectAsState()
    val isDeliberating by viewModel.isCouncilDebating.collectAsState()
    val currentSpeaker by viewModel.currentCouncilSpeaker.collectAsState()
    val isAutoForward by viewModel.isAutoForwardCouncilToMainAi.collectAsState()
    val speedMultiplier by viewModel.debateSpeedMultiplier.collectAsState()
    val isSpeechEnabled by viewModel.isCouncilSpeechEnabled.collectAsState()

    var selectedProposalForDetail by remember { mutableStateOf<AiCouncilProposal?>(null) }
    var showCustomMandateDialog by remember { mutableStateOf(false) }

    // Clean back press handling: always return to Main AI Chat
    BackHandler {
        viewModel.selectTab(0)
    }

    val tabTitles = listOf(
        "⚡ Live Debate Room",
        "📋 Proposals (${pendingProposals.size})",
        "🚀 Active Docket (${activeProposals.size})"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .imePadding()
    ) {
        // --- 1. Top Header with Back Button & Syndicate Active Deck ---
        CouncilSyndicateHeader(
            currentSpeaker = currentSpeaker,
            isDeliberating = isDeliberating,
            isAutoForward = isAutoForward,
            speedMultiplier = speedMultiplier,
            isSpeechEnabled = isSpeechEnabled,
            onBackToMainAi = { viewModel.selectTab(0) },
            onToggleAutoForward = { viewModel.setAutoForwardCouncilToMainAi(!isAutoForward) },
            onCycleSpeed = {
                val nextSpeed = when (speedMultiplier) {
                    1.0f -> 1.5f
                    1.5f -> 2.0f
                    else -> 1.0f
                }
                viewModel.setDebateSpeedMultiplier(nextSpeed)
            },
            onToggleSpeech = { viewModel.setCouncilSpeechEnabled(!isSpeechEnabled) },
            onClearRoom = { viewModel.clearCouncilDialogue() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // --- 2. Segmented Navigation Tabs ---
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CyberDarkSurface,
            contentColor = NeonCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = when (selectedTab) {
                        0 -> NeonPurple
                        1 -> NeonAmber
                        else -> NeonCyan
                    },
                    height = 3.dp
                )
            },
            divider = {
                HorizontalDivider(color = CyberCardBorder, thickness = 1.dp)
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp))
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 11.5.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            color = if (selectedTab == index) Color.White else CyberTextMuted
                        )
                    },
                    modifier = Modifier.testTag("council_tab_$index")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- 3. Tab Content ---
        when (selectedTab) {
            0 -> MultiAiLiveDebateChatRoom(
                viewModel = viewModel,
                isDeliberating = isDeliberating,
                currentSpeaker = currentSpeaker,
                turns = activeSession?.turns ?: emptyList(),
                consensusSummary = activeSession?.consensusSummary ?: "",
                generatedProposalId = activeSession?.generatedProposalId,
                onOpenCustomMandate = { showCustomMandateDialog = true },
                onViewProposal = { propId ->
                    val found = allProposals.firstOrNull { it.id == propId }
                    if (found != null) {
                        selectedProposalForDetail = found
                    } else {
                        selectedTab = 1
                    }
                },
                onSendConsensusToMain = {
                    val propId = activeSession?.generatedProposalId
                    val proposal = allProposals.firstOrNull { it.id == propId }
                    if (proposal != null) {
                        viewModel.sendCouncilConsensusToMainAi(proposal)
                        Toast.makeText(context, "⚡ Consensus sent directly to Main AI screen!", Toast.LENGTH_SHORT).show()
                    }
                },
                onSendTurnToMain = { turn ->
                    viewModel.sendCouncilDialogueTurnToMainAi(turn)
                    Toast.makeText(context, "💬 ${turn.speakerName}'s insight sent to Main AI screen!", Toast.LENGTH_SHORT).show()
                }
            )
            1 -> ProposalsHubTab(
                proposals = allProposals,
                onAccept = { prop -> viewModel.acceptCouncilProposal(prop) },
                onReject = { prop -> viewModel.rejectCouncilProposal(prop) },
                onViewDetail = { prop -> selectedProposalForDetail = prop }
            )
            2 -> ActiveDocketTab(
                activeProposals = activeProposals,
                onToggleMilestone = { propId, mId -> viewModel.toggleCouncilMilestone(propId, mId) },
                onViewDetail = { prop -> selectedProposalForDetail = prop },
                onExport = { prop ->
                    val text = viewModel.exportCouncilProposalText(prop)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Proposal Blueprint", text))
                    Toast.makeText(context, "Blueprint Markdown copied to clipboard!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    // Detail Blueprint Dialog
    selectedProposalForDetail?.let { proposal ->
        ProposalDetailDialog(
            proposal = proposal,
            viewModel = viewModel,
            onDismiss = { selectedProposalForDetail = null },
            onAccept = {
                viewModel.acceptCouncilProposal(proposal)
                selectedProposalForDetail = null
            },
            onReject = {
                viewModel.rejectCouncilProposal(proposal)
                selectedProposalForDetail = null
            },
            onToggleMilestone = { mId ->
                viewModel.toggleCouncilMilestone(proposal.id, mId)
                selectedProposalForDetail = viewModel.getProposalSync(proposal.id) ?: proposal
            }
        )
    }

    // Custom Boss Mandate Dialog
    if (showCustomMandateDialog) {
        CustomMandateInputDialog(
            onDismiss = { showCustomMandateDialog = false },
            onSubmit = { prompt ->
                showCustomMandateDialog = false
                viewModel.startAiCouncilMeeting(CouncilTopicCategory.CUSTOM_MANDATE, prompt)
                selectedTab = 0
            }
        )
    }
}

// -------------------------------------------------------------
// Top Header Bar with Navigation & Settings Controls
// -------------------------------------------------------------

@Composable
private fun CouncilSyndicateHeader(
    currentSpeaker: AiAgentPersona?,
    isDeliberating: Boolean,
    isAutoForward: Boolean,
    speedMultiplier: Float,
    isSpeechEnabled: Boolean,
    onBackToMainAi: () -> Unit,
    onToggleAutoForward: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleSpeech: () -> Unit,
    onClearRoom: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowScale"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberDarkSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isDeliberating) NeonPurple else CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Row 1: Back Navigation, Title & Quick Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackToMainAi,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Main AI",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = if (isDeliberating) NeonPurple else NeonEmerald,
                                shape = CircleShape
                            )
                            .then(if (isDeliberating) Modifier.scale(glowScale) else Modifier)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI SYNDICATE DEBATE ROOM",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                }

                // Action Chips
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Auto-Forward to Main AI Toggle Chip
                    Surface(
                        onClick = onToggleAutoForward,
                        shape = RoundedCornerShape(6.dp),
                        color = if (isAutoForward) NeonCyan.copy(alpha = 0.2f) else CyberBlack,
                        border = BorderStroke(1.dp, if (isAutoForward) NeonCyan else CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAutoForward) "⚡ AUTO-SEND: ON" else "AUTO-SEND: OFF",
                                color = if (isAutoForward) NeonCyan else CyberTextMuted,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Speed Chip
                    Surface(
                        onClick = onCycleSpeed,
                        shape = RoundedCornerShape(6.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${speedMultiplier}x",
                            color = NeonAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                        )
                    }

                    // TTS Voice Speech Toggle
                    IconButton(
                        onClick = onToggleSpeech,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeechEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle Speech",
                            tint = if (isSpeechEnabled) NeonEmerald else CyberTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Clear Room
                    IconButton(
                        onClick = onClearRoom,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear Room",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Row 2: Complete Syndicate Persona Avatar Chips Strip (All 13 AI capabilities)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AiAgentPersona.entries) { persona ->
                    val isSpeaking = currentSpeaker == persona
                    val color = Color(persona.colorHex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(62.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(color.copy(alpha = if (isSpeaking) 0.35f else 0.12f), CircleShape)
                                .border(
                                    width = if (isSpeaking) 2.dp else 1.dp,
                                    color = if (isSpeaking) color else color.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .then(if (isSpeaking) Modifier.scale(glowScale) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (persona) {
                                    AiAgentPersona.BIO_MAX -> Icons.Default.Favorite
                                    AiAgentPersona.ATLAS_WEALTH -> Icons.Default.AttachMoney
                                    AiAgentPersona.FORGE_AI -> Icons.Default.RocketLaunch
                                    AiAgentPersona.NEXUS_GUARDIAN -> Icons.Default.Psychology
                                    AiAgentPersona.INSHAKE_PRIME -> Icons.Default.AutoAwesome
                                    AiAgentPersona.CODER_AI -> Icons.Default.Tune
                                    AiAgentPersona.CREATIVE_IMAGE_AI -> Icons.Default.AutoAwesome
                                    AiAgentPersona.VIDEO_PLANNER_AI -> Icons.Default.PlayArrow
                                    AiAgentPersona.RECEPTIONIST_AI -> Icons.Default.Mic
                                    AiAgentPersona.CYBER_DEFENSE_AI -> Icons.Default.CheckCircle
                                    AiAgentPersona.HARDWARE_IOT_AI -> Icons.Default.Speed
                                    AiAgentPersona.LANGUAGE_TUTOR_AI -> Icons.Default.Share
                                    AiAgentPersona.MEMORY_RAG_AI -> Icons.Default.ContentCopy
                                },
                                contentDescription = persona.agentName,
                                tint = color,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = persona.agentName.split(" ").first(),
                            color = if (isSpeaking) Color.White else CyberTextMuted,
                            fontSize = 8.sp,
                            fontWeight = if (isSpeaking) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 1: AI Multi-Agent Live Chat & Debate Room
// -------------------------------------------------------------

@Composable
private fun MultiAiLiveDebateChatRoom(
    viewModel: InshakeViewModel,
    isDeliberating: Boolean,
    currentSpeaker: AiAgentPersona?,
    turns: List<CouncilDialogueTurn>,
    consensusSummary: String,
    generatedProposalId: String?,
    onOpenCustomMandate: () -> Unit,
    onViewProposal: (String) -> Unit,
    onSendConsensusToMain: () -> Unit,
    onSendTurnToMain: (CouncilDialogueTurn) -> Unit
) {
    var userInterventionText by remember { mutableStateOf("") }
    var debateViewMode by remember { mutableStateOf("SPLIT") }
    val listState = rememberLazyListState()

    // Auto-scroll to bottom as new AI debate turns arrive
    LaunchedEffect(turns.size, isDeliberating) {
        if (turns.isNotEmpty()) {
            listState.animateScrollToItem(turns.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Topic Quick Launch Presets
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(CouncilTopicCategory.entries) { cat ->
                Surface(
                    onClick = {
                        if (!isDeliberating) {
                            if (cat == CouncilTopicCategory.CUSTOM_MANDATE) {
                                onOpenCustomMandate()
                            } else {
                                viewModel.startAiCouncilMeeting(cat)
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, when (cat) {
                        CouncilTopicCategory.HEALTH_LONGEVITY -> NeonEmerald.copy(alpha = 0.6f)
                        CouncilTopicCategory.WEALTH_CREATION -> NeonAmber.copy(alpha = 0.6f)
                        CouncilTopicCategory.PROFITABLE_VENTURE -> NeonCyan.copy(alpha = 0.6f)
                        CouncilTopicCategory.HOLISTIC_LIFE_MATRIX -> NeonPurple.copy(alpha = 0.6f)
                        CouncilTopicCategory.CUSTOM_MANDATE -> Color.White.copy(alpha = 0.5f)
                    })
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (cat) {
                                CouncilTopicCategory.HEALTH_LONGEVITY -> Icons.Default.Favorite
                                CouncilTopicCategory.WEALTH_CREATION -> Icons.Default.AttachMoney
                                CouncilTopicCategory.PROFITABLE_VENTURE -> Icons.Default.RocketLaunch
                                CouncilTopicCategory.HOLISTIC_LIFE_MATRIX -> Icons.Default.AutoAwesome
                                CouncilTopicCategory.CUSTOM_MANDATE -> Icons.Default.Tune
                            },
                            contentDescription = cat.title,
                            tint = when (cat) {
                                CouncilTopicCategory.HEALTH_LONGEVITY -> NeonEmerald
                                CouncilTopicCategory.WEALTH_CREATION -> NeonAmber
                                CouncilTopicCategory.PROFITABLE_VENTURE -> NeonCyan
                                CouncilTopicCategory.HOLISTIC_LIFE_MATRIX -> NeonPurple
                                CouncilTopicCategory.CUSTOM_MANDATE -> Color.White
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = cat.title,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // View Mode Switcher: Specialized Split Screen vs Stream Feed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DEBATE VIEW:",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0x3000E5FF),
                    border = BorderStroke(0.6.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "⚡ PROMPTS CACHED",
                        color = NeonCyan,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    onClick = { debateViewMode = "SPLIT" },
                    shape = RoundedCornerShape(6.dp),
                    color = if (debateViewMode == "SPLIT") NeonPurple.copy(alpha = 0.28f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (debateViewMode == "SPLIT") NeonPurple else CyberCardBorder)
                ) {
                    Text(
                        text = "◫ SPLIT-SCREEN",
                        color = if (debateViewMode == "SPLIT") Color.White else CyberTextMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    onClick = { debateViewMode = "STREAM" },
                    shape = RoundedCornerShape(6.dp),
                    color = if (debateViewMode == "STREAM") NeonCyan.copy(alpha = 0.28f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (debateViewMode == "STREAM") NeonCyan else CyberCardBorder)
                ) {
                    Text(
                        text = "📋 STREAM FEED",
                        color = if (debateViewMode == "STREAM") Color.White else CyberTextMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Collaborative "Who's in the Room & Invocation Tree" Status HUD
        val activeSessionVal by viewModel.activeCouncilSession.collectAsState()
        val seatedParticipants = activeSessionVal?.activeParticipants ?: emptyList()
        if (seatedParticipants.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0x300D111A),
                border = BorderStroke(0.8.dp, NeonPurple.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🏛️ CHAMBER SEATING (${seatedParticipants.size} AGENTS SEATED)",
                            color = NeonPurple,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "CHAIN DEPTH: ≤3 | MAX SEATS: 5",
                            color = CyberTextMuted,
                            fontSize = 7.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(seatedParticipants) { seated ->
                            val color = Color(seated.colorHex)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = color.copy(alpha = 0.16f),
                                border = BorderStroke(0.6.dp, color)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(modifier = Modifier.size(5.dp).background(color, CircleShape))
                                    Text(
                                        text = "${seated.agentName} ${if (seated.isInitialStarter) "[Starter]" else "[Invited]"}",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (debateViewMode == "SPLIT") {
            SplitScreenAiDebateView(
                turns = turns,
                isDeliberating = isDeliberating,
                currentSpeaker = currentSpeaker,
                onSendTurnToMainAi = onSendTurnToMain,
                onSpeakTurn = { text -> viewModel.voiceManager.speak(text, "en") },
                onIntervene = { text -> viewModel.interveneInCouncilDebate(text) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // Consensus Summary & Direct Action Banner (Split Mode)
            if (!isDeliberating && generatedProposalId != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = NeonEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, NeonEmerald)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚡ UNANIMOUS COUNCIL CONSENSUS REACHED",
                                color = NeonEmerald,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Surface(color = NeonEmerald, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "READY",
                                    color = CyberBlack,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (consensusSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = consensusSummary,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSendConsensusToMain,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SEND TO MAIN AI", color = CyberBlack, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { onViewProposal(generatedProposalId) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, NeonCyan)
                            ) {
                                Text("VIEW BLUEPRINT", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Main Live Chat & Debate Stream
            if (turns.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CyberDarkSurface)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Council Ready",
                        tint = NeonPurple,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "AI DEBATE CHAMBER READY",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Select a topic above or type an instruction below. All 5 AI agents will debate, brainstorm, stress-test, and synthesize profitable blueprints and biological health strategies.",
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(turns) { turn ->
                    DebateDialogueBubble(
                        turn = turn,
                        onSpeak = { viewModel.voiceManager.speak(turn.messageText, "en") },
                        onSendToMain = { onSendTurnToMain(turn) }
                    )
                }

                if (isDeliberating) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = NeonPurple.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = NeonPurple,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${currentSpeaker?.agentName ?: "AI Agent"} is formulating counter-perspective...",
                                    color = NeonPurple,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // Consensus Summary & Direct Action Banner
                if (!isDeliberating && generatedProposalId != null) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = NeonEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.5.dp, NeonEmerald)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "⚡ UNANIMOUS COUNCIL CONSENSUS REACHED",
                                        color = NeonEmerald,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Surface(
                                        color = NeonEmerald,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "READY",
                                            color = CyberBlack,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (consensusSummary.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = consensusSummary,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onSendConsensusToMain,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("SEND TO MAIN AI", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { onViewProposal(generatedProposalId) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, NeonCyan)
                                    ) {
                                        Text("VIEW BLUEPRINT", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- Bottom User Intervention Input Bar ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = userInterventionText,
                    onValueChange = { userInterventionText = it },
                    placeholder = {
                        Text(
                            text = "Intervene in debate / ask all 5 AIs...",
                            color = CyberTextMuted,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    maxLines = 2
                )

                // Voice Mic Button
                IconButton(
                    onClick = {
                        viewModel.toggleSpeechListening()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Dictation",
                        tint = NeonAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Intervene / Send Button
                Button(
                    onClick = {
                        if (userInterventionText.isNotBlank()) {
                            viewModel.interveneInCouncilDebate(userInterventionText)
                            userInterventionText = ""
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    enabled = userInterventionText.isNotBlank() || isDeliberating
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Intervene",
                        tint = CyberBlack,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "DEBATE",
                        color = CyberBlack,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Live Debate Message Bubble
// -------------------------------------------------------------

@Composable
private fun DebateDialogueBubble(
    turn: CouncilDialogueTurn,
    onSpeak: () -> Unit,
    onSendToMain: () -> Unit
) {
    val isUser = turn.speakerId == "user_boss"
    val speakerColor = if (isUser) NeonCyan else Color(turn.speakerColorHex)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isUser) Color(0xFF0F1E2E) else CyberDarkSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, speakerColor.copy(alpha = if (isUser) 0.8f else 0.45f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(speakerColor.copy(alpha = 0.2f), CircleShape)
                            .border(1.dp, speakerColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = turn.speakerName.take(1),
                            color = speakerColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = turn.speakerName,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = turn.speakerRole,
                            color = speakerColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Send this turn directly to Main AI
                    IconButton(
                        onClick = onSendToMain,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send to Main AI Screen",
                            tint = NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    // TTS Voice Listen
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Listen to Agent",
                            tint = speakerColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dynamic Invite Attribution Card
            if (turn.isDynamicallyInvited) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = NeonPurple.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NeonPurple,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "🔗 DYNAMICALLY INVITED BY ${turn.invitedByName?.uppercase() ?: "SYNDICATE"} [Chain Depth: ${turn.inviteChainDepth}]",
                                color = NeonPurple,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (!turn.inviteReason.isNullOrBlank()) {
                            Text(
                                text = "Reason: ${turn.inviteReason}",
                                color = CyberTextSecondary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (!turn.specificQuestion.isNullOrBlank()) {
                            Text(
                                text = "Focused Query: \"${turn.specificQuestion}\"",
                                color = Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = turn.messageText,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            turn.keyTakeaway?.let { takeaway ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = speakerColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, speakerColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "💡 $takeaway",
                        color = speakerColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 2: Proposals & Boss Acceptance Hub
// -------------------------------------------------------------

@Composable
private fun ProposalsHubTab(
    proposals: List<AiCouncilProposal>,
    onAccept: (AiCouncilProposal) -> Unit,
    onReject: (AiCouncilProposal) -> Unit,
    onViewDetail: (AiCouncilProposal) -> Unit
) {
    var filterMode by remember { mutableStateOf("PENDING") }

    val filteredList = when (filterMode) {
        "PENDING" -> proposals.filter { it.isPending }
        "ACCEPTED" -> proposals.filter { it.isAccepted || it.isCompleted }
        else -> proposals
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "PENDING" to "Awaiting Boss Review",
                "ACCEPTED" to "Active & Accepted",
                "ALL" to "All Blueprints"
            ).forEach { (mode, label) ->
                val isSelected = filterMode == mode
                Surface(
                    onClick = { filterMode = mode },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NeonAmber.copy(alpha = 0.2f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonAmber else CyberCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) NeonAmber else CyberTextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(CyberDarkSurface, RoundedCornerShape(12.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (filterMode == "PENDING") "All proposals reviewed! No pending items." else "No proposals found in this category.",
                    color = CyberTextSecondary,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredList) { proposal ->
                    ProposalCard(
                        proposal = proposal,
                        onAccept = { onAccept(proposal) },
                        onReject = { onReject(proposal) },
                        onViewDetail = { onViewDetail(proposal) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProposalCard(
    proposal: AiCouncilProposal,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onViewDetail: () -> Unit
) {
    val categoryColor = when (proposal.category) {
        "HEALTH" -> NeonEmerald
        "WEALTH" -> NeonAmber
        "PROFITABLE_PROJECT" -> NeonCyan
        else -> NeonPurple
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberDarkSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = categoryColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, categoryColor)
                ) {
                    Text(
                        text = proposal.category,
                        color = categoryColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    color = when (proposal.status) {
                        "ACCEPTED_ACTIVE" -> NeonEmerald.copy(alpha = 0.2f)
                        "COMPLETED" -> NeonCyan.copy(alpha = 0.2f)
                        "REJECTED_ARCHIVED" -> Color.Red.copy(alpha = 0.2f)
                        else -> NeonAmber.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = when (proposal.status) {
                            "ACCEPTED_ACTIVE" -> "● ACTIVE"
                            "COMPLETED" -> "✓ COMPLETED"
                            "REJECTED_ARCHIVED" -> "ARCHIVED"
                            else -> "⚡ AWAITING ACCEPTANCE"
                        },
                        color = when (proposal.status) {
                            "ACCEPTED_ACTIVE" -> NeonEmerald
                            "COMPLETED" -> NeonCyan
                            "REJECTED_ARCHIVED" -> Color.Red
                            else -> NeonAmber
                        },
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = proposal.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF0F1A24),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.RocketLaunch,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = proposal.targetRoiOrHealthImpact,
                        color = NeonCyan,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = proposal.summary,
                color = CyberTextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewDetail,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Text("FULL BLUEPRINT", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }

                if (proposal.isPending) {
                    Button(
                        onClick = onAccept,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ACCEPT & DEPLOY", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3: Active Execution Docket (Milestone Progress Tracker)
// -------------------------------------------------------------

@Composable
private fun ActiveDocketTab(
    activeProposals: List<AiCouncilProposal>,
    onToggleMilestone: (String, String) -> Unit,
    onViewDetail: (AiCouncilProposal) -> Unit,
    onExport: (AiCouncilProposal) -> Unit
) {
    if (activeProposals.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberDarkSurface, RoundedCornerShape(12.dp))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.RocketLaunch,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "NO ACTIVE BLUEPRINTS DEPLOYED",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Review pending proposals and click \"ACCEPT & DEPLOY\" to begin executing high-ROI projects.",
                    color = CyberTextSecondary,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(activeProposals) { proposal ->
                ActiveProjectCard(
                    proposal = proposal,
                    onToggleMilestone = { mId -> onToggleMilestone(proposal.id, mId) },
                    onViewDetail = { onViewDetail(proposal) },
                    onExport = { onExport(proposal) }
                )
            }
        }
    }
}

@Composable
private fun ActiveProjectCard(
    proposal: AiCouncilProposal,
    onToggleMilestone: (String) -> Unit,
    onViewDetail: () -> Unit,
    onExport: () -> Unit
) {
    val milestones = remember(proposal.milestonesJson) {
        try {
            val jsonArray = org.json.JSONArray(proposal.milestonesJson)
            val list = mutableListOf<CouncilMilestoneItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    CouncilMilestoneItem(
                        id = obj.getString("id"),
                        stepNumber = obj.getInt("stepNumber"),
                        title = obj.getString("title"),
                        description = obj.getString("description"),
                        isCompleted = obj.getBoolean("isCompleted"),
                        estimatedDays = obj.optInt("estimatedDays", 1)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberDarkSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, NeonCyan)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = proposal.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onExport, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Export", tint = NeonCyan, modifier = Modifier.size(15.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EXECUTION PROGRESS",
                    color = CyberTextMuted,
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${proposal.progressPercent}%",
                    color = NeonCyan,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            LinearProgressIndicator(
                progress = { proposal.progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonCyan,
                trackColor = CyberBlack
            )

            Spacer(modifier = Modifier.height(10.dp))

            milestones.forEach { milestone ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleMilestone(milestone.id) }
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = milestone.isCompleted,
                        onCheckedChange = { onToggleMilestone(milestone.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = NeonCyan,
                            uncheckedColor = CyberTextMuted,
                            checkmarkColor = CyberBlack
                        ),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Step ${milestone.stepNumber}: ${milestone.title}",
                            color = if (milestone.isCompleted) CyberTextMuted else Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (milestone.isCompleted) FontWeight.Normal else FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onViewDetail,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Text("VIEW COMPLETE BLUEPRINT & ROADMAP", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------
// Detailed Proposal Full-Screen Dialog
// -------------------------------------------------------------

@Composable
private fun ProposalDetailDialog(
    proposal: AiCouncilProposal,
    viewModel: InshakeViewModel,
    onDismiss: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onToggleMilestone: (String) -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.5.dp, NeonPurple)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXECUTIVE ACTION BLUEPRINT",
                        color = NeonPurple,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = proposal.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF0F1A24),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "TARGET IMPACT & ROI:", color = CyberTextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        Text(text = proposal.targetRoiOrHealthImpact, color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = proposal.detailedBlueprint,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = NeonEmerald.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "🏛 UNANIMOUS COUNCIL VERDICT:", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(text = proposal.councilVerdict, color = Color.White, fontSize = 10.5.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = viewModel.exportCouncilProposalText(proposal)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Proposal Blueprint", text))
                            Toast.makeText(context, "Blueprint Markdown copied!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("COPY MD", color = Color.White, fontSize = 8.5.sp)
                    }

                    Button(
                        onClick = {
                            viewModel.sendCouncilConsensusToMainAi(proposal)
                            Toast.makeText(context, "⚡ Sent directly to Main AI Screen!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SEND TO MAIN", color = CyberBlack, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }

                    if (proposal.isPending) {
                        Button(
                            onClick = onAccept,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ACCEPT", color = CyberBlack, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Custom Boss Mandate Input Dialog
// -------------------------------------------------------------

@Composable
private fun CustomMandateInputDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var mandateText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(16.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.5.dp, NeonCyan)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "CUSTOM BOSS MANDATE",
                    color = NeonCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = "Command the 5 AI agents to debate and structure a profitable venture, health habit, or wealth strategy according to your exact requirements:",
                    color = CyberTextSecondary,
                    fontSize = 10.5.sp
                )

                OutlinedTextField(
                    value = mandateText,
                    onValueChange = { mandateText = it },
                    placeholder = { Text("e.g. Build an AI video generation agency for local gyms making $3k/mo...", color = CyberTextMuted, fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("CANCEL", color = CyberTextMuted, fontSize = 10.5.sp)
                    }

                    Button(
                        onClick = {
                            if (mandateText.isNotBlank()) {
                                onSubmit(mandateText)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        enabled = mandateText.isNotBlank()
                    ) {
                        Text("START DEBATE", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
