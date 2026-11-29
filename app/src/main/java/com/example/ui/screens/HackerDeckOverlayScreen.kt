package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.example.system.UsbConnectionManager
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.telemetry.CpuTelemetry
import com.example.data.telemetry.HackerTerminalLogEntry
import com.example.data.telemetry.HardwareTelemetry
import com.example.data.telemetry.MemoryTelemetry
import com.example.data.telemetry.NetworkDiagnosticTelemetry
import com.example.data.telemetry.TerminalThemePreset
import com.example.data.telemetry.UsbHardwareDiagnosticsTelemetry
import com.example.data.telemetry.UsbEndpointTelemetry
import com.example.data.model.*
import com.example.ui.InshakeViewModel
import com.example.ui.components.HackerDeckVoiceCommanderBar
import java.util.Locale
import kotlin.math.sin

@Composable
fun HackerDeckOverlayScreen(
    viewModel: InshakeViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetryManager = viewModel.telemetryManager
    val cpu by telemetryManager.cpuTelemetry.collectAsState()
    val mem by telemetryManager.memoryTelemetry.collectAsState()
    val net by telemetryManager.networkTelemetry.collectAsState()
    val hw by telemetryManager.hardwareTelemetry.collectAsState()
    val logs by telemetryManager.terminalLogs.collectAsState()
    val themePreset by telemetryManager.selectedTheme.collectAsState()
    val isScanlines by telemetryManager.isScanlinesEnabled.collectAsState()
    val isPaused by telemetryManager.isTelemetryPaused.collectAsState()
    val usbDiag by telemetryManager.usbHardwareDiagnostics.collectAsState()
    val pcTelemetry by viewModel.bridge.pcHardwareTelemetry.collectAsState()
    val isSecurityLogOverlayOpen by viewModel.isSecurityLogOverlayOpen.collectAsState()

    val defconLevel by viewModel.defconLevel.collectAsState()
    val defenseNodes by viewModel.defenseMatrixNodes.collectAsState()
    val heuristicThreats by viewModel.heuristicThreats.collectAsState()
    val trafficSpikes by viewModel.trafficSpikeMetrics.collectAsState()
    val panicState by viewModel.panicLockdownState.collectAsState()
    val isShakePanicEnabled by viewModel.isShakePanicEnabled.collectAsState()
    val shakeSensitivityG by viewModel.shakeSensitivityG.collectAsState()
    val isHeuristicScanning by viewModel.isCyberSecurityScanning.collectAsState()
    val packetStats by viewModel.packetInspectionStats.collectAsState()

    val selectedRfBand by viewModel.selectedRfBand.collectAsState()
    val rfPeaks by viewModel.rfSignalPeaks.collectAsState()
    val bleReports by viewModel.bleBeaconSpoofReports.collectAsState()
    val rogueApAlerts by viewModel.rogueApAlerts.collectAsState()
    val isSigintScanning by viewModel.isSigintScanning.collectAsState()

    val opacity by telemetryManager.overlayOpacity.collectAsState()



    val primaryColor = Color(themePreset.primaryColorHex)
    val glowColor = Color(themePreset.glowColorHex)
    val surfaceBaseColor = Color(themePreset.surfaceColorHex)

    var selectedPane by remember { mutableStateOf(0) }
    var isCompactMode by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }

    // Phosphor bloom transition
    val infiniteTransition = rememberInfiniteTransition(label = "crt_bloom")
    val phosphorBloom by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bloom"
    )

    val scanlineOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline_scroll"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = opacity))
            .drawBehind {
                if (isScanlines) {
                    val lineSpacing = 6.dp.toPx()
                    var y = scanlineOffset % lineSpacing
                    while (y < size.height) {
                        drawLine(
                            color = primaryColor.copy(alpha = 0.04f * phosphorBloom),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.2f
                        )
                        y += lineSpacing
                    }
                    // Vignette edge glow
                    val vignetteRadius = (size.width.coerceAtLeast(size.height) * 0.8f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, primaryColor.copy(alpha = 0.05f)),
                            center = Offset(size.width / 2, size.height / 2),
                            radius = vignetteRadius
                        )
                    )
                }
            }
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            // Top HUD Control Bar
            HackerOverlayTopHeader(
                primaryColor = primaryColor,
                cpu = cpu,
                net = net,
                hw = hw,
                isPaused = isPaused,
                isCompact = isCompactMode,
                onTogglePause = {
                    telemetryManager.toggleTelemetryPause()
                    viewModel.phoneController.hapticTick()
                },
                onToggleCompact = {
                    isCompactMode = !isCompactMode
                    viewModel.phoneController.hapticTick()
                },
                onToggleSettings = {
                    isSettingsOpen = !isSettingsOpen
                    viewModel.phoneController.hapticTick()
                },
                onClose = onClose
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Quick Telemetry Ticker Strip
            TelemetryStatusTickerStrip(
                primaryColor = primaryColor,
                cpu = cpu,
                mem = mem,
                net = net,
                hw = hw
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Settings Tray Drawer (Collapsible)
            AnimatedVisibility(
                visible = isSettingsOpen,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                HackerOverlaySettingsDrawer(
                    primaryColor = primaryColor,
                    currentTheme = themePreset,
                    isScanlines = isScanlines,
                    opacity = opacity,
                    onSelectTheme = { telemetryManager.setTheme(it) },
                    onToggleScanlines = { telemetryManager.toggleScanlines() },
                    onOpacityChange = { telemetryManager.setOverlayOpacity(it) },
                    onClearLogs = { telemetryManager.clearTerminal() }
                )
            }

            if (!isCompactMode) {
                // Navigation Tabs between Telemetry modules
                HackerPaneNavTabs(
                    selectedPane = selectedPane,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceBaseColor,
                    onSelectPane = {
                        selectedPane = it
                        viewModel.phoneController.hapticTick()
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Active Module Pane
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedPane) {
                        0 -> CpuTelemetryPane(
                            cpu = cpu,
                            primaryColor = primaryColor,
                            glowColor = glowColor,
                            surfaceColor = surfaceBaseColor
                        )
                        1 -> NetworkDiagnosticsPane(
                            net = net,
                            primaryColor = primaryColor,
                            glowColor = glowColor,
                            surfaceColor = surfaceBaseColor
                        )
                        2 -> MemoryAndSensorsPane(
                            mem = mem,
                            hw = hw,
                            primaryColor = primaryColor,
                            glowColor = glowColor,
                            surfaceColor = surfaceBaseColor
                        )
                        3 -> UsbPcDiagnosticsPane(
                            usb = usbDiag,
                            pc = pcTelemetry,
                            primaryColor = primaryColor,
                            glowColor = glowColor,
                            surfaceColor = surfaceBaseColor,
                            onExecuteCommand = { cmd ->
                                telemetryManager.executeTerminalCommand(cmd)
                                viewModel.phoneController.hapticTick()
                            },
                            onQueryHostTelemetry = {
                                viewModel.bridge.queryPcDiagnostics()
                                telemetryManager.executeTerminalCommand("pcinfo")
                                viewModel.phoneController.hapticTick()
                            }
                        )
                        4 -> AdbMacroDeckView(
                            viewModel = viewModel
                        )
                        5 -> HackerDeckDefenseMatrixPane(
                            defconLevel = defconLevel,
                            defenseNodes = defenseNodes,
                            threats = heuristicThreats,
                            trafficSpike = trafficSpikes,
                            panicState = panicState,
                            isShakePanicEnabled = isShakePanicEnabled,
                            shakeSensitivityG = shakeSensitivityG,
                            packetStats = packetStats,
                            onToggleShakePanic = { viewModel.setShakePanicEnabled(it) },
                            onChangeShakeSensitivity = { viewModel.setShakeSensitivityG(it) },
                            onTriggerPanic = { viewModel.triggerPanicLockdown(it) },
                            onResetPanic = { viewModel.resetPanicLockdown() },
                            onMitigate = { viewModel.mitigateThreat(it) },
                            onOpenLogsOverlay = { viewModel.openSecurityLogOverlay() },
                            onTogglePersistentOverlay = { viewModel.openPersistentDefenseMatrixOverlay() },
                            onExportJson = { viewModel.exportDefenseMatrixLogsToJsonFile() }
                        )
                        6 -> SearchableSystemLogOverlayView(
                            viewModel = viewModel,
                            onClose = { selectedPane = 0 }
                        )
                        7 -> HackerDeckSigintPane(
                            selectedBand = selectedRfBand,
                            rfPeaks = rfPeaks,
                            isScanning = isSigintScanning,
                            bleReports = bleReports,
                            rogueApAlerts = rogueApAlerts,
                            onSelectBand = { viewModel.setRfBand(it) },
                            onTriggerRfScan = { viewModel.scanSigintRadioMesh() },
                            onRescanBle = { viewModel.scanSigintRadioMesh() },
                            onQuarantineAp = { viewModel.quarantineRogueAp(it) }
                        )
                        8 -> InteractiveTerminalPane(
                            logs = logs,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceBaseColor,
                            onExecuteCommand = { cmd ->
                                telemetryManager.executeTerminalCommand(cmd)
                                viewModel.phoneController.hapticTick()
                            }
                        )
                        9 -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            item {
                                ProximitySignalRadarWidget(viewModel = viewModel)
                            }
                        }
                        10 -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            item {
                                HackerDeckVoiceCommanderBar(viewModel = viewModel)
                            }
                        }
                    }
                }
            } else {
                // Compact floating HUD view
                CompactFloatingTelemetryView(
                    cpu = cpu,
                    mem = mem,
                    net = net,
                    hw = hw,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceBaseColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Searchable System Log Full Modal Overlay
        AnimatedVisibility(
            visible = isSecurityLogOverlayOpen,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut()
        ) {
            SearchableSystemLogOverlayView(
                viewModel = viewModel,
                onClose = { viewModel.closeSecurityLogOverlay() }
            )
        }
    }
}

@Composable
private fun HackerOverlayTopHeader(
    primaryColor: Color,
    cpu: CpuTelemetry,
    net: NetworkDiagnosticTelemetry,
    hw: HardwareTelemetry,
    isPaused: Boolean,
    isCompact: Boolean,
    onTogglePause: () -> Unit,
    onToggleCompact: () -> Unit,
    onToggleSettings: () -> Unit,
    onClose: () -> Unit
) {
    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hacker_deck_top_header"),
        color = Color(0xFF03070D).copy(alpha = 0.9f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (isPaused) Color(0xFFFFB703) else primaryColor, CircleShape)
                )
                Text(
                    text = "DECK_OVERLAY // TELEMETRY_HUD",
                    color = primaryColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.8.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // USB Status Badge
                Surface(
                    color = if (isUsbConnected) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444)),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Usb,
                            contentDescription = null,
                            tint = if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isUsbConnected) "USB: SECURE" else "USB: DISCONNECTED",
                            color = if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Freeze / Live toggle
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("hacker_freeze_button")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (isPaused) "Resume Live Stream" else "Freeze Telemetry",
                        tint = if (isPaused) Color(0xFFFFB703) else primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Settings drawer
                IconButton(
                    onClick = onToggleSettings,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("hacker_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Overlay Settings",
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Compact toggle
                IconButton(
                    onClick = onToggleCompact,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("hacker_compact_button")
                ) {
                    Icon(
                        imageVector = if (isCompact) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle Compact HUD",
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Close Button
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("hacker_overlay_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Hacker Deck Overlay",
                        tint = Color(0xFFFF3366),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatusTickerStrip(
    primaryColor: Color,
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    net: NetworkDiagnosticTelemetry,
    hw: HardwareTelemetry
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF070E1A).copy(alpha = 0.8f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f))
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                TickerItem(
                    label = "CPU",
                    value = "${String.format(Locale.US, "%.1f", cpu.overallCpuUsage)}%",
                    color = primaryColor
                )
            }
            item {
                TickerItem(
                    label = "FREQ",
                    value = "${cpu.coreFrequenciesMhz.maxOrNull() ?: 2800}MHz",
                    color = primaryColor
                )
            }
            item {
                TickerItem(
                    label = "RAM",
                    value = "${mem.systemAvailRamMb}MB Free",
                    color = primaryColor
                )
            }
            item {
                TickerItem(
                    label = "PING",
                    value = "${net.pingLatencyMs}ms",
                    color = if (net.pingLatencyMs < 40) primaryColor else Color(0xFFFFB703)
                )
            }
            item {
                TickerItem(
                    label = "RX/TX",
                    value = "${net.rxSpeedKbps.toInt()} / ${net.txSpeedKbps.toInt()} KB/s",
                    color = primaryColor
                )
            }
            item {
                TickerItem(
                    label = "BATT",
                    value = "${hw.batteryVoltageMv}mV • ${hw.batteryTemperatureC}°C",
                    color = primaryColor
                )
            }
            item {
                TickerItem(
                    label = "THREADS",
                    value = "${cpu.activeThreadCount} Act",
                    color = primaryColor
                )
            }
        }
    }
}

@Composable
private fun TickerItem(label: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "[$label]",
            color = color.copy(alpha = 0.7f),
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = color,
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HackerOverlaySettingsDrawer(
    primaryColor: Color,
    currentTheme: TerminalThemePreset,
    isScanlines: Boolean,
    opacity: Float,
    onSelectTheme: (TerminalThemePreset) -> Unit,
    onToggleScanlines: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onClearLogs: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        color = Color(0xFF050C16).copy(alpha = 0.95f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "CRT TERMINAL CALIBRATION & THEME MATRIX",
                color = primaryColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Theme Preset Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TerminalThemePreset.values().forEach { preset ->
                    val isSelected = currentTheme == preset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectTheme(preset) },
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) Color(preset.primaryColorHex).copy(alpha = 0.25f) else Color.Transparent,
                        border = BorderStroke(1.dp, if (isSelected) Color(preset.primaryColorHex) else Color.DarkGray)
                    ) {
                        Text(
                            text = preset.label,
                            color = Color(preset.primaryColorHex),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Opacity slider & scanline toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OVERLAY OPACITY: ${(opacity * 100).toInt()}%",
                        color = primaryColor.copy(alpha = 0.8f),
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Slider(
                        value = opacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0.5f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = primaryColor,
                            activeTrackColor = primaryColor,
                            inactiveTrackColor = primaryColor.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.height(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = onToggleScanlines,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScanlines) primaryColor.copy(alpha = 0.2f) else Color.Transparent
                    ),
                    border = BorderStroke(1.dp, primaryColor)
                ) {
                    Text(
                        text = if (isScanlines) "SCANLINES: ON" else "SCANLINES: OFF",
                        color = primaryColor,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun HackerPaneNavTabs(
    selectedPane: Int,
    primaryColor: Color,
    surfaceColor: Color,
    onSelectPane: (Int) -> Unit
) {
    val tabs = listOf(
        "⚡ CPU & CORES",
        "🌐 NETWORK DIAG",
        "💾 RAM & SENSORS",
        "🔌 USB & PC DIAG",
        "⚡ ADB MACROS",
        "🛡️ DEFENSE MATRIX",
        "📜 SYSTEM LOGS",
        "📡 SIGINT WATERFALL",
        "💻 TERMINAL CLI",
        "🛰️ PROXIMITY RADAR",
        "🎙️ VOICE COMMANDER"
    )

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(tabs.size) { index ->
            val isSelected = selectedPane == index
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSelectPane(index) }
                    .testTag("hacker_tab_$index"),
                color = if (isSelected) primaryColor.copy(alpha = 0.22f) else surfaceColor.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, if (isSelected) primaryColor else primaryColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = tabs[index],
                    color = if (isSelected) primaryColor else Color(0xFF8CAAC8),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

// =========================================================================
// PANE 1: CPU & MULTI-CORE TELEMETRY
// =========================================================================
@Composable
private fun CpuTelemetryPane(
    cpu: CpuTelemetry,
    primaryColor: Color,
    glowColor: Color,
    surfaceColor: Color
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cpu_telemetry_pane"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Real-time CPU Waveform Graph
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REAL-TIME CPU UTILIZATION WAVEFORM (30s)",
                            color = primaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", cpu.overallCpuUsage)}% LOAD",
                            color = primaryColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    CpuWaveformCanvas(
                        data = cpu.cpuHistory,
                        lineColor = primaryColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(85.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LOAD AVG: ${cpu.loadAverages.first} (1m) • ${cpu.loadAverages.second} (5m) • ${cpu.loadAverages.third} (15m)",
                            color = primaryColor.copy(alpha = 0.85f),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "GOV: ${cpu.cpuGovernor.substringBefore(" ")}",
                            color = primaryColor.copy(alpha = 0.85f),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Multi-Core Octa Matrix Grid
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "OCTA-CORE EXECUTION MATRIX (${cpu.cpuArchitecture})",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    cpu.coreUsages.forEachIndexed { index, usage ->
                        val freq = cpu.coreFrequenciesMhz.getOrElse(index) { 1800 }
                        val clusterType = when (index) {
                            0, 1, 2, 3 -> "LITTLE"
                            4, 5, 6 -> "BIG"
                            else -> "PRIME"
                        }
                        CoreUsageRow(
                            coreIndex = index,
                            clusterType = clusterType,
                            usagePercent = usage,
                            frequencyMhz = freq,
                            primaryColor = primaryColor
                        )
                        if (index < cpu.coreUsages.size - 1) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }

        // Context Switches & Hardware Interrupts
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "KERNEL SCHEDULER & THREAD TELEMETRY",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "ACTIVE THREADS", fontSize = 9.sp, color = primaryColor.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace)
                            Text(text = "${cpu.activeThreadCount}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryColor, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text(text = "CTX SWITCHES/S", fontSize = 9.sp, color = primaryColor.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace)
                            Text(text = "${cpu.contextSwitchesPerSec}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryColor, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text(text = "INTERRUPTS/S", fontSize = 9.sp, color = primaryColor.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace)
                            Text(text = "${cpu.interruptsPerSec}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryColor, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CpuWaveformCanvas(data: List<Float>, lineColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (data.isEmpty()) return@Canvas

        val stepX = size.width / (data.size - 1).coerceAtLeast(1)
        val maxVal = 100f

        // Draw grid lines
        val gridY1 = size.height * 0.25f
        val gridY2 = size.height * 0.5f
        val gridY3 = size.height * 0.75f
        drawLine(lineColor.copy(alpha = 0.15f), Offset(0f, gridY1), Offset(size.width, gridY1), 1f)
        drawLine(lineColor.copy(alpha = 0.15f), Offset(0f, gridY2), Offset(size.width, gridY2), 1f)
        drawLine(lineColor.copy(alpha = 0.15f), Offset(0f, gridY3), Offset(size.width, gridY3), 1f)

        val path = Path()
        val fillPath = Path()

        data.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / maxVal) * size.height
            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        // Fill glow area
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = size.height
            )
        )

        // Draw stroke line
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun CoreUsageRow(
    coreIndex: Int,
    clusterType: String,
    usagePercent: Float,
    frequencyMhz: Int,
    primaryColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "C#$coreIndex [$clusterType]",
            color = primaryColor.copy(alpha = 0.8f),
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(72.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .background(Color.Black, RoundedCornerShape(2.dp))
                .border(0.8.dp, primaryColor.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((usagePercent / 100f).coerceIn(0f, 1f))
                    .background(
                        Brush.horizontalGradient(
                            listOf(primaryColor.copy(alpha = 0.5f), primaryColor)
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "${String.format(Locale.US, "%5.1f", usagePercent)}% @ ${frequencyMhz}MHz",
            color = primaryColor,
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(105.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

// =========================================================================
// PANE 2: NETWORK DIAGNOSTICS & SOCKETS
// =========================================================================
@Composable
private fun NetworkDiagnosticsPane(
    net: NetworkDiagnosticTelemetry,
    primaryColor: Color,
    glowColor: Color,
    surfaceColor: Color
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("network_telemetry_pane"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active Interface & DoH Gateway
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "ACTIVE INTERFACE: ${net.activeInterface}",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    NetInfoRow("IPv4 Address", net.ipAddress, primaryColor)
                    NetInfoRow("Subnet / Gateway", "${net.subnetMask} • ${net.gatewayIp}", primaryColor)
                    NetInfoRow("MAC Hardware", net.macAddress, primaryColor)
                    NetInfoRow("DNS Resolver", net.dnsServer, primaryColor)
                    NetInfoRow("Wi-Fi SSID / BSSID", "${net.wifiSsid} (${net.wifiBssid})", primaryColor)
                    NetInfoRow("RSSI / Link Speed", "${net.wifiRssiDbm} dBm • ${net.wifiLinkSpeedMbps} Mbps (${net.wifiFrequencyMhz} MHz)", primaryColor)
                }
            }
        }

        // Live ICMP Ping & Throughput Sparklines
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ICMP PING LATENCY & JITTER MONITOR",
                            color = primaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${net.pingLatencyMs}ms (RTT)",
                            color = primaryColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    CpuWaveformCanvas(
                        data = net.pingHistory.map { it.toFloat() * 2f },
                        lineColor = primaryColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TARGET: ${net.pingTarget}",
                            color = primaryColor.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "DROP RATE: ${(net.packetDropRate * 100).toInt()}%",
                            color = primaryColor.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Active Socket Connections Table
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "LIVE ACTIVE PROCESS SOCKETS & PORTS",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    net.openSockets.forEach { socket ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${socket.protocol} :${socket.port} • ${socket.processName}",
                                    color = primaryColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${socket.localAddress} -> ${socket.remoteAddress}",
                                    color = primaryColor.copy(alpha = 0.65f),
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(
                                text = socket.state,
                                color = if (socket.state == "ESTABLISHED") primaryColor else Color(0xFFFFB703),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Divider(color = primaryColor.copy(alpha = 0.15f), thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun NetInfoRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = color.copy(alpha = 0.7f), fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
        Text(text = value, color = color, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
    }
}

// =========================================================================
// PANE 3: MEMORY & HARDWARE SENSORS
// =========================================================================
@Composable
private fun MemoryAndSensorsPane(
    mem: MemoryTelemetry,
    hw: HardwareTelemetry,
    primaryColor: Color,
    glowColor: Color,
    surfaceColor: Color
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memory_sensors_telemetry_pane"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Memory Allocation breakdown
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "RAM & JVM HEAP ALLOCATION MATRIX",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    NetInfoRow("Total System RAM", "${mem.systemTotalRamMb} MB (8 GB LPDDR5)", primaryColor)
                    NetInfoRow("Available Free RAM", "${mem.systemAvailRamMb} MB (${String.format(Locale.US, "%.1f", mem.systemRamUsagePercent)}% used)", primaryColor)
                    NetInfoRow("JVM Heap Allocated", "${mem.heapUsedMb} MB / ${mem.heapMaxMb} MB Max", primaryColor)
                    NetInfoRow("Native Memory Heap", "${mem.nativeAllocatedMb} MB", primaryColor)
                    NetInfoRow("Garbage Collector", "${mem.gcCount} runs (Last Pause: ${mem.gcTimeMs}ms)", primaryColor)
                }
            }
        }

        // Battery & Power Subsystem
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "BATTERY & POWER SUBSYSTEM",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    NetInfoRow("Battery Level", "${hw.batteryPercent}% (${if (hw.isCharging) "CHARGING" else "DISCHARGING"})", primaryColor)
                    NetInfoRow("Voltage / Amperage", "${hw.batteryVoltageMv} mV • ${hw.batteryPowerDrawMa} mA", primaryColor)
                    NetInfoRow("Cell Temperature", "${hw.batteryTemperatureC}°C (${String.format(Locale.US, "%.1f", hw.batteryTemperatureC * 9/5 + 32)}°F)", primaryColor)
                    NetInfoRow("Health Profile", hw.batteryHealth, primaryColor)
                }
            }
        }

        // Raw Hardware Sensor Stream
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "LIVE SENSOR STREAM [ACCEL • GYRO • MAG]",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    NetInfoRow(
                        "ACCELEROMETER",
                        "X:${String.format(Locale.US, "%+4.1f", hw.accelerometer.first)} Y:${String.format(Locale.US, "%+4.1f", hw.accelerometer.second)} Z:${String.format(Locale.US, "%+4.1f", hw.accelerometer.third)} m/s²",
                        primaryColor
                    )
                    NetInfoRow(
                        "GYROSCOPE",
                        "X:${String.format(Locale.US, "%+4.2f", hw.gyroscope.first)} Y:${String.format(Locale.US, "%+4.2f", hw.gyroscope.second)} Z:${String.format(Locale.US, "%+4.2f", hw.gyroscope.third)} rad/s",
                        primaryColor
                    )
                    NetInfoRow(
                        "MAGNETIC FIELD",
                        "X:${String.format(Locale.US, "%+4.1f", hw.magneticField.first)} Y:${String.format(Locale.US, "%+4.1f", hw.magneticField.second)} Z:${String.format(Locale.US, "%+4.1f", hw.magneticField.third)} µT",
                        primaryColor
                    )
                    NetInfoRow("AMBIENT LIGHT", "${hw.ambientLightLux} Lux", primaryColor)
                    NetInfoRow("BAROMETER", "${hw.barometerPressureHpa} hPa", primaryColor)
                }
            }
        }
    }
}

// =========================================================================
// PANE 4: INTERACTIVE HACKER TERMINAL
// =========================================================================
@Composable
private fun InteractiveTerminalPane(
    logs: List<HackerTerminalLogEntry>,
    primaryColor: Color,
    surfaceColor: Color,
    onExecuteCommand: (String) -> Unit
) {
    var commandInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }

    val quickCommands = listOf(
        "help", "sysinfo", "cpu", "top", "meminfo", "netstat", "ping 1.1.1.1", "ifconfig", "sensors", "battery", "dmesg", "matrix", "clear"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("interactive_terminal_pane")
    ) {
        // Macro quick-action buttons
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(quickCommands) { cmd ->
                Surface(
                    color = primaryColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable {
                        onExecuteCommand(cmd)
                    }
                ) {
                    Text(
                        text = cmd,
                        color = primaryColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Scrolling terminal logs and suggestion overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFF02070E).copy(alpha = 0.9f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f))
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(logs, key = { it.id }) { log ->
                        Column {
                            if (log.isCommand) {
                                Text(
                                    text = "${log.prefix} ${log.command}",
                                    color = primaryColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            } else {
                                Text(
                                    text = "${log.timestamp} ${log.prefix} ${log.output}",
                                    color = if (log.isError) Color(0xFFFF3366) else primaryColor.copy(alpha = 0.9f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }
                }
            }
            
            // Copy to Clipboard Button
            androidx.compose.material3.IconButton(
                onClick = {
                    val lastOutput = logs.lastOrNull { !it.isCommand }?.output
                    if (lastOutput != null) {
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(lastOutput))
                    }
                },
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy Last Output",
                    tint = primaryColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
            
            // Auto-complete suggestion overlay
            val allCommands = remember {
                listOf(
                    "sudo", "sysinfo", "top", "grep", "ls", "cd", "cat", "echo", "ping", "ssh", "nmap", 
                    "resolve", "execute", "clear", "help", "netstat", "ps", "meminfo", "ifconfig", 
                    "sensors", "battery", "dmesg", "matrix", "whoami", "uname", "htop", "neofetch"
                ).sorted()
            }
            
            val matchingCommands = remember(commandInput) {
                if (commandInput.isBlank()) emptyList()
                else allCommands.filter { it.startsWith(commandInput, ignoreCase = true) && it != commandInput }
            }
            
            Column(
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                AnimatedVisibility(
                    visible = matchingCommands.isNotEmpty(),
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 }
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(0.6f)
                    ) {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 140.dp)
                        ) {
                            items(matchingCommands) { cmd ->
                                Text(
                                    text = cmd,
                                    color = primaryColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { commandInput = cmd }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Quick command chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(quickCommands) { cmd ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onExecuteCommand(cmd) },
                    color = primaryColor.copy(alpha = 0.15f),
                    border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = cmd,
                        color = primaryColor,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Interactive Command Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "root@inshake:~#",
                color = primaryColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 6.dp)
            )

            RetroTerminalInputField(
                value = commandInput,
                onValueChange = { commandInput = it },
                onExecute = {
                    if (commandInput.isNotBlank()) {
                        onExecuteCommand(commandInput)
                        commandInput = ""
                    }
                },
                primaryColor = primaryColor,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .testTag("terminal_command_input")
            )

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = {
                    if (commandInput.isNotBlank()) {
                        onExecuteCommand(commandInput)
                        commandInput = ""
                    }
                },
                modifier = Modifier
                    .size(36.dp)
                    .background(primaryColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                    .border(1.dp, primaryColor, RoundedCornerShape(4.dp))
                    .testTag("terminal_send_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Execute Command",
                    tint = primaryColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// =========================================================================
// COMPACT FLOATING TELEMETRY VIEW
// =========================================================================
@Composable
private fun CompactFloatingTelemetryView(
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    net: NetworkDiagnosticTelemetry,
    hw: HardwareTelemetry,
    primaryColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_floating_telemetry_view"),
        color = Color(0xFF03070E).copy(alpha = 0.92f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, primaryColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "CPU: ${String.format(Locale.US, "%.1f", cpu.overallCpuUsage)}% (${cpu.activeThreadCount} Th)",
                    color = primaryColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "RAM: ${mem.heapUsedMb}M Heap / ${mem.systemAvailRamMb}M Free",
                    color = primaryColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            CpuWaveformCanvas(
                data = cpu.cpuHistory,
                lineColor = primaryColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(45.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "NET: ${net.rxSpeedKbps.toInt()} RX / ${net.txSpeedKbps.toInt()} TX KB/s",
                    color = primaryColor,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "PING: ${net.pingLatencyMs}ms (1.1.1.1)",
                    color = primaryColor,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "BATT: ${hw.batteryPercent}% (${hw.batteryVoltageMv}mV • ${hw.batteryTemperatureC}°C)",
                    color = primaryColor,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "SELinux: Enforcing",
                    color = primaryColor,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// =========================================================================
// RETRO TERMINAL INPUT FIELD
// =========================================================================
@Composable
fun RetroTerminalInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onExecute: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink_transition")
    val cursorVisible by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1000
                1f at 0
                1f at 499
                0f at 500
                0f at 1000
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "cursor_blink_anim"
    )

    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
            .border(1.dp, primaryColor.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        textStyle = androidx.compose.ui.text.TextStyle(
            color = primaryColor,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(
            onSend = { onExecute() }
        ),
        visualTransformation = HackerSyntaxHighlighter(primaryColor),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.Transparent),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = "type command (e.g. 'top')...",
                        color = primaryColor.copy(alpha = 0.4f),
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    innerTextField()
                    if (cursorVisible > 0.5f) {
                        Box(
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .size(width = 7.dp, height = 13.dp)
                                .background(primaryColor)
                        )
                    }
                }
            }
        }
    )
}

// =========================================================================
// SYNTAX HIGHLIGHTING
// =========================================================================
class HackerSyntaxHighlighter(private val primaryColor: Color) : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val builder = androidx.compose.ui.text.AnnotatedString.Builder()
        val rawStr = text.text
        
        builder.append(rawStr)
        
        // Command Keywords (Cyan)
        val keywords = listOf("sudo", "sysinfo", "top", "grep", "ls", "cd", "cat", "echo", "ping", "ssh", "nmap", "resolve", "execute", "clear", "help", "netstat", "ps", "usb-diag", "pcinfo", "adbtunnel", "aoa-test", "hw-debug", "capture-diag")
        val keywordPattern = "\\b(${keywords.joinToString("|")})\\b".toRegex()
        keywordPattern.findAll(rawStr).forEach { match ->
            builder.addStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFF00E5FF)), match.range.first, match.range.last + 1)
        }
        
        // Arguments (Yellow)
        val argPattern = "\\s(-{1,2}[a-zA-Z0-9_]+)".toRegex()
        argPattern.findAll(rawStr).forEach { match ->
            val group = match.groups[1]
            if (group != null) {
                builder.addStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFFFFEA00)), group.range.first, group.range.last + 1)
            }
        }
        
        // String Literals (Orange)
        val stringPattern = "(\"[^\"]*\"|'[^']*')".toRegex()
        stringPattern.findAll(rawStr).forEach { match ->
            builder.addStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFFFF9800)), match.range.first, match.range.last + 1)
        }
        
        return androidx.compose.ui.text.input.TransformedText(builder.toAnnotatedString(), androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}

// =========================================================================
// PANE 4: USB & PC LIVE HARDWARE TELEMETRY HUD
// =========================================================================
@Composable
private fun UsbPcDiagnosticsPane(
    usb: UsbHardwareDiagnosticsTelemetry,
    pc: UsbHardwareDiagnosticsTelemetry,
    primaryColor: Color,
    glowColor: Color,
    surfaceColor: Color,
    onExecuteCommand: (String) -> Unit,
    onQueryHostTelemetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Connection Header & Protocol Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)),
                color = surfaceColor.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, primaryColor)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Usb,
                                contentDescription = "USB",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "USB HARDWARE LINK • ${usb.connectionMode}",
                                color = primaryColor,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = primaryColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "RTT: ${usb.latencyMs}ms",
                                color = primaryColor,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "PHY: ${usb.usbSpeedMode} • ${usb.protocolHandshake}",
                        color = Color(0xFF8CAAC8),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 2. Connected PC Host Live Telemetry Matrix
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)),
                color = surfaceColor.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🖥️ PC HOST TELEMETRY MATRIX",
                            color = primaryColor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onQueryHostTelemetry,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "HOST: ${pc.hostPlatform} (${pc.hostCpuModel})",
                        color = Color(0xFF8CAAC8),
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Host CPU Load Bar
                    val cpuPct = pc.hostCpuUsagePct.coerceIn(0f, 100f)
                    Text(
                        text = "HOST CPU LOAD: ${String.format(Locale.US, "%.1f", cpuPct)}%",
                        color = primaryColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(primaryColor.copy(alpha = 0.15f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(cpuPct / 100f)
                                .fillMaxHeight()
                                .background(primaryColor)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Host RAM Bar
                    val ramPct = ((pc.hostRamUsedGb / pc.hostRamTotalGb) * 100.0).toFloat().coerceIn(0f, 100f)
                    Text(
                        text = "HOST RAM: ${String.format(Locale.US, "%.1f", pc.hostRamUsedGb)} / ${String.format(Locale.US, "%.1f", pc.hostRamTotalGb)} GB (${String.format(Locale.US, "%.1f", ramPct)}%)",
                        color = primaryColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(primaryColor.copy(alpha = 0.15f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ramPct / 100f)
                                .fillMaxHeight()
                                .background(Color(0xFF00F0FF))
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "DISK FREE: ${String.format(Locale.US, "%.1f", pc.hostDiskFreeGb)} GB",
                            color = Color(0xFF8CAAC8),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "ADB FORWARD: tcp:${pc.adbTunnelPort}",
                            color = primaryColor,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 3. USB Bus & Endpoints Architecture
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)),
                color = surfaceColor.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "⚡ USB BUS ENDPOINTS (AOA / ADB / CDC)",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    usb.endpoints.forEach { ep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[EP#${ep.endpointNumber}] ${ep.type} • ${ep.address}",
                                    color = Color(0xFFE2F1FF),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = ep.purpose,
                                    color = Color(0xFF8CAAC8),
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = primaryColor.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "${ep.maxPacketSize}B",
                                    color = primaryColor,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Live Bitrate & Packet Counters
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)),
                color = surfaceColor.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "INGRESS (RX)",
                            color = Color(0xFF8CAAC8),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", usb.rxRateKbps)} KB/s",
                            color = primaryColor,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${usb.packetsRx} pkts",
                            color = Color(0xFF6B8BA4),
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Divider(
                        modifier = Modifier
                            .height(36.dp)
                            .width(1.dp),
                        color = primaryColor.copy(alpha = 0.3f)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "EGRESS (TX)",
                            color = Color(0xFF8CAAC8),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", usb.txRateKbps)} KB/s",
                            color = Color(0xFFFFB703),
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${usb.packetsTx} pkts",
                            color = Color(0xFF6B8BA4),
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 5. 1-Tap Authorized Diagnostic Execution Bar
        item {
            Text(
                text = "⚡ AUTHORIZED HARDWARE DIAGNOSTIC TRIGGERS",
                color = primaryColor,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )

            val diagTriggers = listOf(
                Pair("🔍 USB Bus & PHY", "usb-diag"),
                Pair("🖥️ Host PC Telemetry", "pcinfo"),
                Pair("🔌 ADB Socket Link", "adbtunnel"),
                Pair("⚡ AOA 2.0 Probe", "aoa-test"),
                Pair("🛡️ Hardware Self-Test", "hw-debug"),
                Pair("📋 Capture Snapshot", "capture-diag")
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(diagTriggers.size) { idx ->
                    val (label, cmd) = diagTriggers[idx]
                    Button(
                        onClick = { onExecuteCommand(cmd) },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, primaryColor),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = label,
                            color = primaryColor,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// PANE 6: VISUAL DEFENSE MATRIX, IDS, & SHAKE LOCKDOWN
// =========================================================================
@Composable
private fun HackerDeckDefenseMatrixPane(
    defconLevel: DefconLevel,
    defenseNodes: List<DefenseMatrixNode>,
    threats: List<HeuristicThreatItem>,
    trafficSpike: TrafficSpikeMetrics,
    panicState: PanicLockdownState,
    isShakePanicEnabled: Boolean,
    shakeSensitivityG: Float,
    packetStats: PacketInspectionStats,
    onToggleShakePanic: (Boolean) -> Unit,
    onChangeShakeSensitivity: (Float) -> Unit,
    onTriggerPanic: (String) -> Unit,
    onResetPanic: () -> Unit,
    onMitigate: (String) -> Unit,
    onOpenLogsOverlay: () -> Unit,
    onTogglePersistentOverlay: () -> Unit,
    onExportJson: () -> String,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("defense_matrix_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Logs & Threat Summary Header Bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF071424),
                border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "SYSTEM DEFENSE MATRIX & IDS",
                                color = Color(0xFF00E5FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Threat Level: ${defconLevel.label} • ${threats.count { !it.isMitigated }} Active Threats",
                                color = Color(0xFF8CAAC8),
                                fontSize = 9.5.sp
                            )
                        }
                    }

                    Button(
                        onClick = onOpenLogsOverlay,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF).copy(alpha = 0.2f)),
                        border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("open_system_logs_button")
                    ) {
                        Text(
                            text = "📜 SYSTEM LOGS",
                            color = Color(0xFF00E5FF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Radar Matrix & Packet Inspection Pipeline
        item {
            VisualDefenseMatrixRadar(
                nodes = defenseNodes,
                defconLevel = defconLevel,
                packetStats = packetStats,
                onOpenLogsOverlay = onOpenLogsOverlay,
                onTogglePersistentOverlay = onTogglePersistentOverlay,
                onExportJson = {
                    val path = onExportJson()
                    if (path.isNotEmpty()) {
                        android.widget.Toast.makeText(context, "Exported JSON to: $path (Copied to Clipboard)", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            )
        }

        // Hardware Accelerometer Panic Lockdown Trigger Card
        item {
            PanicTriggerLockdownCard(
                panicState = panicState,
                isShakePanicEnabled = isShakePanicEnabled,
                shakeSensitivityG = shakeSensitivityG,
                onToggleShake = onToggleShakePanic,
                onChangeSensitivity = onChangeShakeSensitivity,
                onTriggerPanic = onTriggerPanic,
                onResetPanic = onResetPanic
            )
        }

        // Active Heuristic Threat Engine Card
        item {
            HeuristicThreatEngineCard(
                threats = threats,
                trafficSpike = trafficSpike,
                onMitigate = onMitigate
            )
        }
    }
}

// =========================================================================
// PANE 7: SIGNAL INTELLIGENCE & SPECTRUM WATERFALL
// =========================================================================
@Composable
private fun HackerDeckSigintPane(
    selectedBand: RfBandType,
    rfPeaks: List<RfSignalPeak>,
    isScanning: Boolean,
    bleReports: List<BleBeaconSpoofReport>,
    rogueApAlerts: List<RogueApAlert>,
    onSelectBand: (RfBandType) -> Unit,
    onTriggerRfScan: () -> Unit,
    onRescanBle: () -> Unit,
    onQuarantineAp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sigint_telemetry_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LiveRfSpectrumAnalyzerView(
                selectedBand = selectedBand,
                peaks = rfPeaks,
                isScanning = isScanning,
                onSelectBand = onSelectBand,
                onTriggerScan = onTriggerRfScan
            )
        }

        item {
            BleBeaconMapperSpoofView(
                reports = bleReports,
                isScanning = isScanning,
                onRescan = onRescanBle
            )
        }

        item {
            RogueApDetectorView(
                alerts = rogueApAlerts,
                isScanning = isScanning,
                onQuarantine = onQuarantineAp
            )
        }
    }
}

