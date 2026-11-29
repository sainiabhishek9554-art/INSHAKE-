package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.telemetry.AiProcessingTelemetry
import com.example.data.telemetry.AlertSeverity
import com.example.data.telemetry.CpuTelemetry
import com.example.data.telemetry.HardwareTelemetry
import com.example.data.telemetry.MemoryTelemetry
import com.example.data.telemetry.NetworkDiagnosticTelemetry
import com.example.data.telemetry.SystemDiagnosticAlert
import com.example.data.telemetry.SystemTelemetryManager
import com.example.data.telemetry.UsbHardwareDiagnosticsTelemetry
import com.example.ui.InshakeViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * HUD Display Modes
 */
enum class HudDisplayMode {
    PILL,       // Minimal floating capsule pill
    COMPACT,    // Medium glassmorphic card with gauges & swipeable categories
    EXPANDED    // Rich multi-metric telemetry HUD console
}

/**
 * Telemetry Categories supported for swipe-to-filter interaction
 */
enum class TelemetryCategory(
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val subtitle: String
) {
    SYSTEM_STATUS(
        title = "System Status",
        badge = "⚡ SYS",
        icon = Icons.Default.Bolt,
        subtitle = "Octa-Core CPU • Memory Matrix • Thermals"
    ),
    NETWORK_LATENCY(
        title = "Network Latency",
        badge = "🌐 NET",
        icon = Icons.Default.Wifi,
        subtitle = "Ping RTT • Bandwidth • Sockets & Wi-Fi 6"
    ),
    AI_PROCESSING_LOAD(
        title = "AI Processing Load",
        badge = "🧠 AI",
        icon = Icons.Default.Psychology,
        subtitle = "NPU Engine • Token Rate • Gemini Core"
    ),
    USB_PC_TELEMETRY(
        title = "USB/PC Host Link",
        badge = "🔌 USB",
        icon = Icons.Default.Usb,
        subtitle = "PC Host CPU/RAM • USB Endpoints • ADB Socket"
    )
}

/**
 * Selectable Holographic Neon Matrix Themes
 */
enum class NeonGlowTheme(
    val title: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val glassTint: Color
) {
    CYBER_CYAN(
        title = "CYBER CYAN",
        primary = Color(0xFF00F0FF),
        secondary = Color(0xFF0088FF),
        glow = Color(0xFF00F0FF),
        glassTint = Color(0xFF021B2A)
    ),
    MATRIX_EMERALD(
        title = "MATRIX GREEN",
        primary = Color(0xFF00FF88),
        secondary = Color(0xFF00CC44),
        glow = Color(0xFF00FF88),
        glassTint = Color(0xFF012014)
    ),
    SOLAR_VIOLET(
        title = "SOLAR VIOLET",
        primary = Color(0xFFE040FB),
        secondary = Color(0xFF7C4DFF),
        glow = Color(0xFFE040FB),
        glassTint = Color(0xFF1E082B)
    ),
    AMBER_PLASMA(
        title = "AMBER PLASMA",
        primary = Color(0xFFFFB703),
        secondary = Color(0xFFFB8500),
        glow = Color(0xFFFFB703),
        glassTint = Color(0xFF261802)
    )
}

/**
 * Translucent Floating Holographic Telemetry HUD
 * - Features pulsing neon heartbeat animation synchronized with live CPU, Network, and AI streams.
 * - Features swipe-to-filter interaction between 'System Status', 'Network Latency', and 'AI Processing Load'.
 */
@Composable
fun TranslucentFloatingTelemetryHud(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    initialMode: HudDisplayMode = HudDisplayMode.COMPACT,
    onClose: () -> Unit = {}
) {
    val telemetryManager = viewModel.telemetryManager
    val cpu by telemetryManager.cpuTelemetry.collectAsState()
    val mem by telemetryManager.memoryTelemetry.collectAsState()
    val net by telemetryManager.networkTelemetry.collectAsState()
    val hw by telemetryManager.hardwareTelemetry.collectAsState()
    val ai by telemetryManager.aiTelemetry.collectAsState()
    val usbDiag by telemetryManager.usbHardwareDiagnostics.collectAsState()
    val pcTelemetry by viewModel.bridge.pcHardwareTelemetry.collectAsState()
    val isPaused by telemetryManager.isTelemetryPaused.collectAsState()

    var hudMode by remember { mutableStateOf(initialMode) }
    var selectedCategory by remember { mutableStateOf(TelemetryCategory.SYSTEM_STATUS) }
    var swipeDirection by remember { mutableIntStateOf(1) } // 1 for right-to-left (next), -1 for left-to-right (prev)

    var selectedNeonTheme by remember { mutableStateOf(NeonGlowTheme.CYBER_CYAN) }
    var glassOpacity by remember { mutableFloatStateOf(0.82f) }
    var glowIntensity by remember { mutableFloatStateOf(1.0f) }
    var isSettingsOpen by remember { mutableStateOf(false) }

    // System Diagnostic Alert State & Drawer
    val diagnosticAlerts by telemetryManager.diagnosticAlerts.collectAsState()
    val latestWarning by telemetryManager.latestWarning.collectAsState()
    var isDiagnosticDrawerExpanded by remember { mutableStateOf(false) }

    // Auto-expand diagnostic drawer when a new high-severity warning is detected
    LaunchedEffect(latestWarning) {
        if (latestWarning != null) {
            isDiagnosticDrawerExpanded = true
            viewModel.phoneController.hapticTick()
        }
    }

    // Calculate real-time Telemetry Heartbeat BPM (e.g. 55 to 160 BPM synced with CPU, Net, and AI loads)
    val liveTelemetryBpm = remember(cpu.overallCpuUsage, ai.npuLoadPercent, net.pingLatencyMs) {
        (58f + (cpu.overallCpuUsage * 0.40f) + (ai.npuLoadPercent * 0.35f) + (net.pingLatencyMs.coerceIn(10, 120) * 0.15f))
            .coerceIn(52f, 165f)
    }

    // Dynamic duration per heartbeat pulse cycle (e.g. 1000ms at 60 BPM down to 400ms under heavy load)
    val heartbeatDurationMs = remember(liveTelemetryBpm) {
        (60_000f / liveTelemetryBpm).toInt().coerceIn(380, 1150)
    }

    // Neon Heartbeat EKG systolic double-pulse animation
    val infiniteHeartbeat = rememberInfiniteTransition(label = "hud_neon_heartbeat")
    val heartbeatPulse by infiniteHeartbeat.animateFloat(
        initialValue = 0.0f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = heartbeatDurationMs
                0.0f at 0
                1.0f at (heartbeatDurationMs * 0.15f).toInt() with FastOutSlowInEasing // Systolic sharp peak
                0.28f at (heartbeatDurationMs * 0.28f).toInt() // Dicrotic notch
                0.65f at (heartbeatDurationMs * 0.42f).toInt() with FastOutSlowInEasing // Atrial secondary wave
                0.0f at (heartbeatDurationMs * 0.65f).toInt() with FastOutSlowInEasing // Diastolic decay
                0.0f at heartbeatDurationMs // Rest interval
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "heartbeat_pulse"
    )

    // Draggable position state
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(150f) }

    // Animated scanline raster offset
    val scanlineAnim by infiniteHeartbeat.animateFloat(
        initialValue = 0f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline_scroll"
    )

    // Animated electron scan-line beam with varying opacity to reinforce 'cyber-brain' aesthetic
    val scanlineBeamAlpha by infiniteHeartbeat.animateFloat(
        initialValue = 0.04f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanline_beam_alpha"
    )

    val scanlineBeamPos by infiniteHeartbeat.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline_beam_pos"
    )

    // Tilt-Parallax effect driven by physical accelerometer sensor data
    val accelX = hw.accelerometer.first
    val accelY = hw.accelerometer.second
    val accelZ = hw.accelerometer.third

    val normX = (accelX / 9.8f).coerceIn(-1.2f, 1.2f)
    val normY = ((accelY - 5.5f) / 9.8f).coerceIn(-1.2f, 1.2f)

    val targetPitch = (-normY * 11.5f).coerceIn(-14f, 14f)
    val targetRoll = (-normX * 13.5f).coerceIn(-15f, 15f)

    val smoothPitch by animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.85f),
        label = "parallax_pitch"
    )
    val smoothRoll by animateFloatAsState(
        targetValue = targetRoll,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.85f),
        label = "parallax_roll"
    )

    // Function to navigate categories on swipe
    fun handleCategorySwipe(next: Boolean) {
        val categories = TelemetryCategory.values()
        val currentIndex = categories.indexOf(selectedCategory)
        val newIndex = if (next) {
            (currentIndex + 1) % categories.size
        } else {
            (currentIndex - 1 + categories.size) % categories.size
        }
        swipeDirection = if (next) 1 else -1
        selectedCategory = categories[newIndex]
        viewModel.phoneController.hapticTick()
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(0f, screenWidthPx - 180f)
                        offsetY = (offsetY + dragAmount.y).coerceIn(40f, screenHeightPx - 160f)
                    }
                }
                .graphicsLayer {
                    // Subtle tilt-parallax rendering
                    rotationX = smoothPitch
                    rotationY = smoothRoll
                    cameraDistance = 14f * density.density
                    shadowElevation = (12f + 8f * heartbeatPulse)
                }
                .wrapContentSize()
                .testTag("floating_telemetry_hud")
        ) {
            Column(
                modifier = Modifier.wrapContentSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (hudMode) {
                    HudDisplayMode.PILL -> {
                        TranslucentPillHud(
                            cpu = cpu,
                            mem = mem,
                            net = net,
                            ai = ai,
                            usb = usbDiag,
                            pc = pcTelemetry,
                            selectedCategory = selectedCategory,
                            liveBpm = liveTelemetryBpm,
                            theme = selectedNeonTheme,
                            opacity = glassOpacity,
                            heartbeatPulse = heartbeatPulse * glowIntensity,
                            scanlineOffset = scanlineAnim,
                            scanlineBeamAlpha = scanlineBeamAlpha,
                            scanlineBeamPos = scanlineBeamPos,
                            onSwipeCategory = { next -> handleCategorySwipe(next) },
                            onExpand = {
                                hudMode = HudDisplayMode.COMPACT
                                viewModel.phoneController.hapticTick()
                            },
                            onClose = {
                                onClose()
                                viewModel.phoneController.hapticTick()
                            }
                        )
                    }

                    HudDisplayMode.COMPACT -> {
                        TranslucentCompactHud(
                            cpu = cpu,
                            mem = mem,
                            net = net,
                            hw = hw,
                            ai = ai,
                            usb = usbDiag,
                            pc = pcTelemetry,
                            selectedCategory = selectedCategory,
                            swipeDirection = swipeDirection,
                            liveBpm = liveTelemetryBpm,
                            isPaused = isPaused,
                            theme = selectedNeonTheme,
                            opacity = glassOpacity,
                            heartbeatPulse = heartbeatPulse * glowIntensity,
                            glowIntensity = glowIntensity,
                            scanlineOffset = scanlineAnim,
                            scanlineBeamAlpha = scanlineBeamAlpha,
                            scanlineBeamPos = scanlineBeamPos,
                            onSelectCategory = { cat ->
                                swipeDirection = if (cat.ordinal > selectedCategory.ordinal) 1 else -1
                                selectedCategory = cat
                                viewModel.phoneController.hapticTick()
                            },
                            onSwipeCategory = { next -> handleCategorySwipe(next) },
                            onTogglePause = {
                                telemetryManager.toggleTelemetryPause()
                                viewModel.phoneController.hapticTick()
                            },
                            onMinimize = {
                                hudMode = HudDisplayMode.PILL
                                viewModel.phoneController.hapticTick()
                            },
                            onExpand = {
                                hudMode = HudDisplayMode.EXPANDED
                                viewModel.phoneController.hapticTick()
                            },
                            onCycleTheme = {
                                selectedNeonTheme = when (selectedNeonTheme) {
                                    NeonGlowTheme.CYBER_CYAN -> NeonGlowTheme.MATRIX_EMERALD
                                    NeonGlowTheme.MATRIX_EMERALD -> NeonGlowTheme.SOLAR_VIOLET
                                    NeonGlowTheme.SOLAR_VIOLET -> NeonGlowTheme.AMBER_PLASMA
                                    NeonGlowTheme.AMBER_PLASMA -> NeonGlowTheme.CYBER_CYAN
                                }
                                viewModel.phoneController.hapticTick()
                            },
                            onClose = {
                                onClose()
                                viewModel.phoneController.hapticTick()
                            }
                        )
                    }

                    HudDisplayMode.EXPANDED -> {
                        TranslucentExpandedHud(
                            cpu = cpu,
                            mem = mem,
                            net = net,
                            hw = hw,
                            ai = ai,
                            usb = usbDiag,
                            pc = pcTelemetry,
                            selectedCategory = selectedCategory,
                            swipeDirection = swipeDirection,
                            liveBpm = liveTelemetryBpm,
                            isPaused = isPaused,
                            theme = selectedNeonTheme,
                            opacity = glassOpacity,
                            heartbeatPulse = heartbeatPulse * glowIntensity,
                            glowIntensity = glowIntensity,
                            scanlineOffset = scanlineAnim,
                            scanlineBeamAlpha = scanlineBeamAlpha,
                            scanlineBeamPos = scanlineBeamPos,
                            isSettingsOpen = isSettingsOpen,
                            onSelectCategory = { cat ->
                                swipeDirection = if (cat.ordinal > selectedCategory.ordinal) 1 else -1
                                selectedCategory = cat
                                viewModel.phoneController.hapticTick()
                            },
                            onSwipeCategory = { next -> handleCategorySwipe(next) },
                            onToggleSettings = {
                                isSettingsOpen = !isSettingsOpen
                                viewModel.phoneController.hapticTick()
                            },
                            onTogglePause = {
                                telemetryManager.toggleTelemetryPause()
                                viewModel.phoneController.hapticTick()
                            },
                            onCollapse = {
                                hudMode = HudDisplayMode.COMPACT
                                viewModel.phoneController.hapticTick()
                            },
                            onMinimize = {
                                hudMode = HudDisplayMode.PILL
                                viewModel.phoneController.hapticTick()
                            },
                            onSelectTheme = {
                                selectedNeonTheme = it
                                viewModel.phoneController.hapticTick()
                            },
                            onOpacityChange = { glassOpacity = it },
                            onGlowChange = { glowIntensity = it },
                            onClose = {
                                onClose()
                                viewModel.phoneController.hapticTick()
                            }
                        )
                    }
                }

                // Collapsible Diagnostic Text Log Drawer (Slides out from bottom of HUD)
                if (hudMode != HudDisplayMode.PILL) {
                    DiagnosticLogDrawer(
                        alerts = diagnosticAlerts,
                        latestWarning = latestWarning,
                        isExpanded = isDiagnosticDrawerExpanded,
                        theme = selectedNeonTheme,
                        opacity = glassOpacity,
                        heartbeatPulse = heartbeatPulse * glowIntensity,
                        scanlineOffset = scanlineAnim,
                        scanlineBeamAlpha = scanlineBeamAlpha,
                        scanlineBeamPos = scanlineBeamPos,
                        onToggleExpand = {
                            isDiagnosticDrawerExpanded = !isDiagnosticDrawerExpanded
                            viewModel.phoneController.hapticTick()
                        },
                        onSimulateWarning = {
                            telemetryManager.triggerSimulatedWarning()
                            isDiagnosticDrawerExpanded = true
                            viewModel.phoneController.hapticTick()
                        },
                        onDismissAlert = { alertId ->
                            telemetryManager.dismissAlert(alertId)
                            viewModel.phoneController.hapticTick()
                        },
                        onClearAll = {
                            telemetryManager.clearAllAlerts()
                            viewModel.phoneController.hapticTick()
                        },
                        onMitigateAlert = { alert ->
                            telemetryManager.executeTerminalCommand("resolve --subsystem ${alert.subsystem} --code ${alert.errorCode}")
                            telemetryManager.dismissAlert(alert.id)
                            viewModel.phoneController.hapticTick()
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 1. MINIMAL TRANSLUCENT PILL HUD (WITH HEARTBEAT PULSE & CATEGORY SWIPE)
// ============================================================================
@Composable
private fun TranslucentPillHud(
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    net: NetworkDiagnosticTelemetry,
    ai: AiProcessingTelemetry,
    usb: UsbHardwareDiagnosticsTelemetry,
    pc: UsbHardwareDiagnosticsTelemetry,
    selectedCategory: TelemetryCategory,
    liveBpm: Float,
    theme: NeonGlowTheme,
    opacity: Float,
    heartbeatPulse: Float,
    scanlineOffset: Float = 0f,
    scanlineBeamAlpha: Float = 0.12f,
    scanlineBeamPos: Float = 0.5f,
    onSwipeCategory: (Boolean) -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit
) {
    val cornerRadius = 24.dp
    val primary = theme.primary
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = theme.glassTint.copy(alpha = opacity),
        border = BorderStroke(
            (1.2f + 0.8f * heartbeatPulse).dp,
            primary.copy(alpha = 0.45f + 0.55f * heartbeatPulse)
        ),
        modifier = Modifier
            .widthIn(min = 260.dp, max = 340.dp)
            .shadow(
                elevation = (8 + 12 * heartbeatPulse).dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = theme.glow,
                spotColor = theme.glow
            )
            .clip(RoundedCornerShape(cornerRadius))
            .pointerInput(selectedCategory) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator > 35f) {
                            onSwipeCategory(false) // Swipe right -> Previous
                        } else if (dragAccumulator < -35f) {
                            onSwipeCategory(true)  // Swipe left -> Next
                        }
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                    }
                )
            }
            .drawBehind {
                // Specular rim light pulsing with heartbeat
                drawLine(
                    color = Color.White.copy(alpha = 0.25f + 0.35f * heartbeatPulse),
                    start = Offset(20f, 1.5f),
                    end = Offset(size.width - 20f, 1.5f),
                    strokeWidth = 2f + heartbeatPulse
                )
            }
            .testTag("hud_pill_mode")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Cyber scan-line background overlay
            CyberScanlineOverlay(
                scanlineOffset = scanlineOffset,
                beamAlpha = scanlineBeamAlpha,
                beamPositionRatio = scanlineBeamPos,
                primaryColor = primary,
                lineSpacingDp = 3.5f,
                modifier = Modifier.matchParentSize()
            )

            Row(
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            // Drag Handle & Pulsing Heartbeat Vital Dot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("hud_drag_handle")
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "Drag HUD",
                    tint = primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(15.dp)
                )
                // Beating Heart icon / Vital Dot
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(0.85f + 0.45f * heartbeatPulse)
                        .background(primary, CircleShape)
                        .border(
                            (0.8f + heartbeatPulse).dp,
                            Color.White.copy(alpha = 0.5f + 0.5f * heartbeatPulse),
                            CircleShape
                        )
                )
            }

            // Animated Category Pill Ticker (Swipable)
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = {
                    (slideInHorizontally { width -> width / 2 } + fadeIn())
                        .togetherWith(slideOutHorizontally { width -> -width / 2 } + fadeOut())
                },
                label = "pill_category_anim",
                modifier = Modifier.weight(1f)
            ) { category ->
                when (category) {
                    TelemetryCategory.SYSTEM_STATUS -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "CPU ${String.format(Locale.US, "%.0f", cpu.overallCpuUsage)}%",
                                color = primary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                            MiniNeonSparkline(
                                data = cpu.cpuHistory.takeLast(8),
                                color = primary,
                                modifier = Modifier
                                    .width(32.dp)
                                    .height(14.dp)
                            )
                            Text(
                                text = "RAM ${String.format(Locale.US, "%.0f", mem.systemRamUsagePercent)}%",
                                color = primary.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    TelemetryCategory.NETWORK_LATENCY -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "RTT ${net.pingLatencyMs}ms",
                                color = primary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "↓${net.rxSpeedKbps.toInt()} KB/s",
                                color = primary.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    TelemetryCategory.AI_PROCESSING_LOAD -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "NPU ${String.format(Locale.US, "%.0f", ai.npuLoadPercent)}%",
                                color = primary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.0f", ai.tokenThroughputToksPerSec)} t/s",
                                color = primary.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    TelemetryCategory.USB_PC_TELEMETRY -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "PC ${String.format(Locale.US, "%.0f", pc.hostCpuUsagePct)}%",
                                color = primary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = if (pc.isConnected) "LINKED" else "${usb.latencyMs}ms",
                                color = if (pc.isConnected) Color(0xFF00FF88) else primary.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // BPM Live indicator tag
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = primary.copy(alpha = 0.15f + 0.15f * heartbeatPulse),
                border = BorderStroke(0.6.dp, primary.copy(alpha = 0.4f + 0.4f * heartbeatPulse))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Pulse",
                        tint = primary,
                        modifier = Modifier
                            .size(9.dp)
                            .scale(0.8f + 0.35f * heartbeatPulse)
                    )
                    Text(
                        text = "${liveBpm.roundToInt()}",
                        color = primary,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Expand Button
            IconButton(
                onClick = onExpand,
                modifier = Modifier
                    .size(24.dp)
                    .testTag("hud_expand_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "Expand HUD",
                    tint = primary,
                    modifier = Modifier.size(13.dp)
                )
            }

            // Close Button
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(24.dp)
                    .testTag("hud_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close HUD",
                    tint = Color(0xFFFF3366),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
}

// ============================================================================
// 2. COMPACT TRANSLUCENT GLASS HUD (WITH SWIPE FILTER & HEARTBEAT PULSE)
// ============================================================================
@Composable
private fun TranslucentCompactHud(
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    net: NetworkDiagnosticTelemetry,
    hw: HardwareTelemetry,
    ai: AiProcessingTelemetry,
    usb: UsbHardwareDiagnosticsTelemetry,
    pc: UsbHardwareDiagnosticsTelemetry,
    selectedCategory: TelemetryCategory,
    swipeDirection: Int,
    liveBpm: Float,
    isPaused: Boolean,
    theme: NeonGlowTheme,
    opacity: Float,
    heartbeatPulse: Float,
    glowIntensity: Float,
    scanlineOffset: Float,
    scanlineBeamAlpha: Float = 0.12f,
    scanlineBeamPos: Float = 0.5f,
    onSelectCategory: (TelemetryCategory) -> Unit,
    onSwipeCategory: (Boolean) -> Unit,
    onTogglePause: () -> Unit,
    onMinimize: () -> Unit,
    onExpand: () -> Unit,
    onCycleTheme: () -> Unit,
    onClose: () -> Unit
) {
    val primary = theme.primary
    val cornerRadius = 16.dp
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = theme.glassTint.copy(alpha = opacity),
        border = BorderStroke(
            (1.2f + 0.8f * heartbeatPulse).dp,
            primary.copy(alpha = 0.45f + 0.50f * heartbeatPulse)
        ),
        modifier = Modifier
            .width(320.dp)
            .shadow(
                elevation = (10 + 12 * heartbeatPulse * glowIntensity).dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = theme.glow,
                spotColor = theme.glow
            )
            .clip(RoundedCornerShape(cornerRadius))
            .pointerInput(selectedCategory) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator > 40f) {
                            onSwipeCategory(false) // Swipe right -> Previous category
                        } else if (dragAccumulator < -40f) {
                            onSwipeCategory(true)  // Swipe left -> Next category
                        }
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                    }
                )
            }
            .drawBehind {
                // Glass frosted scanlines
                val gridSpacing = 16.dp.toPx()
                var y = scanlineOffset % gridSpacing
                while (y < size.height) {
                    drawLine(
                        color = primary.copy(alpha = 0.035f + 0.02f * heartbeatPulse),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += gridSpacing
                }

                // Specular rim light pulsating with heartbeat
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.35f + 0.40f * heartbeatPulse),
                            Color.Transparent
                        )
                    ),
                    start = Offset(14f, 1.5f),
                    end = Offset(size.width - 14f, 1.5f),
                    strokeWidth = 2.2f + heartbeatPulse
                )

                // Corner brackets
                val bracketLen = 12.dp.toPx()
                val strokeW = 1.5.dp.toPx()
                drawLine(primary, Offset(6f, 6f), Offset(6f + bracketLen, 6f), strokeW)
                drawLine(primary, Offset(6f, 6f), Offset(6f, 6f + bracketLen), strokeW)
                drawLine(primary, Offset(size.width - 6f, size.height - 6f), Offset(size.width - 6f - bracketLen, size.height - 6f), strokeW)
                drawLine(primary, Offset(size.width - 6f, size.height - 6f), Offset(size.width - 6f, size.height - 6f - bracketLen), strokeW)
            }
            .testTag("hud_compact_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Cyber scan-line background overlay
            CyberScanlineOverlay(
                scanlineOffset = scanlineOffset,
                beamAlpha = scanlineBeamAlpha,
                beamPositionRatio = scanlineBeamPos,
                primaryColor = primary,
                lineSpacingDp = 4.dp.value,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier.padding(10.dp)
            ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.testTag("hud_drag_handle")
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag",
                        tint = primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(15.dp)
                    )
                    // Beating Heart Vital Indicator
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Heartbeat",
                        tint = primary,
                        modifier = Modifier
                            .size(12.dp)
                            .scale(0.85f + 0.45f * heartbeatPulse)
                    )
                    Text(
                        text = "HUD // ${liveBpm.roundToInt()} BPM",
                        color = primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.6.sp
                    )
                }

                // Action Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onCycleTheme, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Change Theme",
                            tint = primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    IconButton(onClick = onTogglePause, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = if (isPaused) Color(0xFFFFB703) else primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    IconButton(onClick = onExpand, modifier = Modifier.size(22.dp).testTag("hud_expand_btn")) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Expand",
                            tint = primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    IconButton(onClick = onMinimize, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = Icons.Default.ExpandLess,
                            contentDescription = "Minimize",
                            tint = primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(22.dp).testTag("hud_close_btn")) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFFF3366),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ================================================================
            // SWIPE-TO-FILTER CATEGORY SELECTOR CHIPS
            // ================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_category_selector"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TelemetryCategory.values().forEach { category ->
                    val isSelected = category == selectedCategory
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectCategory(category) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) primary.copy(alpha = 0.22f + 0.15f * heartbeatPulse) else Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(
                            if (isSelected) 1.2.dp else 0.6.dp,
                            if (isSelected) primary.copy(alpha = 0.8f + 0.2f * heartbeatPulse) else primary.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = category.badge,
                                color = if (isSelected) primary else primary.copy(alpha = 0.6f),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ================================================================
            // SWIPABLE CATEGORY TELEMETRY CONTENT VIEW
            // ================================================================
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = {
                    if (swipeDirection > 0) {
                        (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> -width } + fadeOut()
                        )
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> width } + fadeOut()
                        )
                    }
                },
                label = "compact_category_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_swipable_content")
            ) { category ->
                when (category) {
                    TelemetryCategory.SYSTEM_STATUS -> {
                        CompactSystemStatusView(
                            cpu = cpu,
                            mem = mem,
                            hw = hw,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }

                    TelemetryCategory.NETWORK_LATENCY -> {
                        CompactNetworkLatencyView(
                            net = net,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }

                    TelemetryCategory.AI_PROCESSING_LOAD -> {
                        CompactAiProcessingView(
                            ai = ai,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }

                    TelemetryCategory.USB_PC_TELEMETRY -> {
                        CompactUsbDiagnosticsView(
                            usb = usb,
                            pc = pc,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Swipe Hint & Heartbeat ECG Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Dots
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TelemetryCategory.values().forEach { cat ->
                        Box(
                            modifier = Modifier
                                .size(if (cat == selectedCategory) 6.dp else 4.dp)
                                .background(
                                    if (cat == selectedCategory) primary else primary.copy(alpha = 0.35f),
                                    CircleShape
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "◀ SWIPE TO FILTER ▶",
                        color = primary.copy(alpha = 0.65f),
                        fontSize = 7.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Heartbeat EKG Pulse Ticker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "VITAL PULSE:",
                        color = primary.copy(alpha = 0.65f),
                        fontSize = 7.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${liveBpm.roundToInt()} BPM",
                        color = primary,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
}

// ============================================================================
// 3. EXPANDED TRANSLUCENT TELEMETRY HUD CONSOLE (WITH SWIPE & ECG PULSE)
// ============================================================================
@Composable
private fun TranslucentExpandedHud(
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    net: NetworkDiagnosticTelemetry,
    hw: HardwareTelemetry,
    ai: AiProcessingTelemetry,
    usb: UsbHardwareDiagnosticsTelemetry,
    pc: UsbHardwareDiagnosticsTelemetry,
    selectedCategory: TelemetryCategory,
    swipeDirection: Int,
    liveBpm: Float,
    isPaused: Boolean,
    theme: NeonGlowTheme,
    opacity: Float,
    heartbeatPulse: Float,
    glowIntensity: Float,
    scanlineOffset: Float,
    scanlineBeamAlpha: Float = 0.12f,
    scanlineBeamPos: Float = 0.5f,
    isSettingsOpen: Boolean,
    onSelectCategory: (TelemetryCategory) -> Unit,
    onSwipeCategory: (Boolean) -> Unit,
    onToggleSettings: () -> Unit,
    onTogglePause: () -> Unit,
    onCollapse: () -> Unit,
    onMinimize: () -> Unit,
    onSelectTheme: (NeonGlowTheme) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onGlowChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    val primary = theme.primary
    val cornerRadius = 18.dp
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = theme.glassTint.copy(alpha = opacity),
        border = BorderStroke(
            (1.5f + 0.9f * heartbeatPulse).dp,
            primary.copy(alpha = 0.50f + 0.50f * heartbeatPulse)
        ),
        modifier = Modifier
            .widthIn(min = 320.dp, max = 360.dp)
            .wrapContentHeight()
            .shadow(
                elevation = (14 + 16 * heartbeatPulse * glowIntensity).dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = theme.glow,
                spotColor = theme.glow
            )
            .clip(RoundedCornerShape(cornerRadius))
            .pointerInput(selectedCategory) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator > 40f) {
                            onSwipeCategory(false)
                        } else if (dragAccumulator < -40f) {
                            onSwipeCategory(true)
                        }
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                    }
                )
            }
            .drawBehind {
                // Frosted glass grid
                val gridSpacing = 20.dp.toPx()
                var y = scanlineOffset % gridSpacing
                while (y < size.height) {
                    drawLine(
                        color = primary.copy(alpha = 0.035f + 0.025f * heartbeatPulse),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += gridSpacing
                }

                // Specular reflection
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.40f + 0.45f * heartbeatPulse),
                            Color.Transparent
                        )
                    ),
                    start = Offset(16f, 1.5f),
                    end = Offset(size.width - 16f, 1.5f),
                    strokeWidth = 2.6f + heartbeatPulse
                )

                // Corner cyber brackets
                val bracketLen = 14.dp.toPx()
                val strokeW = 2.dp.toPx()
                drawLine(primary, Offset(6f, 6f), Offset(6f + bracketLen, 6f), strokeW)
                drawLine(primary, Offset(6f, 6f), Offset(6f, 6f + bracketLen), strokeW)
                drawLine(primary, Offset(size.width - 6f, size.height - 6f), Offset(size.width - 6f - bracketLen, size.height - 6f), strokeW)
                drawLine(primary, Offset(size.width - 6f, size.height - 6f), Offset(size.width - 6f, size.height - 6f - bracketLen), strokeW)
            }
            .testTag("hud_expanded_console")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Cyber scan-line background overlay
            CyberScanlineOverlay(
                scanlineOffset = scanlineOffset,
                beamAlpha = scanlineBeamAlpha,
                beamPositionRatio = scanlineBeamPos,
                primaryColor = primary,
                lineSpacingDp = 4.dp.value,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier.padding(10.dp)
            ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("hud_drag_handle")
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag",
                        tint = primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                    // Heartbeat Vital Wave Indicator
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Pulse",
                        tint = primary,
                        modifier = Modifier
                            .size(13.dp)
                            .scale(0.85f + 0.45f * heartbeatPulse)
                    )
                    Text(
                        text = "HUD // ${selectedCategory.badge} [${liveBpm.roundToInt()} BPM]",
                        color = primary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onToggleSettings, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Glass Settings",
                            tint = primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(onClick = onTogglePause, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = if (isPaused) Color(0xFFFFB703) else primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(onClick = onCollapse, modifier = Modifier.size(24.dp).testTag("hud_collapse_btn")) {
                        Icon(
                            imageVector = Icons.Default.ExpandLess,
                            contentDescription = "Collapse",
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(24.dp).testTag("hud_close_btn")) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFFF3366),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Glassmorphism Settings Drawer
            AnimatedVisibility(
                visible = isSettingsOpen,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "NEON PALETTE & GLASS OPACITY",
                            color = primary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NeonGlowTheme.values().forEach { themePreset ->
                                val isSelected = theme == themePreset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectTheme(themePreset) },
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isSelected) themePreset.primary.copy(alpha = 0.25f) else Color.Transparent,
                                    border = BorderStroke(1.dp, if (isSelected) themePreset.primary else Color.DarkGray)
                                ) {
                                    Text(
                                        text = themePreset.title.substringBefore(" "),
                                        color = themePreset.primary,
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(vertical = 3.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "OPACITY: ${(opacity * 100).toInt()}%",
                                color = primary.copy(alpha = 0.8f),
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Slider(
                                value = opacity,
                                onValueChange = onOpacityChange,
                                valueRange = 0.45f..0.98f,
                                colors = SliderDefaults.colors(
                                    thumbColor = primary,
                                    activeTrackColor = primary,
                                    inactiveTrackColor = primary.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .width(160.dp)
                                    .height(20.dp)
                                    .testTag("hud_opacity_slider")
                            )
                        }
                    }
                }
            }

            // ================================================================
            // SWIPE-TO-FILTER CATEGORY SELECTOR TABS
            // ================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_expanded_category_tabs"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TelemetryCategory.values().forEach { category ->
                    val isSelected = category == selectedCategory
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectCategory(category) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) primary.copy(alpha = 0.22f + 0.15f * heartbeatPulse) else Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(
                            if (isSelected) 1.2.dp else 0.6.dp,
                            if (isSelected) primary.copy(alpha = 0.85f + 0.15f * heartbeatPulse) else primary.copy(alpha = 0.25f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = category.badge,
                                color = if (isSelected) primary else primary.copy(alpha = 0.6f),
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium
                            )
                            Text(
                                text = category.title,
                                color = if (isSelected) primary.copy(alpha = 0.9f) else primary.copy(alpha = 0.5f),
                                fontSize = 7.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ================================================================
            // LIVE NEON HEARTBEAT ECG CARDIOGRAM STRIP
            // ================================================================
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.8.dp, primary.copy(alpha = 0.3f + 0.3f * heartbeatPulse)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Vital",
                            tint = primary,
                            modifier = Modifier
                                .size(11.dp)
                                .scale(0.85f + 0.45f * heartbeatPulse)
                        )
                        Text(
                            text = "TELEMETRY HEARTBEAT: ${liveBpm.roundToInt()} BPM",
                            color = primary,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    NeonEcgHeartbeatWaveform(
                        heartbeatPulse = heartbeatPulse,
                        primaryColor = primary,
                        modifier = Modifier
                            .width(110.dp)
                            .height(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ================================================================
            // EXPANDED SWIPABLE CATEGORY VIEW
            // ================================================================
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = {
                    if (swipeDirection > 0) {
                        (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> -width } + fadeOut()
                        )
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> width } + fadeOut()
                        )
                    }
                },
                label = "expanded_category_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_expanded_content")
            ) { category ->
                when (category) {
                    TelemetryCategory.SYSTEM_STATUS -> {
                        ExpandedSystemStatusView(
                            cpu = cpu,
                            mem = mem,
                            hw = hw,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }

                    TelemetryCategory.NETWORK_LATENCY -> {
                        ExpandedNetworkLatencyView(
                            net = net,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }

                    TelemetryCategory.AI_PROCESSING_LOAD -> {
                        ExpandedAiProcessingView(
                            ai = ai,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }

                    TelemetryCategory.USB_PC_TELEMETRY -> {
                        ExpandedUsbDiagnosticsView(
                            usb = usb,
                            pc = pc,
                            primary = primary,
                            heartbeatPulse = heartbeatPulse
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Footer Navigation Ticker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TelemetryCategory.values().forEach { cat ->
                        Box(
                            modifier = Modifier
                                .size(if (cat == selectedCategory) 7.dp else 4.dp)
                                .background(
                                    if (cat == selectedCategory) primary else primary.copy(alpha = 0.35f),
                                    CircleShape
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "SWIPE OR TAP TO SWITCH CATEGORY",
                        color = primary.copy(alpha = 0.7f),
                        fontSize = 7.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "SYNCED // ZERO-LEAK",
                    color = primary.copy(alpha = 0.7f),
                    fontSize = 7.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
}

// ============================================================================
// COMPACT CATEGORY SUB-VIEWS (SYSTEM, NETWORK, AI)
// ============================================================================

@Composable
private fun CompactSystemStatusView(
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    hw: HardwareTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 3 Radial Gauges: CPU, RAM, Battery
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonRadialProgressGauge(
                label = "CPU",
                percentage = cpu.overallCpuUsage / 100f,
                displayValue = "${String.format(Locale.US, "%.0f", cpu.overallCpuUsage)}%",
                subText = "${cpu.coreFrequenciesMhz.maxOrNull() ?: 2840}MHz",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "RAM",
                percentage = mem.systemRamUsagePercent / 100f,
                displayValue = "${String.format(Locale.US, "%.0f", mem.systemRamUsagePercent)}%",
                subText = "${mem.systemAvailRamMb}MB Free",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "PWR",
                percentage = hw.batteryPercent / 100f,
                displayValue = "${hw.batteryPercent}%",
                subText = "${hw.batteryTemperatureC}°C",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // CPU Waveform
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CPU LOAD MATRIX (30s)",
                        color = primary.copy(alpha = 0.85f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${cpu.activeThreadCount} Threads",
                        color = primary,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                MiniNeonSparkline(
                    data = cpu.cpuHistory,
                    color = primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactNetworkLatencyView(
    net: NetworkDiagnosticTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonRadialProgressGauge(
                label = "PING",
                percentage = (net.pingLatencyMs / 120f).coerceIn(0f, 1f),
                displayValue = "${net.pingLatencyMs}ms",
                subText = if (net.pingLatencyMs < 30) "ULTRA FAST" else "NORMAL",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "RX SPEED",
                percentage = (net.rxSpeedKbps / 3000f).coerceIn(0f, 1f),
                displayValue = "${net.rxSpeedKbps.toInt()}K",
                subText = "Download",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "TX SPEED",
                percentage = (net.txSpeedKbps / 1000f).coerceIn(0f, 1f),
                displayValue = "${net.txSpeedKbps.toInt()}K",
                subText = "Upload",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PING RTT HISTOGRAM (25s)",
                        color = primary.copy(alpha = 0.85f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${net.wifiRssiDbm} dBm (Wi-Fi 6)",
                        color = primary,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                MiniNeonSparkline(
                    data = net.pingHistory.map { it.toFloat() },
                    color = primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactAiProcessingView(
    ai: AiProcessingTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonRadialProgressGauge(
                label = "NPU LOAD",
                percentage = ai.npuLoadPercent / 100f,
                displayValue = "${String.format(Locale.US, "%.0f", ai.npuLoadPercent)}%",
                subText = "${String.format(Locale.US, "%.1f", ai.tensorOpsTflops)} TFLOPS",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "TOKENS/S",
                percentage = (ai.tokenThroughputToksPerSec / 100f).coerceIn(0f, 1f),
                displayValue = "${String.format(Locale.US, "%.0f", ai.tokenThroughputToksPerSec)}",
                subText = "Throughput",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "LATENCY",
                percentage = (ai.inferenceLatencyMs / 250f).coerceIn(0f, 1f),
                displayValue = "${ai.inferenceLatencyMs}ms",
                subText = "${String.format(Locale.US, "%.0f", ai.promptCacheHitRatePercent)}% Cache",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEURAL INFERENCE STREAM",
                        color = primary.copy(alpha = 0.85f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${ai.activeContextTokens} / ${ai.maxContextTokens} ctx",
                        color = primary,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                MiniNeonSparkline(
                    data = ai.aiLoadHistory,
                    color = primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )
            }
        }
    }
}

// ============================================================================
// EXPANDED CATEGORY SUB-VIEWS (SYSTEM, NETWORK, AI)
// ============================================================================

@Composable
private fun ExpandedSystemStatusView(
    cpu: CpuTelemetry,
    mem: MemoryTelemetry,
    hw: HardwareTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Octa Core Usage Matrix
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OCTA-CORE CPU MATRIX (${String.format(Locale.US, "%.1f", cpu.overallCpuUsage)}% LOAD)",
                        color = primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${cpu.coreFrequenciesMhz.maxOrNull() ?: 2840} MHz",
                        color = primary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                MiniNeonSparkline(
                    data = cpu.cpuHistory,
                    color = primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                cpu.coreUsages.take(8).forEachIndexed { coreIdx, usage ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "C$coreIdx",
                            color = primary.copy(alpha = 0.7f),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((usage / 100f).coerceIn(0f, 1f))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(primary.copy(alpha = 0.4f), primary)
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${String.format(Locale.US, "%3.0f", usage)}%",
                            color = primary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Memory & Power Diagnostics Table
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ExpandedStatRow("JVM Heap Allocation", "${mem.heapUsedMb} MB / ${mem.heapMaxMb} MB (${mem.heapFreeMb} MB Free)", primary)
                ExpandedStatRow("System RAM Matrix", "${mem.systemTotalRamMb - mem.systemAvailRamMb} MB / ${mem.systemTotalRamMb} MB (${String.format(Locale.US, "%.1f", mem.systemRamUsagePercent)}%)", primary)
                ExpandedStatRow("Battery Cell & Thermals", "${hw.batteryPercent}% • ${hw.batteryVoltageMv} mV • ${hw.batteryTemperatureC}°C", primary)
                ExpandedStatRow("Power Draw Rate", "${hw.batteryPowerDrawMa} mA (${if (hw.isCharging) "CHARGING" else "DISCHARGING"})", primary)
                ExpandedStatRow("Sensors (Lux/Pressure)", "${hw.ambientLightLux.toInt()} Lux • ${hw.barometerPressureHpa.toInt()} hPa", primary)
            }
        }
    }
}

@Composable
private fun ExpandedNetworkLatencyView(
    net: NetworkDiagnosticTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Ping Histogram
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RTT LATENCY HISTOGRAM (${net.pingLatencyMs} ms)",
                        color = primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "TARGET: ${net.pingTarget.substringBefore(" ")}",
                        color = primary,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                MiniNeonSparkline(
                    data = net.pingHistory.map { it.toFloat() },
                    color = primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                )
            }
        }

        // Network Sockets & Interface Readouts
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ExpandedStatRow("Active Interface", net.activeInterface, primary)
                ExpandedStatRow("Local IPv4 / Gateway", "${net.ipAddress} → ${net.gatewayIp}", primary)
                ExpandedStatRow("Wi-Fi Signal & Link", "${net.wifiRssiDbm} dBm • ${net.wifiLinkSpeedMbps} Mbps • ${net.wifiFrequencyMhz} MHz", primary)
                ExpandedStatRow("Live Throughput", "↓${net.rxSpeedKbps.toInt()} KB/s  ↑${net.txSpeedKbps.toInt()} KB/s", primary)
                ExpandedStatRow("Total Data Transfer", "↓${net.totalRxBytes / (1024 * 1024)} MB  ↑${net.totalTxBytes / (1024 * 1024)} MB", primary)
                ExpandedStatRow("Packet Drop / MTU", "${net.packetDropRate * 100}% loss • MTU ${net.mtu}", primary)
            }
        }
    }
}

@Composable
private fun ExpandedAiProcessingView(
    ai: AiProcessingTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // AI Load Stream
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEURAL ENGINE ACCELERATOR (${String.format(Locale.US, "%.1f", ai.npuLoadPercent)}% LOAD)",
                        color = primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", ai.tensorOpsTflops)} TFLOPS",
                        color = primary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                MiniNeonSparkline(
                    data = ai.aiLoadHistory,
                    color = primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                )
            }
        }

        // AI Engine & Token Diagnostics Table
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ExpandedStatRow("Active AI Model", ai.activeModelName, primary)
                ExpandedStatRow("Token Generation Rate", "${String.format(Locale.US, "%.1f", ai.tokenThroughputToksPerSec)} tok/s • Latency ${ai.inferenceLatencyMs} ms", primary)
                ExpandedStatRow("Context Window Used", "${ai.activeContextTokens} / ${ai.maxContextTokens} tokens (${String.format(Locale.US, "%.1f", (ai.activeContextTokens.toFloat() / ai.maxContextTokens) * 100)}%)", primary)
                ExpandedStatRow("Prompt Cache Hit Rate", "${String.format(Locale.US, "%.1f", ai.promptCacheHitRatePercent)}% • ${ai.attentionLayerDepth} Attention Layers", primary)
                ExpandedStatRow("Cumulative Tokens", "Prompts: ${ai.promptTokensProcessed / 1000}k • Outputs: ${ai.completionTokensGenerated / 1000}k", primary)
                ExpandedStatRow("Engine Architecture", ai.neuralEngineState, primary)
            }
        }
    }
}

// ============================================================================
// HELPER COMPOSABLES: NEON GAUGES, SPARKLINE & ECG CARDIOGRAM
// ============================================================================

@Composable
private fun ExpandedStatRow(label: String, value: String, primary: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = primary.copy(alpha = 0.7f),
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            color = primary,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun NeonRadialProgressGauge(
    label: String,
    percentage: Float,
    displayValue: String,
    subText: String,
    primaryColor: Color,
    glowPulse: Float,
    modifier: Modifier = Modifier
) {
    val clamped = percentage.coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(54.dp)
        ) {
            Canvas(modifier = Modifier.size(50.dp)) {
                val strokeW = 4.dp.toPx()
                val radius = (size.minDimension - strokeW) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Background track
                drawCircle(
                    color = primaryColor.copy(alpha = 0.15f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeW)
                )

                // Active progress arc
                val sweepAngle = clamped * 360f
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.5f),
                            primaryColor,
                            Color.White.copy(alpha = 0.8f)
                        )
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeW + (0.8f * glowPulse), cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayValue,
                    color = primaryColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            color = primaryColor,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = subText,
            color = primaryColor.copy(alpha = 0.7f),
            fontSize = 7.5.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun MiniNeonSparkline(
    data: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (data.isEmpty()) return@Canvas

        val maxVal = (data.maxOrNull() ?: 100f).coerceAtLeast(10f)
        val minVal = 0f
        val range = (maxVal - minVal).coerceAtLeast(1f)

        val w = size.width
        val h = size.height
        val stepX = if (data.size > 1) w / (data.size - 1) else w

        val path = Path()
        val fillPath = Path()

        data.forEachIndexed { index, value ->
            val x = index * stepX
            val normalized = ((value - minVal) / range).coerceIn(0f, 1f)
            val y = h - (normalized * (h - 4f)) - 2f

            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        fillPath.lineTo(w, h)
        fillPath.close()

        // Draw gradient area
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.35f), Color.Transparent)
            )
        )

        // Draw line
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.8f, cap = StrokeCap.Round)
        )

        // Highlight latest point
        if (data.isNotEmpty()) {
            val lastVal = data.last()
            val lastX = (data.size - 1) * stepX
            val lastY = h - (((lastVal - minVal) / range).coerceIn(0f, 1f) * (h - 4f)) - 2f
            drawCircle(
                color = Color.White,
                radius = 2.5f,
                center = Offset(lastX, lastY)
            )
            drawCircle(
                color = color,
                radius = 4f,
                center = Offset(lastX, lastY),
                style = Stroke(width = 1f)
            )
        }
    }
}

@Composable
private fun NeonEcgHeartbeatWaveform(
    heartbeatPulse: Float,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        val path = Path()
        path.moveTo(0f, midY)
        path.lineTo(w * 0.20f, midY)
        // P-wave
        path.lineTo(w * 0.25f, midY - (h * 0.18f * heartbeatPulse))
        path.lineTo(w * 0.30f, midY)
        path.lineTo(w * 0.38f, midY)
        // Q-drop
        path.lineTo(w * 0.42f, midY + (h * 0.20f * heartbeatPulse))
        // R-spike (sharp systolic peak)
        path.lineTo(w * 0.48f, midY - (h * 0.48f * heartbeatPulse))
        // S-drop
        path.lineTo(w * 0.54f, midY + (h * 0.32f * heartbeatPulse))
        // T-wave (atrial recovery)
        path.lineTo(w * 0.60f, midY)
        path.lineTo(w * 0.70f, midY - (h * 0.25f * heartbeatPulse))
        path.lineTo(w * 0.80f, midY)
        path.lineTo(w, midY)

        // Draw background ECG trace
        drawPath(
            path = path,
            color = primaryColor.copy(alpha = 0.3f),
            style = Stroke(width = 1.2f)
        )

        // Draw pulsing active ECG trace
        drawPath(
            path = path,
            color = primaryColor.copy(alpha = 0.6f + 0.4f * heartbeatPulse),
            style = Stroke(width = 1.8f + heartbeatPulse, cap = StrokeCap.Round)
        )

        // Lead indicator spark
        val sparkX = w * 0.48f
        val sparkY = midY - (h * 0.48f * heartbeatPulse)
        drawCircle(
            color = Color.White,
            radius = 2.2f + heartbeatPulse,
            center = Offset(sparkX, sparkY)
        )
    }
}

// ============================================================================
// 4. ANIMATED CYBER-BRAIN SCAN-LINE OVERLAY
// ============================================================================
@Composable
fun CyberScanlineOverlay(
    scanlineOffset: Float,
    beamAlpha: Float,
    beamPositionRatio: Float,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    lineSpacingDp: Float = 3.5f
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val spacingPx = lineSpacingDp.dp.toPx()
        val totalH = size.height
        val totalW = size.width

        // 1. Fine horizontal raster scanlines
        var y = (scanlineOffset % spacingPx)
        while (y < totalH) {
            drawLine(
                color = primaryColor.copy(alpha = 0.045f),
                start = Offset(0f, y),
                end = Offset(totalW, y),
                strokeWidth = 1f
            )
            y += spacingPx
        }

        // 2. Sweeping electron scan beam
        val beamY = totalH * beamPositionRatio
        val beamThickness = 48.dp.toPx()

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    primaryColor.copy(alpha = beamAlpha * 0.35f),
                    primaryColor.copy(alpha = beamAlpha),
                    primaryColor.copy(alpha = beamAlpha * 0.35f),
                    Color.Transparent
                ),
                startY = beamY - beamThickness / 2f,
                endY = beamY + beamThickness / 2f
            ),
            topLeft = Offset(0f, beamY - beamThickness / 2f),
            size = Size(totalW, beamThickness)
        )

        // 3. Crisp sweep wavefront line
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    primaryColor.copy(alpha = beamAlpha * 1.5f).copy(alpha = (beamAlpha * 1.5f).coerceIn(0f, 1f)),
                    Color.White.copy(alpha = (beamAlpha * 1.2f).coerceIn(0f, 0.9f)),
                    primaryColor.copy(alpha = beamAlpha * 1.5f).copy(alpha = (beamAlpha * 1.5f).coerceIn(0f, 1f)),
                    Color.Transparent
                )
            ),
            start = Offset(0f, beamY),
            end = Offset(totalW, beamY),
            strokeWidth = 1.6f
        )
    }
}

// ============================================================================
// 5. COLLAPSIBLE DIAGNOSTIC TEXT LOG DRAWER
// ============================================================================
@Composable
fun DiagnosticLogDrawer(
    alerts: List<SystemDiagnosticAlert>,
    latestWarning: SystemDiagnosticAlert?,
    isExpanded: Boolean,
    theme: NeonGlowTheme,
    opacity: Float,
    heartbeatPulse: Float,
    scanlineOffset: Float,
    scanlineBeamAlpha: Float,
    scanlineBeamPos: Float,
    onToggleExpand: () -> Unit,
    onSimulateWarning: () -> Unit,
    onDismissAlert: (String) -> Unit,
    onClearAll: () -> Unit,
    onMitigateAlert: (SystemDiagnosticAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = theme.primary
    val warningColor = Color(0xFFFFB300)
    val criticalColor = Color(0xFFFF3366)
    val infoColor = Color(0xFF00E5FF)

    val activeAlertsCount = alerts.size
    val hasWarnings = latestWarning != null || alerts.any { it.severity == AlertSeverity.WARN || it.severity == AlertSeverity.CRITICAL }

    // Color theme for drawer border based on alerts
    val headerBorderColor = when {
        alerts.any { it.severity == AlertSeverity.CRITICAL } -> criticalColor
        alerts.any { it.severity == AlertSeverity.WARN } -> warningColor
        else -> primary
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = theme.glassTint.copy(alpha = (opacity + 0.08f).coerceAtMost(0.96f)),
        border = BorderStroke(
            (1.2f + if (hasWarnings) 0.6f * heartbeatPulse else 0f).dp,
            headerBorderColor.copy(alpha = if (hasWarnings) 0.75f + 0.25f * heartbeatPulse else 0.45f)
        ),
        modifier = modifier
            .widthIn(min = 320.dp, max = 360.dp)
            .shadow(
                elevation = if (hasWarnings) (12 + 10 * heartbeatPulse).dp else 8.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = if (hasWarnings) warningColor else theme.glow,
                spotColor = if (hasWarnings) warningColor else theme.glow
            )
            .clip(RoundedCornerShape(12.dp))
            .testTag("hud_diagnostic_drawer")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            CyberScanlineOverlay(
                scanlineOffset = scanlineOffset,
                beamAlpha = scanlineBeamAlpha * 0.7f,
                beamPositionRatio = scanlineBeamPos,
                primaryColor = headerBorderColor,
                lineSpacingDp = 4f,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                // Collapsible Drawer Header Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleExpand() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("diagnostic_drawer_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Flashing status icon
                        Icon(
                            imageVector = if (hasWarnings) Icons.Default.Warning else Icons.Default.Info,
                            contentDescription = "Diagnostic Status",
                            tint = if (hasWarnings) warningColor else primary,
                            modifier = Modifier
                                .size(16.dp)
                                .scale(if (hasWarnings) 0.9f + 0.35f * heartbeatPulse else 1f)
                        )

                        Text(
                            text = "DIAGNOSTIC LOGS",
                            color = if (hasWarnings) warningColor else primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )

                        // Alert Counter Badge
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (hasWarnings) warningColor.copy(alpha = 0.25f) else primary.copy(alpha = 0.2f),
                            border = BorderStroke(0.6.dp, if (hasWarnings) warningColor else primary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "$activeAlertsCount",
                                color = if (hasWarnings) warningColor else primary,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isExpanded && latestWarning != null) {
                            Text(
                                text = "[${latestWarning.errorCode}] ${latestWarning.message.take(18)}...",
                                color = warningColor,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }

                        IconButton(
                            onClick = onToggleExpand,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse Drawer" else "Expand Drawer",
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Animated Collapsible Content Body
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Horizontal divider
                        Divider(
                            thickness = 0.8.dp,
                            color = primary.copy(alpha = 0.25f)
                        )

                        // Action Bar: Simulate warning & Clear all
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SYSTEM EVENT STREAM",
                                color = primary.copy(alpha = 0.6f),
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                // Simulate Warning Button
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = warningColor.copy(alpha = 0.15f),
                                    border = BorderStroke(0.6.dp, warningColor.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clickable { onSimulateWarning() }
                                        .testTag("hud_simulate_warning_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Simulate",
                                            tint = warningColor,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "+ SIM ALERT",
                                            color = warningColor,
                                            fontSize = 7.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Clear All Button
                                if (alerts.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.Black.copy(alpha = 0.4f),
                                        border = BorderStroke(0.6.dp, primary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .clickable { onClearAll() }
                                            .testTag("hud_clear_alerts_btn")
                                    ) {
                                        Text(
                                            text = "CLEAR ALL",
                                            color = primary.copy(alpha = 0.8f),
                                            fontSize = 7.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Alerts Scrollable List / Log Drawer Content
                        if (alerts.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.3f),
                                border = BorderStroke(0.6.dp, primary.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Nominal",
                                        tint = Color(0xFF00E676),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "ALL HARDWARE & NPU SUBSYSTEMS NOMINAL. NO ACTIVE FAULTS.",
                                        color = Color(0xFF00E676).copy(alpha = 0.85f),
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 160.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(alerts, key = { it.id }) { alert ->
                                    val alertColor = when (alert.severity) {
                                        AlertSeverity.CRITICAL -> criticalColor
                                        AlertSeverity.WARN -> warningColor
                                        AlertSeverity.INFO -> infoColor
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.Black.copy(alpha = 0.45f),
                                        border = BorderStroke(0.8.dp, alertColor.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    // Severity indicator pill
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = alertColor.copy(alpha = 0.25f)
                                                    ) {
                                                        Text(
                                                            text = alert.severity.name,
                                                            color = alertColor,
                                                            fontSize = 7.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Black,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }

                                                    Text(
                                                        text = "[${alert.subsystem}] ${alert.errorCode}",
                                                        color = alertColor,
                                                        fontSize = 8.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                Text(
                                                    text = alert.timestamp,
                                                    color = primary.copy(alpha = 0.5f),
                                                    fontSize = 7.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }

                                            Text(
                                                text = alert.message,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace
                                            )

                                            // Action row: Mitigate / Dismiss
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "REC: ${alert.suggestedMitigation}",
                                                    color = primary.copy(alpha = 0.7f),
                                                    fontSize = 7.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )

                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    // Mitigate button
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = alertColor.copy(alpha = 0.2f),
                                                        border = BorderStroke(0.5.dp, alertColor.copy(alpha = 0.6f)),
                                                        modifier = Modifier.clickable { onMitigateAlert(alert) }
                                                    ) {
                                                        Text(
                                                            text = "RESOLVE",
                                                            color = alertColor,
                                                            fontSize = 7.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }

                                                    // Dismiss button
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = Color.White.copy(alpha = 0.08f),
                                                        modifier = Modifier.clickable { onDismissAlert(alert.id) }
                                                    ) {
                                                        Text(
                                                            text = "DISMISS",
                                                            color = Color.White.copy(alpha = 0.6f),
                                                            fontSize = 7.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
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
        }
    }
}

// ============================================================================
// USB & PC HOST TELEMETRY COMPACT & EXPANDED VIEWS
// ============================================================================

@Composable
private fun CompactUsbDiagnosticsView(
    usb: UsbHardwareDiagnosticsTelemetry,
    pc: UsbHardwareDiagnosticsTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    val ramPct = if (pc.hostRamTotalGb > 0) ((pc.hostRamUsedGb / pc.hostRamTotalGb) * 100).toFloat() else 0f
    val diskPct = if (pc.hostDiskTotalGb > 0) (((pc.hostDiskTotalGb - pc.hostDiskFreeGb) / pc.hostDiskTotalGb) * 100).toFloat() else 0f

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonRadialProgressGauge(
                label = "PC CPU",
                percentage = (pc.hostCpuUsagePct / 100f).coerceIn(0f, 1f),
                displayValue = "${pc.hostCpuUsagePct.toInt()}%",
                subText = if (pc.isConnected) "HOST LIVE" else "BUS IDLE",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "PC RAM",
                percentage = (ramPct / 100f).coerceIn(0f, 1f),
                displayValue = "${ramPct.toInt()}%",
                subText = "${pc.hostRamUsedGb.toInt()}GB USED",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "USB LINK",
                percentage = if (usb.isConnected) 1f else 0.2f,
                displayValue = "${usb.latencyMs}ms",
                subText = "PORT ${pc.adbTunnelPort}",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HOST TELEMETRY LINK",
                        color = primary.copy(alpha = 0.85f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (pc.isConnected) "CONNECTED [${pc.hostPlatform}]" else "AWAITING USB HOST",
                        color = if (pc.isConnected) Color(0xFF00FF88) else Color(0xFFFFB703),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ENDPOINTS: ${usb.endpoints.size} • DISK: ${diskPct.toInt()}%",
                        color = primary.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "PORT: ${pc.adbTunnelPort}",
                        color = primary.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedUsbDiagnosticsView(
    usb: UsbHardwareDiagnosticsTelemetry,
    pc: UsbHardwareDiagnosticsTelemetry,
    primary: Color,
    heartbeatPulse: Float
) {
    val ramPct = if (pc.hostRamTotalGb > 0) ((pc.hostRamUsedGb / pc.hostRamTotalGb) * 100).toFloat() else 0f
    val diskPct = if (pc.hostDiskTotalGb > 0) (((pc.hostDiskTotalGb - pc.hostDiskFreeGb) / pc.hostDiskTotalGb) * 100).toFloat() else 0f

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Usb,
                    contentDescription = "USB",
                    tint = primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "HARDWARE & PC HOST TELEMETRY",
                    color = primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Surface(
                shape = RoundedCornerShape(3.dp),
                color = if (pc.isConnected) Color(0xFF00FF88).copy(alpha = 0.15f) else Color(0xFFFFB703).copy(alpha = 0.15f),
                border = BorderStroke(0.6.dp, if (pc.isConnected) Color(0xFF00FF88) else Color(0xFFFFB703))
            ) {
                Text(
                    text = if (pc.isConnected) "DAEMON ACTIVE" else "STANDALONE USB",
                    color = if (pc.isConnected) Color(0xFF00FF88) else Color(0xFFFFB703),
                    fontSize = 7.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonRadialProgressGauge(
                label = "HOST CPU",
                percentage = (pc.hostCpuUsagePct / 100f).coerceIn(0f, 1f),
                displayValue = "${pc.hostCpuUsagePct.toInt()}%",
                subText = pc.hostCpuModel.take(12),
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "HOST RAM",
                percentage = (ramPct / 100f).coerceIn(0f, 1f),
                displayValue = "${ramPct.toInt()}%",
                subText = "${pc.hostRamUsedGb.toInt()}/${pc.hostRamTotalGb.toInt()} GB",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )

            NeonRadialProgressGauge(
                label = "HOST DISK",
                percentage = (diskPct / 100f).coerceIn(0f, 1f),
                displayValue = "${diskPct.toInt()}%",
                subText = "${pc.hostDiskFreeGb.toInt()}GB Free",
                primaryColor = primary,
                glowPulse = heartbeatPulse
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            color = Color.Black.copy(alpha = 0.40f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.8.dp, primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = "HOST DETAILS // ${if (pc.isConnected) pc.hostPlatform else "DISCONNECTED"}",
                    color = primary,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "MODE: ${pc.connectionMode}",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "PORT: ${pc.adbTunnelPort}",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PHY: ${usb.usbSpeedMode}",
                        color = primary.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "LATENCY: ${usb.latencyMs} ms",
                        color = primary.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
