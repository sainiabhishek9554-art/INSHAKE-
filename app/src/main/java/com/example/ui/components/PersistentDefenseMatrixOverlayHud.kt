package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.example.data.model.DefconLevel
import com.example.ui.InshakeViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val NeonCyan = Color(0xFF00F0FF)
private val NeonEmerald = Color(0xFF10B981)
private val NeonAmber = Color(0xFFF59E0B)
private val NeonCoral = Color(0xFFFF3366)
private val StealthRed = Color(0xFFFF2A2A)

/**
 * Immersive, semi-transparent overlay mode for the Visual Defense Matrix that persists over other app screens
 * for constant monitoring.
 */
@Composable
fun PersistentDefenseMatrixOverlayHud(
    viewModel: InshakeViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val defconLevel by viewModel.defconLevel.collectAsState()
    val defenseNodes by viewModel.defenseMatrixNodes.collectAsState()
    val threats by viewModel.heuristicThreats.collectAsState()
    val packetStats by viewModel.packetInspectionStats.collectAsState()
    val panicState by viewModel.panicLockdownState.collectAsState()
    val opacity by viewModel.defenseMatrixOverlayOpacity.collectAsState()
    val isMinimized by viewModel.defenseMatrixOverlayMinimized.collectAsState()

    var offsetX by remember { mutableFloatStateOf(16f) }
    var offsetY by remember { mutableFloatStateOf(90f) }
    var showOpacitySlider by remember { mutableStateOf(false) }

    val isLockdown = panicState.isPanicLockdownActive
    val primaryColor = if (isLockdown) StealthRed else Color(defconLevel.colorHex)
    val cardBackground = Color(0xFF060B12).copy(alpha = opacity)

    val infiniteTransition = rememberInfiniteTransition(label = "hud_radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hud_sweep"
    )

    val unmitigatedThreats = threats.filter { !it.isMitigated }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Pass-through container so touch can reach other components unless clicking the HUD card
            }
    ) {
        if (isMinimized) {
            // Minimized Floating Cyber Pill
            Surface(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .testTag("persistent_defense_matrix_minimized_pill"),
                shape = RoundedCornerShape(24.dp),
                color = cardBackground,
                border = BorderStroke(1.5.dp, primaryColor),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag",
                        tint = primaryColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )

                    Text(
                        text = if (isLockdown) "STEALTH LOCKDOWN" else "${defconLevel.label} • ${packetStats.packetsPerSecond} p/s",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    if (unmitigatedThreats.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonCoral.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, NeonCoral)
                        ) {
                            Text(
                                text = "${unmitigatedThreats.size} THREATS",
                                color = NeonCoral,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.toggleDefenseMatrixOverlayMinimized() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ExpandMore, contentDescription = "Expand", tint = primaryColor, modifier = Modifier.size(16.dp))
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                    }
                }
            }
        } else {
            // Full Semi-Transparent Floating Defense Matrix HUD Window
            Surface(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .widthIn(min = 320.dp, max = 380.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .animateContentSize()
                    .testTag("persistent_defense_matrix_expanded_hud"),
                shape = RoundedCornerShape(16.dp),
                color = cardBackground,
                border = BorderStroke(1.5.dp, primaryColor),
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header Bar (Grip + Title + Action Controls)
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
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag HUD",
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isLockdown) "DEFENSE MATRIX [STEALTH]" else "DEFENSE MATRIX HUD",
                                color = primaryColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Opacity Control Button
                            IconButton(
                                onClick = { showOpacitySlider = !showOpacitySlider },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Opacity",
                                    tint = if (showOpacitySlider) primaryColor else Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            // Minimize to Pill Button
                            IconButton(
                                onClick = { viewModel.toggleDefenseMatrixOverlayMinimized() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandLess,
                                    contentDescription = "Minimize",
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            // Close Overlay
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Collapsible Opacity Tuning Slider
                    AnimatedVisibility(visible = showOpacitySlider) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF0D1520).copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("HUD TRANSPARENCY:", color = primaryColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                    Text("${(opacity * 100).toInt()}% OPACITY", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = opacity,
                                    onValueChange = { viewModel.setDefenseMatrixOverlayOpacity(it) },
                                    valueRange = 0.3f..1.0f,
                                    steps = 7,
                                    colors = SliderDefaults.colors(
                                        thumbColor = primaryColor,
                                        activeTrackColor = primaryColor,
                                        inactiveTrackColor = Color.DarkGray
                                    )
                                )
                            }
                        }
                    }

                    // Telemetry & Packet Inspection Summary Bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF03070E).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("IDS THROUGHPUT", color = primaryColor, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                Text("${packetStats.packetsPerSecond} pkts/s • ${packetStats.throughputMbps} Mb/s", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("ANOMALIES DROPPED", color = NeonCoral, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                Text("${packetStats.anomalousPacketsDropped} eBPF drops", color = NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }

                    // Semi-Transparent Rotating Radar Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF02050A).copy(alpha = 0.85f))
                            .border(1.dp, primaryColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = kotlin.math.min(size.width, size.height) * 0.42f

                            // Concentric rings
                            for (i in 1..3) {
                                val r = maxRadius * (i / 3f)
                                drawCircle(
                                    color = primaryColor.copy(alpha = 0.15f),
                                    radius = r,
                                    center = center,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }

                            // Crosshairs
                            drawLine(
                                color = primaryColor.copy(alpha = 0.18f),
                                start = Offset(center.x - maxRadius, center.y),
                                end = Offset(center.x + maxRadius, center.y),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = primaryColor.copy(alpha = 0.18f),
                                start = Offset(center.x, center.y - maxRadius),
                                end = Offset(center.x, center.y + maxRadius),
                                strokeWidth = 1.dp.toPx()
                            )

                            // Sweep line
                            val sweepRad = Math.toRadians(sweepAngle.toDouble())
                            val sweepEnd = Offset(
                                (center.x + maxRadius * cos(sweepRad)).toFloat(),
                                (center.y + maxRadius * sin(sweepRad)).toFloat()
                            )
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(primaryColor.copy(alpha = 0.8f), primaryColor.copy(alpha = 0.04f)),
                                    start = center,
                                    end = sweepEnd
                                ),
                                start = center,
                                end = sweepEnd,
                                strokeWidth = 2.dp.toPx()
                            )

                            // Nodes
                            val nodeCount = defenseNodes.size
                            for (i in 0 until nodeCount) {
                                val angle = Math.toRadians((i * (360f / nodeCount) - 90f).toDouble())
                                val nodeRadius = maxRadius * 0.74f
                                val nodePos = Offset(
                                    (center.x + nodeRadius * cos(angle)).toFloat(),
                                    (center.y + nodeRadius * sin(angle)).toFloat()
                                )
                                val node = defenseNodes[i]
                                val nodeColor = when (node.status) {
                                    "HARDENED" -> NeonEmerald
                                    "ELEVATED_RISK" -> NeonAmber
                                    else -> NeonCoral
                                }

                                drawCircle(
                                    color = nodeColor.copy(alpha = 0.3f),
                                    radius = 7.dp.toPx(),
                                    center = nodePos
                                )
                                drawCircle(
                                    color = nodeColor,
                                    radius = 4.dp.toPx(),
                                    center = nodePos
                                )
                            }

                            // Center dot
                            drawCircle(
                                color = primaryColor,
                                radius = 3.dp.toPx(),
                                center = center
                            )
                        }

                        // Center Status Overlay Badge
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isLockdown) "LOCKDOWN" else defconLevel.label,
                                color = primaryColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${defenseNodes.count { it.status == "HARDENED" }}/${defenseNodes.size} HARDENED",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Active Threats Alert Strip
                    if (unmitigatedThreats.isNotEmpty()) {
                        val firstThreat = unmitigatedThreats.first()
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = NeonCoral.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonCoral)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = firstThreat.title,
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { viewModel.mitigateThreat(firstThreat.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("MITIGATE", color = Color.Black, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Action Controls: Panic Trigger / Export JSON / Fullscreen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLockdown) {
                            Button(
                                onClick = { viewModel.resetPanicLockdown() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(imageVector = Icons.Default.LockOpen, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("DISARM", color = Color.Black, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { viewModel.triggerPanicLockdown("PERSISTENT HUD PANIC TRIGGER") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("hud_panic_trigger_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCoral.copy(alpha = 0.25f)),
                                border = BorderStroke(1.dp, NeonCoral),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(imageVector = Icons.Default.WarningAmber, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PANIC WIPE", color = NeonCoral, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Export JSON Button
                        Button(
                            onClick = {
                                val path = viewModel.exportDefenseMatrixLogsToJsonFile()
                                if (path.isNotEmpty()) {
                                    Toast.makeText(context, "Exported JSON to: $path (Copied to Clipboard)", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("hud_export_json_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, NeonCyan),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("EXPORT JSON", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }

                        // Open Hacker Deck Tab
                        Button(
                            onClick = {
                                viewModel.selectTab(3)
                            },
                            modifier = Modifier
                                .size(34.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(imageVector = Icons.Default.OpenInFull, contentDescription = "Full Deck", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
