package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.UsbConnectionState
import com.example.system.UsbVsCodeBridge
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import java.util.Locale

@Composable
fun HolographicBridgeStatusHud(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    initialExpanded: Boolean = false,
    onNavigateToBridgeScreen: () -> Unit = { viewModel.selectTab(8) },
    onNavigateToHackerDeck: () -> Unit = { viewModel.selectTab(3) }
) {
    val connectionState by UsbVsCodeBridge.connectionState.collectAsState()
    val latencyMs by UsbVsCodeBridge.latencyMs.collectAsState()
    val targetHost by UsbVsCodeBridge.targetHost.collectAsState()
    val targetPort by UsbVsCodeBridge.targetPort.collectAsState()
    val pcTelemetry by UsbVsCodeBridge.pcHardwareTelemetry.collectAsState()
    val usbDiagnostics by viewModel.telemetryManager.usbHardwareDiagnostics.collectAsState()
    val isTransmittingData by UsbVsCodeBridge.isTransmittingData.collectAsState()
    val telemetryHistory by UsbVsCodeBridge.telemetryHistory.collectAsState()

    var isExpanded by remember { mutableStateOf(initialExpanded) }
    var selectedChartMetric by remember { mutableStateOf(0) } // 0: All, 1: CPU, 2: RAM, 3: Network

    val infiniteTransition = rememberInfiniteTransition(label = "hologram_hud")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAngle"
    )
    val scanlineY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanlineY"
    )

    // Breathing pulse animation when PC is actively transmitting data
    val dataBreathingHalo by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dataBreathingHalo"
    )
    val dataRippleScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dataRippleScale"
    )

    val isConnected = connectionState == UsbConnectionState.CONNECTED_ADB_SOCKET ||
            connectionState == UsbConnectionState.CONNECTED_USB_AOA ||
            connectionState == UsbConnectionState.SIMULATED_TEST_BRIDGE

    val primaryColor = when {
        connectionState == UsbConnectionState.CONNECTED_ADB_SOCKET -> NeonEmerald
        connectionState == UsbConnectionState.CONNECTED_USB_AOA -> NeonCyan
        connectionState == UsbConnectionState.SIMULATED_TEST_BRIDGE -> NeonPurple
        connectionState == UsbConnectionState.CONNECTING -> NeonAmber
        else -> NeonCoral
    }

    val statusLabel = when (connectionState) {
        UsbConnectionState.CONNECTED_ADB_SOCKET -> "ADB TUNNEL [ACTIVE]"
        UsbConnectionState.CONNECTED_USB_AOA -> "USB AOA 2.0 [LINKED]"
        UsbConnectionState.SIMULATED_TEST_BRIDGE -> "SMART PC BRIDGE [SIM]"
        UsbConnectionState.CONNECTING -> "HANDSHAKE PROBING..."
        UsbConnectionState.DISCONNECTED -> "STANDALONE / IDLE"
    }

    val healthScore = when {
        isConnected && latencyMs < 20 -> 98
        isConnected && latencyMs < 60 -> 92
        isConnected -> 84
        connectionState == UsbConnectionState.CONNECTING -> 50
        else -> 0
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                border = BorderStroke(
                    1.2.dp,
                    Brush.horizontalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.8f * pulseGlow),
                            NeonCyan.copy(alpha = 0.4f),
                            primaryColor.copy(alpha = 0.9f * pulseGlow)
                        )
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("holographic_bridge_status_hud"),
        color = Color(0xFF060D17).copy(alpha = 0.94f)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Holographic procedural cyber canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Diagonal cyber grid pattern
                val gridSpacing = 28.dp.toPx()
                for (x in 0..w.toInt() step gridSpacing.toInt()) {
                    drawLine(
                        color = primaryColor.copy(alpha = 0.04f),
                        start = Offset(x.toFloat(), 0f),
                        end = Offset(x.toFloat(), h),
                        strokeWidth = 1f
                    )
                }

                // Holographic scanline beam
                val beamY = h * scanlineY
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.25f * pulseGlow),
                            primaryColor.copy(alpha = 0.45f * pulseGlow),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, beamY),
                    end = Offset(w, beamY),
                    strokeWidth = 2.dp.toPx()
                )

                // Cyber corner accent brackets
                val cornerSize = 14.dp.toPx()
                val bracketStroke = 1.5.dp.toPx()
                // Top-Left
                drawPath(
                    path = Path().apply {
                        moveTo(0f, cornerSize)
                        lineTo(0f, 0f)
                        lineTo(cornerSize, 0f)
                    },
                    color = primaryColor.copy(alpha = 0.85f),
                    style = Stroke(bracketStroke)
                )
                // Top-Right
                drawPath(
                    path = Path().apply {
                        moveTo(w - cornerSize, 0f)
                        lineTo(w, 0f)
                        lineTo(w, cornerSize)
                    },
                    color = primaryColor.copy(alpha = 0.85f),
                    style = Stroke(bracketStroke)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Header Bar with Glowing Hologram Ring & Status Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                isExpanded = !isExpanded
                                viewModel.phoneController.hapticTick()
                            }
                    ) {
                        // Holographic Orbiting Indicator with Breathing Pulse when PC actively sends data
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val centerPt = Offset(size.width / 2, size.height / 2)
                                val baseRadius = size.minDimension / 2.3f
                                if (baseRadius <= 1f) return@Canvas

                                // Breathing pulse rings when transmitting data from connected PC
                                if (isTransmittingData || isConnected) {
                                    val pulseAlpha = if (isTransmittingData) {
                                        (1f - (dataRippleScale - 1f) / 0.6f).coerceIn(0f, 1f) * 0.7f
                                    } else {
                                        0.25f * pulseGlow
                                    }
                                    
                                    // Outer expanding ripple ring
                                    if (isTransmittingData) {
                                        drawCircle(
                                            color = primaryColor.copy(alpha = pulseAlpha),
                                            radius = baseRadius * dataRippleScale,
                                            style = Stroke(width = 1.6.dp.toPx())
                                        )
                                    }

                                    // Inner core breathing glow halo
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                primaryColor.copy(alpha = if (isTransmittingData) 0.55f * dataBreathingHalo else 0.2f * pulseGlow),
                                                primaryColor.copy(alpha = 0f)
                                            ),
                                            center = centerPt,
                                            radius = baseRadius * 1.3f
                                        ),
                                        radius = baseRadius * 1.3f
                                    )
                                }

                                rotate(rotationAngle) {
                                    drawCircle(
                                        color = primaryColor.copy(alpha = 0.45f * pulseGlow),
                                        radius = baseRadius,
                                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    // Orbiting energy dot
                                    drawCircle(
                                        color = primaryColor,
                                        radius = 2.5.dp.toPx(),
                                        center = Offset(size.width / 2, 2.dp.toPx())
                                    )
                                    if (isTransmittingData) {
                                        // Opposing energy node when data streams
                                        drawCircle(
                                            color = NeonCyan,
                                            radius = 2.dp.toPx(),
                                            center = Offset(size.width / 2, size.height - 2.dp.toPx())
                                        )
                                    }
                                }
                            }

                            Icon(
                                imageVector = if (isConnected) Icons.Default.Usb else Icons.Default.UsbOff,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "PC-ANDROID BRIDGE",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp
                                )

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = primaryColor.copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = statusLabel,
                                        color = primaryColor,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }

                                if (isTransmittingData) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = NeonEmerald.copy(alpha = 0.25f * dataBreathingHalo),
                                        border = BorderStroke(0.8.dp, NeonEmerald.copy(alpha = 0.8f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(NeonEmerald, CircleShape)
                                            )
                                            Text(
                                                text = "TX/RX",
                                                color = NeonEmerald,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isConnected) "HEALTH: $healthScore% • ${latencyMs}ms RTT" else "TARGET: $targetHost:$targetPort",
                                    color = CyberTextSecondary,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )

                                if (isConnected) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .background(NeonEmerald, CircleShape)
                                    )
                                    Text(
                                        text = "PORT $targetPort",
                                        color = NeonEmerald.copy(alpha = 0.85f),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    // Quick Toggle / Expand Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (isConnected) {
                                    UsbVsCodeBridge.queryPcDiagnostics()
                                    viewModel.phoneController.hapticTick()
                                } else {
                                    UsbVsCodeBridge.connectToPc(isSimulatedMode = false)
                                    viewModel.phoneController.hapticTick()
                                }
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("hologram_quick_action_btn")
                        ) {
                            Icon(
                                imageVector = if (isConnected) Icons.Default.Refresh else Icons.Default.FlashOn,
                                contentDescription = "Bridge Action",
                                tint = primaryColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                isExpanded = !isExpanded
                                viewModel.phoneController.hapticTick()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle Hologram Details",
                                tint = CyberTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Compact Quick Metric Ribbons (Always visible)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HologramMetricPill(
                        label = "LINK LATENCY",
                        value = if (isConnected) "${latencyMs}ms" else "--",
                        color = if (latencyMs < 20) NeonEmerald else if (latencyMs < 80) NeonAmber else NeonCoral,
                        modifier = Modifier.weight(1f)
                    )
                    HologramMetricPill(
                        label = "HOST CPU",
                        value = if (isConnected) "${pcTelemetry.hostCpuUsagePct.toInt()}%" else "--",
                        color = if (pcTelemetry.hostCpuUsagePct < 70) NeonCyan else NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                    HologramMetricPill(
                        label = "HOST RAM",
                        value = if (isConnected) "${pcTelemetry.hostRamUsedGb.toInt()}GB" else "--",
                        color = NeonPurple,
                        modifier = Modifier.weight(1f)
                    )
                    HologramMetricPill(
                        label = "BUS PHY",
                        value = if (isConnected) "480M" else "OFFLINE",
                        color = if (isConnected) NeonEmerald else CyberTextMuted,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Expandable Holographic Telemetry & Control Deck
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "⚡ LIVE COMPANION TELEMETRY MATRIX",
                                    color = primaryColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "HOST: ${if (isConnected) pcTelemetry.hostPlatform else "Awaiting ADB Link"}",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "TUNNEL: 127.0.0.1:$targetPort",
                                        color = NeonCyan,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "CPU CHIP: ${pcTelemetry.hostCpuModel.take(18)}",
                                        color = CyberTextSecondary,
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "ENDPOINTS: ${usbDiagnostics.endpoints.size} Active",
                                        color = CyberTextSecondary,
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // =========================================================================
                        // D3 / RECHARTS INSPIRED CYBER TELEMETRY TIME-SERIES VISUALIZER
                        // =========================================================================
                        HolographicTelemetryChartSection(
                            telemetryHistory = telemetryHistory,
                            selectedMetric = selectedChartMetric,
                            onSelectMetric = { selectedChartMetric = it },
                            primaryColor = primaryColor
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Holographic Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isConnected) {
                                        UsbVsCodeBridge.disconnect()
                                    } else {
                                        UsbVsCodeBridge.connectSimulatedDirectBridge()
                                    }
                                    viewModel.phoneController.hapticTick()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isConnected) Color(0xFF33111A) else NeonCyan.copy(alpha = 0.25f)
                                ),
                                border = BorderStroke(1.dp, if (isConnected) NeonCoral else NeonCyan),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("hologram_toggle_conn_btn")
                            ) {
                                Text(
                                    text = if (isConnected) "DISCONNECT" else "TEST SIMULATOR",
                                    color = if (isConnected) NeonCoral else NeonCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Button(
                                onClick = {
                                    onNavigateToBridgeScreen()
                                    viewModel.phoneController.hapticTick()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonPurple.copy(alpha = 0.25f)
                                ),
                                border = BorderStroke(1.dp, NeonPurple),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("hologram_open_bridge_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Terminal,
                                        contentDescription = null,
                                        tint = NeonPurple,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "PC BRIDGE DECK",
                                        color = NeonPurple,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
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
}

@Composable
private fun HologramMetricPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.40f),
        border = BorderStroke(0.6.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = CyberTextMuted,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Text(
                text = value,
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HolographicTelemetryChartSection(
    telemetryHistory: List<com.example.system.PcTelemetryDataPoint>,
    selectedMetric: Int,
    onSelectMetric: (Int) -> Unit,
    primaryColor: Color
) {
    // Generate fallback data points if stream is just beginning
    val displayPoints = remember(telemetryHistory) {
        if (telemetryHistory.isNotEmpty()) {
            telemetryHistory
        } else {
            val now = System.currentTimeMillis()
            (0..10).map { i ->
                val t = now - (10 - i) * 2000L
                com.example.system.PcTelemetryDataPoint(
                    timestampMs = t,
                    timeLabel = "${10 - i}s ago",
                    cpuPercent = (22f + kotlin.math.sin(i.toDouble()) * 12f).toFloat(),
                    ramUsedGb = 14.2 + (i % 3) * 0.4,
                    ramTotalGb = 32.0,
                    netRxKbps = 640f + (i * 80f),
                    netTxKbps = 180f + (i * 35f),
                    latencyMs = 8L
                )
            }
        }
    }

    val latest = displayPoints.lastOrNull()
    val latestCpu = latest?.cpuPercent ?: 0f
    val latestRam = latest?.ramUsedGb ?: 0.0
    val latestRx = latest?.netRxKbps ?: 0f
    val latestTx = latest?.netTxKbps ?: 0f

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF070F1C).copy(alpha = 0.85f),
        border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("holographic_telemetry_chart_card")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Header & Metric Filter Tabs (Recharts / D3 inspired controls)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(NeonCyan, CircleShape)
                    )
                    Text(
                        text = "REAL-TIME ADB TELEMETRY CHART",
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = "${displayPoints.size} SAMPLES",
                    color = CyberTextMuted,
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Metric Toggle Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val metricTabs = listOf("ALL", "CPU", "RAM", "NET I/O")
                metricTabs.forEachIndexed { index, tabTitle ->
                    val isSelected = selectedMetric == index
                    val tabColor = when (index) {
                        1 -> NeonAmber
                        2 -> NeonPurple
                        3 -> NeonEmerald
                        else -> NeonCyan
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) tabColor.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.4f),
                        border = BorderStroke(
                            if (isSelected) 1.dp else 0.5.dp,
                            if (isSelected) tabColor else CyberTextMuted.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectMetric(index) }
                            .testTag("chart_tab_${tabTitle.lowercase()}")
                    ) {
                        Text(
                            text = tabTitle,
                            color = if (isSelected) tabColor else CyberTextSecondary,
                            fontSize = 8.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live Chart Canvas (D3/Recharts-inspired smooth vector area chart)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF03070E))
                    .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val padBottom = 16.dp.toPx()
                    val padTop = 8.dp.toPx()
                    val chartHeight = h - padBottom - padTop
                    val pointsCount = displayPoints.size

                    // 1. Cyber Horizontal Gridlines (25%, 50%, 75%, 100%)
                    val levels = listOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)
                    levels.forEach { level ->
                        val y = padTop + chartHeight * (1f - level)
                        drawLine(
                            color = Color.White.copy(alpha = 0.07f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                    }

                    if (pointsCount < 2) return@Canvas

                    val stepX = w / (pointsCount - 1).coerceAtLeast(1)

                    // Helper to draw single metric series
                    fun drawSeries(
                        values: List<Float>,
                        maxVal: Float,
                        strokeColor: Color,
                        gradientColor: Color
                    ) {
                        val path = Path()
                        val fillPath = Path()

                        values.forEachIndexed { i, v ->
                            val x = i * stepX
                            val normalized = (v / maxVal.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val y = padTop + chartHeight * (1f - normalized)

                            if (i == 0) {
                                path.moveTo(x, y)
                                fillPath.moveTo(x, padTop + chartHeight)
                                fillPath.lineTo(x, y)
                            } else {
                                path.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }

                        fillPath.lineTo(w, padTop + chartHeight)
                        fillPath.close()

                        // Draw Area Fill
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    gradientColor.copy(alpha = 0.35f),
                                    gradientColor.copy(alpha = 0.02f)
                                ),
                                startY = padTop,
                                endY = padTop + chartHeight
                            )
                        )

                        // Draw Stroke Line
                        drawPath(
                            path = path,
                            color = strokeColor,
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Draw Current Point Glow Node
                        val lastNorm = (values.last() / maxVal.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val lastY = padTop + chartHeight * (1f - lastNorm)
                        val lastX = (values.size - 1) * stepX

                        drawCircle(
                            color = strokeColor.copy(alpha = 0.4f),
                            radius = 4.5.dp.toPx(),
                            center = Offset(lastX, lastY)
                        )
                        drawCircle(
                            color = strokeColor,
                            radius = 2.dp.toPx(),
                            center = Offset(lastX, lastY)
                        )
                    }

                    when (selectedMetric) {
                        1 -> {
                            // CPU LOAD ONLY
                            val cpuVals = displayPoints.map { it.cpuPercent }
                            drawSeries(cpuVals, 100f, NeonAmber, NeonAmber)
                        }
                        2 -> {
                            // RAM USAGE ONLY
                            val ramVals = displayPoints.map { it.ramUsedGb.toFloat() }
                            val maxRam = (displayPoints.firstOrNull()?.ramTotalGb?.toFloat() ?: 32f).coerceAtLeast(16f)
                            drawSeries(ramVals, maxRam, NeonPurple, NeonPurple)
                        }
                        3 -> {
                            // NETWORK I/O ONLY (Rx & Tx)
                            val rxVals = displayPoints.map { it.netRxKbps }
                            val txVals = displayPoints.map { it.netTxKbps }
                            val maxNet = (rxVals.maxOrNull() ?: 1000f).coerceAtLeast(1000f) * 1.2f
                            drawSeries(rxVals, maxNet, NeonEmerald, NeonEmerald)
                            drawSeries(txVals, maxNet, NeonCyan, NeonCyan)
                        }
                        else -> {
                            // ALL METRICS OVERLAID (Recharts Composite Area Style)
                            val cpuVals = displayPoints.map { it.cpuPercent }
                            val ramPctVals = displayPoints.map { (it.ramUsedGb / it.ramTotalGb * 100.0).toFloat() }
                            val netNormVals = displayPoints.map { ((it.netRxKbps + it.netTxKbps) / 20f).coerceIn(0f, 100f) }

                            drawSeries(cpuVals, 100f, NeonAmber, NeonAmber)
                            drawSeries(ramPctVals, 100f, NeonPurple, NeonPurple)
                            drawSeries(netNormVals, 100f, NeonCyan, NeonCyan)
                        }
                    }
                }

                // Grid scale indicator badges
                Text(
                    text = when (selectedMetric) {
                        1 -> "100%"
                        2 -> "${displayPoints.firstOrNull()?.ramTotalGb?.toInt() ?: 32}GB"
                        3 -> "2.0 MB/s"
                        else -> "100%"
                    },
                    color = CyberTextMuted,
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 4.dp, top = 2.dp)
                )

                Text(
                    text = "0",
                    color = CyberTextMuted,
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 4.dp, bottom = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Chart Metric Legend & Instant Telemetry Values
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendItem(
                        label = "CPU",
                        value = "${latestCpu.toInt()}%",
                        color = NeonAmber
                    )
                    ChartLegendItem(
                        label = "RAM",
                        value = "${String.format(java.util.Locale.US, "%.1f", latestRam)}GB",
                        color = NeonPurple
                    )
                    ChartLegendItem(
                        label = "RX",
                        value = "${latestRx.toInt()}K",
                        color = NeonEmerald
                    )
                    ChartLegendItem(
                        label = "TX",
                        value = "${latestTx.toInt()}K",
                        color = NeonCyan
                    )
                }

                Text(
                    text = "POLL: 1.8s",
                    color = CyberTextMuted,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun ChartLegendItem(
    label: String,
    value: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(color, RoundedCornerShape(1.dp))
        )
        Text(
            text = "$label: $value",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
