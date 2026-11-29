package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiAgentPersona
import com.example.data.model.CouncilDialogueTurn
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * Split Screen Layout Orientation Mode
 */
enum class SplitDebateLayoutMode {
    HORIZONTAL_SIDE_BY_SIDE, // Left Pane vs Right Pane (Side-by-Side Dual Debate)
    VERTICAL_STACKED,        // Top Pane vs Bottom Pane (Proponent vs Auditor)
    ALL_AGENTS_MULTI_PANE   // 5-Agent Collaborative Matrix
}

/**
 * Specialized Split-Screen Layout for the AI Conversation View.
 *
 * Visually distinguishes between multiple AI agents when they are debating or collaborating,
 * highlighting their individual roles, domain specialties, active stances, and cognitive thought processes.
 */
@Composable
fun SplitScreenAiDebateView(
    turns: List<CouncilDialogueTurn>,
    isDeliberating: Boolean,
    currentSpeaker: AiAgentPersona?,
    onSendTurnToMainAi: (CouncilDialogueTurn) -> Unit,
    onSpeakTurn: (String) -> Unit,
    onIntervene: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialAgentLeft: AiAgentPersona = AiAgentPersona.FORGE_AI,
    initialAgentRight: AiAgentPersona = AiAgentPersona.NEXUS_GUARDIAN,
    isEmbeddedInChat: Boolean = false,
    onCloseSplitMode: (() -> Unit)? = null
) {
    var layoutMode by remember { mutableStateOf(if (isEmbeddedInChat) SplitDebateLayoutMode.VERTICAL_STACKED else SplitDebateLayoutMode.HORIZONTAL_SIDE_BY_SIDE) }
    var selectedLeftAgent by remember { mutableStateOf(initialAgentLeft) }
    var selectedRightAgent by remember { mutableStateOf(initialAgentRight) }
    var autoFollowDebate by remember { mutableStateOf(true) }
    var userInterveneInput by remember { mutableStateOf("") }
    var showThoughtProcessDetails by remember { mutableStateOf(true) }

    // Pulsing animation for active speaker / debating indicator
    val infiniteTransition = rememberInfiniteTransition(label = "splitDebatePulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    // Auto-follow logic: dynamically update Left and Right pane when an agent speaks
    LaunchedEffect(currentSpeaker, turns.size) {
        if (autoFollowDebate && currentSpeaker != null) {
            if (selectedLeftAgent != currentSpeaker) {
                // If the right is currently the speaker, don't swap left immediately unless right matches
                if (selectedRightAgent == currentSpeaker) {
                    // Current speaker is on right pane, left pane remains previous interlocutor
                } else {
                    // Set current speaker to Left Pane, and counterpart/previous speaker to Right Pane
                    val previousSpeaker = turns.lastOrNull { it.speakerId != currentSpeaker.agentId }?.speakerPersona
                        ?: AiAgentPersona.getCounterpart(currentSpeaker)
                    selectedLeftAgent = currentSpeaker
                    selectedRightAgent = previousSpeaker
                }
            }
        }
    }

    // Filter turns for each agent
    val leftAgentTurns = turns.filter { it.speakerId == selectedLeftAgent.agentId }
    val rightAgentTurns = turns.filter { it.speakerId == selectedRightAgent.agentId }
    val latestLeftTurn = leftAgentTurns.lastOrNull()
    val latestRightTurn = rightAgentTurns.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0C101A),
                        Color(0xFF070B12),
                        Color(0xFF05070D)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.2.dp,
                    if (isDeliberating) {
                        Brush.horizontalGradient(
                            listOf(
                                Color(selectedLeftAgent.colorHex),
                                NeonPurple,
                                Color(selectedRightAgent.colorHex)
                            )
                        )
                    } else {
                        Brush.linearGradient(listOf(CyberCardBorder, Color(0x3500E5FF)))
                    }
                ),
                RoundedCornerShape(14.dp)
            )
            .padding(8.dp)
    ) {
        // --- 1. Top Control Bar: Mode Selector, Agent Pickers, Auto-Follow ---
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
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isDeliberating) NeonPurple else NeonEmerald)
                        .then(if (isDeliberating) Modifier.scale(pulseGlow) else Modifier)
                )
                Text(
                    text = "SPLIT-SCREEN AI DEBATE",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )

                // Deliberation state chip
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isDeliberating) NeonPurple.copy(alpha = 0.25f) else NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(0.8.dp, if (isDeliberating) NeonPurple else NeonEmerald)
                ) {
                    Text(
                        text = if (isDeliberating) "LIVE CLASH" else "CONSENSUS READY",
                        color = if (isDeliberating) NeonPurple else NeonEmerald,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            // Toolbar Controls: Layout Switcher, Swap, Auto-Sync & Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Layout Mode Toggle Button
                Surface(
                    onClick = {
                        layoutMode = when (layoutMode) {
                            SplitDebateLayoutMode.HORIZONTAL_SIDE_BY_SIDE -> SplitDebateLayoutMode.VERTICAL_STACKED
                            SplitDebateLayoutMode.VERTICAL_STACKED -> SplitDebateLayoutMode.ALL_AGENTS_MULTI_PANE
                            SplitDebateLayoutMode.ALL_AGENTS_MULTI_PANE -> SplitDebateLayoutMode.HORIZONTAL_SIDE_BY_SIDE
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = when (layoutMode) {
                                SplitDebateLayoutMode.HORIZONTAL_SIDE_BY_SIDE -> Icons.Default.ViewColumn
                                SplitDebateLayoutMode.VERTICAL_STACKED -> Icons.Default.ViewAgenda
                                SplitDebateLayoutMode.ALL_AGENTS_MULTI_PANE -> Icons.Default.Tune
                            },
                            contentDescription = "Switch Split Layout",
                            tint = NeonCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (layoutMode) {
                                SplitDebateLayoutMode.HORIZONTAL_SIDE_BY_SIDE -> "SIDE-BY-SIDE"
                                SplitDebateLayoutMode.VERTICAL_STACKED -> "TOP/BOTTOM"
                                SplitDebateLayoutMode.ALL_AGENTS_MULTI_PANE -> "ALL 5 LANES"
                            },
                            color = NeonCyan,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Swap Agents Button
                Surface(
                    onClick = {
                        val temp = selectedLeftAgent
                        selectedLeftAgent = selectedRightAgent
                        selectedRightAgent = temp
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Swap Debaters",
                        tint = NeonAmber,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(14.dp)
                    )
                }

                // Toggle Thought Process Details HUD
                Surface(
                    onClick = { showThoughtProcessDetails = !showThoughtProcessDetails },
                    shape = RoundedCornerShape(6.dp),
                    color = if (showThoughtProcessDetails) NeonPurple.copy(alpha = 0.2f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (showThoughtProcessDetails) NeonPurple else CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "Cognitive Trace",
                            tint = if (showThoughtProcessDetails) NeonPurple else CyberTextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (showThoughtProcessDetails) "THOUGHTS: ON" else "THOUGHTS: OFF",
                            color = if (showThoughtProcessDetails) NeonPurple else CyberTextMuted,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Close / Collapse Split Mode if provided
                if (onCloseSplitMode != null) {
                    IconButton(
                        onClick = onCloseSplitMode,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Split View",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // --- 2. Agent Selector Chips Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PANE A:",
                color = Color(selectedLeftAgent.colorHex),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            AiAgentPersona.entries.forEach { persona ->
                val isSelectedA = selectedLeftAgent == persona
                val isSelectedB = selectedRightAgent == persona
                val personaColor = Color(persona.colorHex)

                Surface(
                    onClick = {
                        if (!isSelectedA) {
                            if (isSelectedB) {
                                // Swap if already on B
                                selectedRightAgent = selectedLeftAgent
                            }
                            selectedLeftAgent = persona
                            autoFollowDebate = false
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelectedA) personaColor.copy(alpha = 0.28f) else CyberDarkSurface,
                    border = BorderStroke(
                        if (isSelectedA) 1.5.dp else 0.8.dp,
                        if (isSelectedA) personaColor else CyberCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(personaColor)
                        )
                        Text(
                            text = persona.agentName.split(" ").first(),
                            color = if (isSelectedA) Color.White else CyberTextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = if (isSelectedA) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "VS PANE B:",
                color = Color(selectedRightAgent.colorHex),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            AiAgentPersona.entries.forEach { persona ->
                val isSelectedB = selectedRightAgent == persona
                val personaColor = Color(persona.colorHex)

                Surface(
                    onClick = {
                        if (!isSelectedB) {
                            if (selectedLeftAgent == persona) {
                                selectedLeftAgent = selectedRightAgent
                            }
                            selectedRightAgent = persona
                            autoFollowDebate = false
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelectedB) personaColor.copy(alpha = 0.28f) else CyberDarkSurface,
                    border = BorderStroke(
                        if (isSelectedB) 1.5.dp else 0.8.dp,
                        if (isSelectedB) personaColor else CyberCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(personaColor)
                        )
                        Text(
                            text = persona.agentName.split(" ").first(),
                            color = if (isSelectedB) Color.White else CyberTextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = if (isSelectedB) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Auto-Follow Toggle Chip
            Surface(
                onClick = { autoFollowDebate = !autoFollowDebate },
                shape = RoundedCornerShape(6.dp),
                color = if (autoFollowDebate) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                border = BorderStroke(0.8.dp, if (autoFollowDebate) NeonCyan else CyberCardBorder)
            ) {
                Text(
                    text = if (autoFollowDebate) "⚡ AUTO-SYNC: ON" else "AUTO-SYNC: OFF",
                    color = if (autoFollowDebate) NeonCyan else CyberTextMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- 3. Split-Screen Body Layouts ---
        when (layoutMode) {
            SplitDebateLayoutMode.HORIZONTAL_SIDE_BY_SIDE -> {
                // Side-by-Side Dual Agent Split View
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp, max = if (isEmbeddedInChat) 320.dp else 460.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Left Agent Pane
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AgentSplitPane(
                            persona = selectedLeftAgent,
                            isSpeaking = currentSpeaker == selectedLeftAgent,
                            latestTurn = latestLeftTurn,
                            allAgentTurns = leftAgentTurns,
                            showThoughtProcess = showThoughtProcessDetails,
                            pulseGlow = pulseGlow,
                            isDeliberating = isDeliberating,
                            onSendTurnToMainAi = onSendTurnToMainAi,
                            onSpeakTurn = onSpeakTurn,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Vertical Clash Separator Bar with Inter-Agent Dynamics
                    ClashSeparatorBar(
                        leftPersona = selectedLeftAgent,
                        rightPersona = selectedRightAgent,
                        isDeliberating = isDeliberating
                    )

                    // Right Agent Pane
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AgentSplitPane(
                            persona = selectedRightAgent,
                            isSpeaking = currentSpeaker == selectedRightAgent,
                            latestTurn = latestRightTurn,
                            allAgentTurns = rightAgentTurns,
                            showThoughtProcess = showThoughtProcessDetails,
                            pulseGlow = pulseGlow,
                            isDeliberating = isDeliberating,
                            onSendTurnToMainAi = onSendTurnToMainAi,
                            onSpeakTurn = onSpeakTurn,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            SplitDebateLayoutMode.VERTICAL_STACKED -> {
                // Top Pane vs Bottom Pane (Proponent vs Auditor)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 300.dp, max = if (isEmbeddedInChat) 340.dp else 520.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Top Pane: Proponent / Selected Left Agent
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AgentSplitPane(
                            persona = selectedLeftAgent,
                            isSpeaking = currentSpeaker == selectedLeftAgent,
                            latestTurn = latestLeftTurn,
                            allAgentTurns = leftAgentTurns,
                            showThoughtProcess = showThoughtProcessDetails,
                            pulseGlow = pulseGlow,
                            isDeliberating = isDeliberating,
                            onSendTurnToMainAi = onSendTurnToMainAi,
                            onSpeakTurn = onSpeakTurn,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Horizontal Clash Bridge
                    HorizontalClashBridge(
                        topPersona = selectedLeftAgent,
                        bottomPersona = selectedRightAgent,
                        isDeliberating = isDeliberating
                    )

                    // Bottom Pane: Counter-Perspective / Selected Right Agent
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AgentSplitPane(
                            persona = selectedRightAgent,
                            isSpeaking = currentSpeaker == selectedRightAgent,
                            latestTurn = latestRightTurn,
                            allAgentTurns = rightAgentTurns,
                            showThoughtProcess = showThoughtProcessDetails,
                            pulseGlow = pulseGlow,
                            isDeliberating = isDeliberating,
                            onSendTurnToMainAi = onSendTurnToMainAi,
                            onSpeakTurn = onSpeakTurn,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            SplitDebateLayoutMode.ALL_AGENTS_MULTI_PANE -> {
                // Multi-Pane 5-Agent Collaborative Rail
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp, max = if (isEmbeddedInChat) 320.dp else 460.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiAgentPersona.entries.forEach { persona ->
                        val agentTurns = turns.filter { it.speakerId == persona.agentId }
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                        ) {
                            AgentSplitPane(
                                persona = persona,
                                isSpeaking = currentSpeaker == persona,
                                latestTurn = agentTurns.lastOrNull(),
                                allAgentTurns = agentTurns,
                                showThoughtProcess = showThoughtProcessDetails,
                                pulseGlow = pulseGlow,
                                isDeliberating = isDeliberating,
                                onSendTurnToMainAi = onSendTurnToMainAi,
                                onSpeakTurn = onSpeakTurn,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- 4. Boss Direct Intervene Bar between the two agents ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberBlack.copy(alpha = 0.8f),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = userInterveneInput,
                    onValueChange = { userInterveneInput = it },
                    placeholder = {
                        Text(
                            text = "Direct ${selectedLeftAgent.agentName.split(" ").first()} vs ${selectedRightAgent.agentName.split(" ").first()} on specific tradeoff...",
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    maxLines = 1
                )

                Button(
                    onClick = {
                        if (userInterveneInput.isNotBlank()) {
                            onIntervene(userInterveneInput)
                            userInterveneInput = ""
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    enabled = userInterveneInput.isNotBlank() || isDeliberating,
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Inject Mandate",
                        tint = CyberBlack,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "DEBATE",
                        color = CyberBlack,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

/**
 * Individual Agent Pane within the Split Screen
 */
@Composable
private fun AgentSplitPane(
    persona: AiAgentPersona,
    isSpeaking: Boolean,
    latestTurn: CouncilDialogueTurn?,
    allAgentTurns: List<CouncilDialogueTurn>,
    showThoughtProcess: Boolean,
    pulseGlow: Float,
    isDeliberating: Boolean,
    onSendTurnToMainAi: (CouncilDialogueTurn) -> Unit,
    onSpeakTurn: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val personaColor = Color(persona.colorHex)
    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CyberDarkSurface.copy(alpha = 0.95f),
        border = BorderStroke(
            if (isSpeaking) 2.dp else 1.dp,
            if (isSpeaking) personaColor else personaColor.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header: Avatar, Name, Role, Badge & Stance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(personaColor.copy(alpha = if (isSpeaking) 0.35f else 0.15f))
                            .border(
                                if (isSpeaking) 2.dp else 1.dp,
                                personaColor,
                                CircleShape
                            )
                            .then(if (isSpeaking) Modifier.scale(pulseGlow) else Modifier),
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
                                AiAgentPersona.RECEPTIONIST_AI -> Icons.Default.VolumeUp
                                AiAgentPersona.CYBER_DEFENSE_AI -> Icons.Default.Security
                                AiAgentPersona.HARDWARE_IOT_AI -> Icons.Default.Speed
                                AiAgentPersona.LANGUAGE_TUTOR_AI -> Icons.Default.Language
                                AiAgentPersona.MEMORY_RAG_AI -> Icons.Default.Storage
                            },
                            contentDescription = persona.agentName,
                            tint = personaColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = persona.agentName,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSpeaking) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NeonPurple)
                                )
                            }
                        }
                        Text(
                            text = persona.roleTitle,
                            color = personaColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Action Buttons for this agent's turn
                if (latestTurn != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { onSpeakTurn(latestTurn.messageText) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Listen",
                                tint = personaColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSendTurnToMainAi(latestTurn) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send to Main AI",
                                tint = NeonCyan,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            // Role Badge & Stance / Conviction Ribbon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Badge
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = personaColor.copy(alpha = 0.18f),
                    border = BorderStroke(0.6.dp, personaColor)
                ) {
                    Text(
                        text = "[${persona.badge}]",
                        color = personaColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                // Dynamic Stance
                val stance = latestTurn?.stance ?: persona.primaryStance
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (stance) {
                        "CHALLENGING", "FEASIBILITY_AUDIT" -> Color(0x35FF5252)
                        "PROPOSING", "VENTURE_ARCHITECT" -> Color(0x3500E5FF)
                        "PROFIT_MULTIPLIER" -> Color(0x35FFD700)
                        "PHYSIOLOGICAL_GUARD" -> Color(0x3500E676)
                        else -> Color(0x35D500F9)
                    },
                    border = BorderStroke(
                        0.6.dp,
                        when (stance) {
                            "CHALLENGING", "FEASIBILITY_AUDIT" -> Color(0xFFFF5252)
                            "PROPOSING", "VENTURE_ARCHITECT" -> NeonCyan
                            "PROFIT_MULTIPLIER" -> NeonAmber
                            "PHYSIOLOGICAL_GUARD" -> NeonEmerald
                            else -> NeonPurple
                        }
                    )
                ) {
                    Text(
                        text = when (stance) {
                            "CHALLENGING" -> "⚔️ CHALLENGING"
                            "FEASIBILITY_AUDIT" -> "🛡️ AUDITING RISK"
                            "PROPOSING", "VENTURE_ARCHITECT" -> "🚀 ARCHITECTING"
                            "PROFIT_MULTIPLIER" -> "💰 CAPITAL LEVERAGE"
                            "PHYSIOLOGICAL_GUARD" -> "🧬 BIO-PRESERVATION"
                            else -> "⚡ SYNTHESIZING"
                        },
                        color = Color.White,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                // Conviction meter
                val conviction = latestTurn?.confidenceScore ?: 94
                Text(
                    text = "$conviction% CONVICTION",
                    color = CyberTextSecondary,
                    fontSize = 7.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Domain Scope Line
            Text(
                text = "Domain: ${persona.domain}",
                color = CyberTextMuted,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // --- 💡 HIGHLIGHTED THOUGHT PROCESS HUD ---
            if (showThoughtProcess) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x30000000),
                    border = BorderStroke(1.dp, personaColor.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Internal Cognitive Monologue",
                                tint = personaColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "COGNITIVE THOUGHT TRACE",
                                color = personaColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.4.sp
                            )
                        }

                        val thoughtText = latestTurn?.thoughtProcess
                            ?: persona.thinkingMotto

                        Text(
                            text = thoughtText,
                            color = Color(0xFFB0BEC5),
                            fontSize = 9.sp,
                            lineHeight = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        // If addressing another agent
                        latestTurn?.targetAgentId?.let { targetId ->
                            val targetPersona = AiAgentPersona.fromId(targetId)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "↳ Addressing:",
                                    color = CyberTextMuted,
                                    fontSize = 7.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = targetPersona.agentName,
                                    color = Color(targetPersona.colorHex),
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // --- Agent's Public Dialogue Statement ---
            if (latestTurn != null) {
                // Dynamic Invite Origin Banner if agent was pulled in mid-conversation
                if (latestTurn.isDynamicallyInvited) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp),
                        color = NeonPurple.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(5.dp)) {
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
                                    text = "🔗 INVITED BY ${latestTurn.invitedByName?.uppercase() ?: "CHAMBER"} [Depth: ${latestTurn.inviteChainDepth}]",
                                    color = NeonPurple,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            if (!latestTurn.inviteReason.isNullOrBlank()) {
                                Text(
                                    text = "Reason: ${latestTurn.inviteReason}",
                                    color = CyberTextSecondary,
                                    fontSize = 7.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            if (!latestTurn.specificQuestion.isNullOrBlank()) {
                                Text(
                                    text = "Target Focus: \"${latestTurn.specificQuestion}\"",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x33101420),
                    border = BorderStroke(0.6.dp, CyberCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ACTIVE STATEMENT:",
                            color = personaColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = latestTurn.messageText,
                            color = CyberTextPrimary,
                            fontSize = 10.5.sp,
                            lineHeight = 14.5.sp
                        )

                        latestTurn.keyTakeaway?.let { takeaway ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = personaColor.copy(alpha = 0.12f),
                                border = BorderStroke(0.5.dp, personaColor.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = null,
                                        tint = personaColor,
                                        modifier = Modifier.size(9.dp)
                                    )
                                    Text(
                                        text = takeaway,
                                        color = personaColor,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Waiting state
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x20000000)
                ) {
                    Text(
                        text = if (isDeliberating) "${persona.agentName} is analyzing parameters and calculating counter-model..."
                        else "${persona.agentName} ready on standby. Directive: ${persona.directive.take(90)}...",
                        color = CyberTextMuted,
                        fontSize = 9.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // History preview if agent spoke multiple times in this session
            if (allAgentTurns.size > 1) {
                Text(
                    text = "Previous Arguments (${allAgentTurns.size - 1}):",
                    color = CyberTextMuted,
                    fontSize = 7.5.sp,
                    fontFamily = FontFamily.Monospace
                )
                allAgentTurns.dropLast(1).takeLast(2).forEach { prevTurn ->
                    Text(
                        text = "• ${prevTurn.messageText.take(65)}...",
                        color = CyberTextSecondary,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

/**
 * Vertical Clash Separator Bar between Left and Right Panes
 */
@Composable
private fun ClashSeparatorBar(
    leftPersona: AiAgentPersona,
    rightPersona: AiAgentPersona,
    isDeliberating: Boolean
) {
    Column(
        modifier = Modifier
            .width(26.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .weight(1f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(leftPersona.colorHex).copy(alpha = 0.2f),
                            NeonPurple,
                            Color(rightPersona.colorHex).copy(alpha = 0.2f)
                        )
                    )
                )
        )

        Surface(
            shape = CircleShape,
            color = if (isDeliberating) NeonPurple else CyberDarkSurface,
            border = BorderStroke(1.dp, if (isDeliberating) Color.White else CyberCardBorder),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = "Debate Clash",
                    tint = if (isDeliberating) Color.White else NeonCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .width(1.5.dp)
                .weight(1f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(rightPersona.colorHex).copy(alpha = 0.2f),
                            NeonPurple,
                            Color(leftPersona.colorHex).copy(alpha = 0.2f)
                        )
                    )
                )
        )
    }
}

/**
 * Horizontal Clash Bridge between Top and Bottom Panes
 */
@Composable
private fun HorizontalClashBridge(
    topPersona: AiAgentPersona,
    bottomPersona: AiAgentPersona,
    isDeliberating: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .height(1.5.dp)
                .weight(1f)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(topPersona.colorHex).copy(alpha = 0.3f),
                            NeonPurple,
                            Color(bottomPersona.colorHex).copy(alpha = 0.3f)
                        )
                    )
                )
        )

        Surface(
            shape = RoundedCornerShape(4.dp),
            color = if (isDeliberating) NeonPurple else CyberDarkSurface,
            border = BorderStroke(1.dp, if (isDeliberating) Color.White else CyberCardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = null,
                    tint = if (isDeliberating) Color.White else NeonCyan,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = if (isDeliberating) "⚔️ ACTIVE CROSS-EXAMINATION" else "🤝 COLLABORATIVE ALIGNMENT",
                    color = if (isDeliberating) Color.White else CyberTextSecondary,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Box(
            modifier = Modifier
                .height(1.5.dp)
                .weight(1f)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(bottomPersona.colorHex).copy(alpha = 0.3f),
                            NeonPurple,
                            Color(topPersona.colorHex).copy(alpha = 0.3f)
                        )
                    )
                )
        )
    }
}
