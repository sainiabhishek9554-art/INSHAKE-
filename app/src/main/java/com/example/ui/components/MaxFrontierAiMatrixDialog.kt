package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.system.max.optimization.MaxHybridSpeculativeEngine
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * All-In-One Master Frontier AI Matrix Cockpit.
 * Houses all 6 recommendations (Live Duplex, Vector Knowledge Graph, Quota Shield, Set-of-Mark, DAG MCTS Planner, Ambient Proactivity).
 */
@Composable
fun MaxFrontierAiMatrixDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val speculativeEngine = remember { MaxHybridSpeculativeEngine.getInstance(context) }
    val tokensSaved by speculativeEngine.totalTokensSaved.collectAsState()
    val quotaShieldActive by speculativeEngine.quotaShieldActive.collectAsState()

    var activeTab by remember { mutableStateOf("ALL") }
    var showLiveDuplexDialog by remember { mutableStateOf(false) }
    var showSomInspectorDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBlack.copy(alpha = 0.96f))
                .testTag("max_frontier_ai_matrix_dialog"),
            color = CyberBlack.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Frontier Matrix",
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "FRONTIER AI MATRIX 2026",
                                color = NeonCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "6 Autonomous AI Upgrades Active",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                    }
                }

                // Quota Resilience & Shield Ribbon
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = "Shield",
                                tint = NeonEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "QUOTA SHIELD: ${if (quotaShieldActive) "ENGAGED" else "STANDBY"}",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "+$tokensSaved TOKENS SAVED",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Matrix of all 6 Advanced Capabilities
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Live Duplex Quick Trigger Card
                    item {
                        FrontierCapabilityPillarCard(
                            pillarNumber = "01",
                            title = "Gemini Multimodal Live Duplex Stream",
                            subtitle = "Bidirectional PCM 24k continuous voice + 1 FPS real-time vision sight stream with sub-100ms barge-in interruption.",
                            accentColor = NeonCyan,
                            icon = Icons.Default.Mic,
                            buttonText = "OPEN LIVE COCKPIT",
                            onAction = { showLiveDuplexDialog = true }
                        )
                    }

                    // 2. Vector Knowledge Graph Card
                    item {
                        VectorKnowledgeGraphDeckView()
                    }

                    // 3. Autonomous DAG Task Planner & MCTS
                    item {
                        DagWorktreeCanvasView()
                    }

                    // 4. Set-of-Mark Visual Grounding
                    item {
                        FrontierCapabilityPillarCard(
                            pillarNumber = "04",
                            title = "Set-of-Mark (SoM) Omni-Screen Grounding",
                            subtitle = "Translates custom app interfaces and canvases into numbered visual marks [1], [2], [3] for automated AI gestures.",
                            accentColor = NeonAmber,
                            icon = Icons.Default.CropFree,
                            buttonText = "INSPECT SCREEN MARKS",
                            onAction = { showSomInspectorDialog = true }
                        )
                    }

                    // 5. Proactive Ambient Telemetry
                    item {
                        AmbientPredictiveInterventionCard()
                    }

                    // 6. Collaborative Shared Blackboard Canvas (Phase 3)
                    item {
                        MaxSharedBlackboardCanvas()
                    }

                    // 7. Sensory Audio/Haptics & Hardware IMU/Kernel (Phase 1 & Phase 2)
                    item {
                        MaxSensoryHardwareDeckView()
                    }
                }
            }
        }

        // Sub-dialogs
        GeminiLiveDuplexHudDialog(
            isOpen = showLiveDuplexDialog,
            onDismiss = { showLiveDuplexDialog = false }
        )

        SetOfMarkScreenInspectorDialog(
            isOpen = showSomInspectorDialog,
            onDismiss = { showSomInspectorDialog = false }
        )
    }
}

@Composable
fun FrontierCapabilityPillarCard(
    pillarNumber: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    buttonText: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CyberDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "UPGRADE $pillarNumber • ${title.uppercase()}",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = CyberTextSecondary,
                fontSize = 11.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.18f),
                border = androidx.compose.foundation.BorderStroke(1.dp, accentColor)
            ) {
                Text(
                    text = buttonText,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
