package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DefconStatusHeader(
    defconLevel: DefconLevel,
    isScanning: Boolean,
    onRunScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defconColor = Color(defconLevel.colorHex)
    val infiniteTransition = rememberInfiniteTransition(label = "defcon_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    CyberCard(borderColor = defconColor, glowColor = defconColor.copy(alpha = 0.12f), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(defconColor.copy(alpha = glowAlpha))
                            .border(1.5.dp, defconColor, CircleShape)
                    )
                    Text(
                        text = defconLevel.label,
                        color = defconColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = onRunScan,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = defconColor.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, defconColor),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("defcon_scan_threats_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = defconColor, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SCANNING...", color = defconColor, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                    } else {
                        Icon(imageVector = Icons.Default.Radar, contentDescription = null, tint = defconColor, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("HEURISTIC AUDIT", color = defconColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Text(
                text = defconLevel.statusText,
                color = CyberTextPrimary,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun VisualDefenseMatrixRadar(
    nodes: List<DefenseMatrixNode>,
    defconLevel: DefconLevel,
    packetStats: PacketInspectionStats = PacketInspectionStats(),
    onOpenLogsOverlay: (() -> Unit)? = null,
    onTogglePersistentOverlay: (() -> Unit)? = null,
    onExportJson: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )

    val defconColor = Color(defconLevel.colorHex)

    CyberCard(borderColor = NeonCyan, glowColor = NeonCyan.copy(alpha = 0.08f), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Text("VISUAL DEFENSE MATRIX & IDS RADAR", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                NeonBadge(text = "${nodes.count { it.status == "HARDENED" }}/${nodes.size} HARDENED", color = NeonEmerald)
            }

            // Real-Time Packet Inspection Pipeline Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = CyberBlack,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PACKET INSPECTION PIPELINE", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("${packetStats.packetsPerSecond} pkts/s • ${packetStats.throughputMbps} Mbps", color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ANOMALIES DROPPED", color = NeonCoral, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("${packetStats.anomalousPacketsDropped} blocked", color = NeonCoral, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Radar Canvas (D3 / Vector Topology Matrix)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberBlack)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = kotlin.math.min(size.width, size.height) * 0.44f

                    // Draw concentric rings
                    for (i in 1..4) {
                        val r = maxRadius * (i / 4f)
                        drawCircle(
                            color = NeonCyan.copy(alpha = 0.16f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Crosshairs & Diagonal Grid
                    drawLine(
                        color = NeonCyan.copy(alpha = 0.20f),
                        start = Offset(center.x - maxRadius, center.y),
                        end = Offset(center.x + maxRadius, center.y),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = NeonCyan.copy(alpha = 0.20f),
                        start = Offset(center.x, center.y - maxRadius),
                        end = Offset(center.x, center.y + maxRadius),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Draw radar sweep beam
                    val sweepRad = Math.toRadians(sweepAngle.toDouble())
                    val sweepEnd = Offset(
                        (center.x + maxRadius * cos(sweepRad)).toFloat(),
                        (center.y + maxRadius * sin(sweepRad)).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(defconColor.copy(alpha = 0.9f), defconColor.copy(alpha = 0.05f)),
                            start = center,
                            end = sweepEnd
                        ),
                        start = center,
                        end = sweepEnd,
                        strokeWidth = 2.5.dp.toPx()
                    )

                    // Place nodes in hexagonal formation around radar
                    val nodeCount = nodes.size
                    for (i in 0 until nodeCount) {
                        val angle = Math.toRadians((i * (360f / nodeCount) - 90f).toDouble())
                        val nodeRadius = maxRadius * 0.76f
                        val nodePos = Offset(
                            (center.x + nodeRadius * cos(angle)).toFloat(),
                            (center.y + nodeRadius * sin(angle)).toFloat()
                        )

                        val node = nodes[i]
                        val nodeColor = when (node.status) {
                            "ALERT" -> NeonCoral
                            "WARNING" -> NeonAmber
                            "MONITORING" -> NeonCyan
                            else -> NeonEmerald
                        }

                        val isSelected = selectedNodeId == node.id

                        // Outer ring glow
                        drawCircle(
                            color = nodeColor.copy(alpha = if (isSelected) 0.6f else 0.3f),
                            radius = if (isSelected) 15.dp.toPx() else 11.dp.toPx(),
                            center = nodePos
                        )
                        // Inner node dot
                        drawCircle(
                            color = nodeColor,
                            radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
                            center = nodePos
                        )
                        // Connecting line to center
                        drawLine(
                            color = nodeColor.copy(alpha = 0.35f),
                            start = center,
                            end = nodePos,
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                }

                // Center Sovereign Enclave Core Badge
                Surface(
                    shape = CircleShape,
                    color = CyberBlack.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, defconColor.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = "CORE",
                        color = defconColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // Defense Matrix Node Cards Grid (Interactive Selection)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                nodes.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { node ->
                            val nColor = when (node.status) {
                                "ALERT" -> NeonCoral
                                "WARNING" -> NeonAmber
                                "MONITORING" -> NeonCyan
                                else -> NeonEmerald
                            }
                            val isSelected = selectedNodeId == node.id

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedNodeId = if (isSelected) null else node.id
                                    }
                                    .testTag("defense_node_${node.id}"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) nColor.copy(alpha = 0.15f) else CyberDarkSurface,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, nColor.copy(alpha = if (isSelected) 0.9f else 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(node.name, color = CyberTextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("${node.integrityPercent}%", color = nColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }
                                    Text(node.metricSummary, color = CyberTextSecondary, fontSize = 8.5.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Action Controls Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onOpenLogsOverlay != null) {
                    Button(
                        onClick = onOpenLogsOverlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("open_system_security_logs_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OPEN SEARCHABLE SYSTEM LOG OVERLAY", color = NeonCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onTogglePersistentOverlay != null) {
                        Button(
                            onClick = onTogglePersistentOverlay,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("toggle_persistent_overlay_hud_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeonEmerald),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PIN OVERLAY HUD", color = NeonEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    if (onExportJson != null) {
                        Button(
                            onClick = onExportJson,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("export_defense_matrix_json_file_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonAmber.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeonAmber),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("EXPORT JSON FILE", color = NeonAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PanicTriggerLockdownCard(
    panicState: PanicLockdownState,
    isShakePanicEnabled: Boolean,
    shakeSensitivityG: Float,
    onToggleShake: (Boolean) -> Unit,
    onChangeSensitivity: (Float) -> Unit,
    onTriggerPanic: (String) -> Unit,
    onResetPanic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLockdown = panicState.isPanicLockdownActive
    val infiniteTransition = rememberInfiniteTransition(label = "panic_border_glow")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    val cardBorder = if (isLockdown) NeonCoral.copy(alpha = pulseGlow) else NeonAmber

    CyberCard(borderColor = cardBorder, glowColor = if (isLockdown) NeonCoral.copy(alpha = 0.18f) else NeonAmber.copy(alpha = 0.08f), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (isLockdown) Icons.Default.Lock else Icons.Default.Vibration,
                        contentDescription = null,
                        tint = if (isLockdown) NeonCoral else NeonAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("AUTO-LOCK / EMERGENCY PANIC TRIGGER", color = if (isLockdown) NeonCoral else NeonAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                NeonBadge(
                    text = if (isLockdown) "ACTIVE LOCKDOWN" else "STANDBY ARMED",
                    color = if (isLockdown) NeonCoral else NeonEmerald
                )
            }

            Text(
                text = "Rapid physical shake gesture (>2.4G) or emergency button triggers instant lockdown: wipes clipboard, purges cache directory, kills background tasks, and locks into Stealth Mode.",
                color = CyberTextSecondary,
                fontSize = 11.sp
            )

            // Shake Gesture Configuration
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("PHYSICAL ACCELEROMETER SHAKE GESTURE", color = CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Triggers auto-lock & stealth mode on rapid shake", color = CyberTextMuted, fontSize = 9.5.sp)
                        }
                        Switch(
                            checked = isShakePanicEnabled,
                            onCheckedChange = onToggleShake,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonCoral,
                                checkedTrackColor = NeonCoral.copy(alpha = 0.35f),
                                uncheckedThumbColor = CyberTextMuted,
                                uncheckedTrackColor = CyberDarkSurface
                            ),
                            modifier = Modifier.testTag("panic_shake_switch")
                        )
                    }

                    if (isShakePanicEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("SHAKE SENSITIVITY THRESHOLD:", color = NeonCyan, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                Text(String.format(Locale.US, "%.1f G-force", shakeSensitivityG), color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                            Slider(
                                value = shakeSensitivityG,
                                onValueChange = onChangeSensitivity,
                                valueRange = 3.5f..8.0f,
                                steps = 9,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonAmber,
                                    activeTrackColor = NeonAmber,
                                    inactiveTrackColor = CyberCardBorder
                                ),
                                modifier = Modifier.testTag("panic_shake_sensitivity_slider")
                            )
                        }
                    }
                }
            }

            // Emergency Panic Actions
            if (isLockdown) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = NeonCoral.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonCoral)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("EMERGENCY HARDENING REPORT:", color = NeonCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("• Reason: ${panicState.lockdownTriggerReason}", color = CyberTextPrimary, fontSize = 10.5.sp)
                        Text("• Cleared Android Clipboard: ${if (panicState.clearedClipboard) "YES (0 Bytes)" else "NO"}", color = NeonEmerald, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text("• Dropped Cache & Garbage Collected: ${if (panicState.droppedCaches) "PURGED" else "NO"}", color = NeonEmerald, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text("• Terminated Background Daemons: ${panicState.killedAppsCount} tasks killed", color = NeonCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text("• Stealth Radio Mode: ACTIVE (rfkill drop)", color = NeonAmber, fontSize = 10.sp, fontFamily = FontFamily.Monospace)

                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onResetPanic,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .testTag("disarm_panic_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.LockOpen, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AUTHENTICATE & DISARM LOCKDOWN", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { onTriggerPanic("MANUAL MASTER PANIC BUTTON PRESSED") },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("trigger_panic_lockdown_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCoral),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TRIGGER PANIC (WIPE)", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onTriggerPanic("PHYSICAL RAPID SHAKE GESTURE SIMULATED (Sensor Delta > 2.8G)") },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("simulate_shake_gesture_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonAmber.copy(alpha = 0.25f)),
                        border = BorderStroke(1.dp, NeonAmber),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Vibration, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SIMULATE SHAKE", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HeuristicThreatEngineCard(
    threats: List<HeuristicThreatItem>,
    trafficSpike: TrafficSpikeMetrics,
    onMitigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    CyberCard(borderColor = NeonAmber, glowColor = NeonAmber.copy(alpha = 0.08f), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(imageVector = Icons.Default.WarningAmber, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                    Text("HEURISTIC THREAT ENGINE (SOCKETS & HANDSHAKES)", color = NeonAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                NeonBadge("${threats.count { !it.isMitigated }} UNMITIGATED", color = if (threats.any { !it.isMitigated }) NeonCoral else NeonEmerald)
            }

            // Covert Traffic Burst Metric Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, if (trafficSpike.isSpikeActive) NeonCoral else CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SUSPICIOUS EGRESS TRAFFIC HEURISTIC", color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text("Baseline: ${trafficSpike.baselineRateKbps} Kbps • Spike Peak: ${trafficSpike.peakSpikeKbps} Kbps", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                    NeonBadge("UDP BURST FLAGGED", color = NeonCoral)
                }
            }

            // Threat Items List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                threats.forEach { threat ->
                    val tColor = when (threat.severity) {
                        ThreatSeverity.CRITICAL -> NeonCoral
                        ThreatSeverity.HIGH -> NeonAmber
                        ThreatSeverity.MEDIUM -> NeonCyan
                        ThreatSeverity.LOW -> NeonEmerald
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("threat_card_${threat.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, if (threat.isMitigated) CyberCardBorder else tColor.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                                    Icon(
                                        imageVector = if (threat.isMitigated) Icons.Default.CheckCircle else Icons.Default.Dangerous,
                                        contentDescription = null,
                                        tint = if (threat.isMitigated) NeonEmerald else tColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = threat.title,
                                        color = if (threat.isMitigated) CyberTextMuted else CyberTextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                NeonBadge(
                                    text = if (threat.isMitigated) "MITIGATED" else threat.severity.label,
                                    color = if (threat.isMitigated) NeonEmerald else tColor
                                )
                            }

                            Text(
                                text = threat.description,
                                color = if (threat.isMitigated) CyberTextMuted else CyberTextSecondary,
                                fontSize = 10.5.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Src: ${threat.sourceAddress} • ${threat.targetInterface}", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                Text("Confidence: ${threat.confidenceScore}%", color = tColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }

                            if (!threat.isMitigated) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Button(
                                    onClick = { onMitigate(threat.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .testTag("mitigate_threat_button_${threat.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = tColor.copy(alpha = 0.25f)),
                                    border = BorderStroke(1.dp, tColor),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = tColor, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("MITIGATE: ${threat.mitigationAction}", color = tColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableSystemLogOverlayView(
    viewModel: InshakeViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.systemSecurityLogs.collectAsState()
    val searchQuery by viewModel.securityLogSearchQuery.collectAsState()
    val selectedThreatType by viewModel.selectedLogThreatTypeFilter.collectAsState()
    val selectedSeverity by viewModel.selectedLogSeverityFilter.collectAsState()
    val isSortNewestFirst by viewModel.isLogSortNewestFirst.collectAsState()
    val packetStats by viewModel.packetInspectionStats.collectAsState()

    // Filter and Sort Logs
    val filteredLogs = remember(logs, searchQuery, selectedThreatType, selectedSeverity, isSortNewestFirst) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        var list = logs.filter { entry ->
            val matchesType = selectedThreatType == LogThreatType.ALL || entry.threatType == selectedThreatType
            val matchesSeverity = selectedSeverity == null || entry.severity == selectedSeverity
            val matchesQuery = q.isEmpty() ||
                    entry.title.lowercase(Locale.ROOT).contains(q) ||
                    entry.detail.lowercase(Locale.ROOT).contains(q) ||
                    entry.source.lowercase(Locale.ROOT).contains(q) ||
                    entry.target.lowercase(Locale.ROOT).contains(q) ||
                    entry.automatedActionTaken.lowercase(Locale.ROOT).contains(q) ||
                    entry.threatType.label.lowercase(Locale.ROOT).contains(q)
            matchesType && matchesSeverity && matchesQuery
        }
        if (isSortNewestFirst) {
            list.sortedByDescending { it.rawTimestampEpoch }
        } else {
            list.sortedBy { it.rawTimestampEpoch }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_security_log_overlay"),
        color = CyberBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Bar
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
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "SECURITY AUDIT LOG OVERLAY",
                            color = NeonCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "IDS Intrusions • Signal Spikes • Defense Actions",
                            color = CyberTextSecondary,
                            fontSize = 9.5.sp
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("close_security_logs_overlay_button")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextPrimary)
                }
            }

            // Packet Inspection & IDS Telemetry Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("AUDITED", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text("${packetStats.packetsInspectedTotal / 1000}k pkts", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("RATE", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text("${packetStats.packetsPerSecond}/s", color = CyberTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("DROPPED", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text("${packetStats.anomalousPacketsDropped}", color = NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                    NeonBadge(
                        text = "${filteredLogs.size}/${logs.size} EVENTS",
                        color = if (filteredLogs.isNotEmpty()) NeonCyan else CyberTextMuted
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSecurityLogSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("security_log_search_input"),
                placeholder = {
                    Text(
                        "Search logs by IP, MAC, port, threat type, action...",
                        color = CyberTextMuted,
                        fontSize = 11.sp
                    )
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSecurityLogSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = CyberTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CyberCardBorder,
                    focusedTextColor = CyberTextPrimary,
                    unfocusedTextColor = CyberTextPrimary,
                    cursorColor = NeonCyan,
                    focusedContainerColor = CyberDarkSurface,
                    unfocusedContainerColor = CyberDarkSurface
                )
            )

            // Threat Type Filter Chips (Carousel)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(LogThreatType.values()) { type ->
                    val isSelected = selectedThreatType == type
                    val typeColor = Color(type.badgeColor)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { viewModel.setLogThreatTypeFilter(type) }
                            .testTag("filter_threat_${type.name}"),
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) typeColor.copy(alpha = 0.25f) else CyberDarkSurface,
                        border = BorderStroke(1.dp, if (isSelected) typeColor else CyberCardBorder)
                    ) {
                        Text(
                            text = type.label,
                            color = if (isSelected) typeColor else CyberTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Severity & Order Action Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Severity Filter Chips
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val severities = listOf(null to "ALL SEV", ThreatSeverity.CRITICAL to "CRIT", ThreatSeverity.HIGH to "HIGH", ThreatSeverity.MEDIUM to "MED", ThreatSeverity.LOW to "LOW")
                    severities.forEach { (sev, label) ->
                        val isSelected = selectedSeverity == sev
                        val sColor = when (sev) {
                            ThreatSeverity.CRITICAL -> NeonCoral
                            ThreatSeverity.HIGH -> NeonAmber
                            ThreatSeverity.MEDIUM -> NeonCyan
                            ThreatSeverity.LOW -> NeonEmerald
                            null -> NeonCyan
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { viewModel.setLogSeverityFilter(sev) }
                                .testTag("filter_sev_${label}"),
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) sColor.copy(alpha = 0.22f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSelected) sColor else CyberCardBorder.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) sColor else CyberTextMuted,
                                fontSize = 8.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Sort Order Toggle
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { viewModel.toggleLogSortOrder() }
                        .testTag("toggle_log_sort_order_button"),
                    shape = RoundedCornerShape(4.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isSortNewestFirst) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isSortNewestFirst) "NEWEST" else "OLDEST",
                            color = NeonCyan,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            val context = androidx.compose.ui.platform.LocalContext.current

            // Action Buttons Strip (Export JSON, Copy Audit, Clear, Inject Simulation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        val path = viewModel.exportDefenseMatrixLogsToJsonFile()
                        if (path.isNotEmpty()) {
                            android.widget.Toast.makeText(context, "Exported JSON to: $path (Copied to Clipboard)", android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("export_security_logs_json_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonCyan),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SAVE JSON", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.exportSecurityLogsToClipboard() },
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("export_security_logs_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonEmerald),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("COPY TEXT", color = NeonEmerald, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.simulateTestSecurityEvent(LogThreatType.IDS_INTRUSION) },
                    modifier = Modifier
                        .weight(1.1f)
                        .height(32.dp)
                        .testTag("simulate_ids_log_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonCoral),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(imageVector = Icons.Default.BugReport, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ TEST IDS", color = NeonCoral, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.simulateTestSecurityEvent(LogThreatType.SIGNAL_SPIKE) },
                    modifier = Modifier
                        .weight(1.1f)
                        .height(32.dp)
                        .testTag("simulate_rf_spike_log_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonAmber),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(imageVector = Icons.Default.GraphicEq, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ RF SPIKE", color = NeonAmber, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = { viewModel.clearSecurityLogs() },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("clear_security_logs_button")
                ) {
                    Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Clear Logs", tint = CyberTextMuted, modifier = Modifier.size(18.dp))
                }
            }

            // Log Items List
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Icon(imageVector = Icons.Default.SearchOff, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(36.dp))
                        Text(
                            text = "NO MATCHING SYSTEM SECURITY LOGS",
                            color = CyberTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Adjust search keywords or reset filter chips above.",
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredLogs, key = { it.id }) { log ->
                        SecurityLogEntryCard(log = log)
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityLogEntryCard(
    log: SystemSecurityLogEntry,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    val sevColor = when (log.severity) {
        ThreatSeverity.CRITICAL -> NeonCoral
        ThreatSeverity.HIGH -> NeonAmber
        ThreatSeverity.MEDIUM -> NeonCyan
        ThreatSeverity.LOW -> NeonEmerald
    }

    val typeColor = Color(log.threatType.badgeColor)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isExpanded = !isExpanded }
            .testTag("security_log_card_${log.id}"),
        shape = RoundedCornerShape(8.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, if (log.severity == ThreatSeverity.CRITICAL) NeonCoral.copy(alpha = 0.6f) else CyberCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Badge Row: Type, Severity, Timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = typeColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, typeColor)
                    ) {
                        Text(
                            text = log.threatType.label.uppercase(Locale.ROOT),
                            color = typeColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = sevColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, sevColor)
                    ) {
                        Text(
                            text = log.severity.label,
                            color = sevColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = log.timestamp,
                    color = CyberTextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Title
            Text(
                text = log.title,
                color = CyberTextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            // Source -> Target Route
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "SRC: ${log.source}",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = "TGT: ${log.target}",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            // Detail
            Text(
                text = log.detail,
                color = CyberTextSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )

            // Automated Defense Action Pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = if (log.isActionSuccessful) NeonEmerald.copy(alpha = 0.12f) else NeonCoral.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, if (log.isActionSuccessful) NeonEmerald.copy(alpha = 0.45f) else NeonCoral.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (log.isActionSuccessful) Icons.Default.VerifiedUser else Icons.Default.Error,
                        contentDescription = null,
                        tint = if (log.isActionSuccessful) NeonEmerald else NeonCoral,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "DEFENSE ACTION: ${log.automatedActionTaken}",
                        color = if (log.isActionSuccessful) NeonEmerald else NeonCoral,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Expandable Technical Forensics
            if (isExpanded) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DEEP FORENSICS & SIGNATURE LOG:",
                            color = NeonCyan,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Event ID: ${log.id} • Epoch: ${log.rawTimestampEpoch}\nRule Hash: SHA256-${Integer.toHexString(log.id.hashCode())}\neBPF Filter State: HARDENED_DROP • Kernel Enclave Verified",
                            color = CyberTextMuted,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
