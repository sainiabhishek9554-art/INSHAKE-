package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.system.jarvis.JarvisDynamicToolSynthesizerEngine
import com.example.system.jarvis.JarvisHardwareSensorTelemetryEngine
import com.example.system.jarvis.JarvisProactiveBriefingEngine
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
import kotlinx.coroutines.launch

/**
 * Master J.A.R.V.I.S. Frontier Intelligence Cockpit Dialog.
 * Encompasses Phases 1, 2, 3, and 4 in one seamless interface.
 */
@Composable
fun JarvisMasterCockpitDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val briefingEngine = remember { JarvisProactiveBriefingEngine.getInstance(context) }
    val telemetryEngine = remember { JarvisHardwareSensorTelemetryEngine.getInstance(context) }
    val toolEngine = remember { JarvisDynamicToolSynthesizerEngine.getInstance(context) }

    val dossierState by briefingEngine.dossierState.collectAsState()
    val telemetryState by telemetryEngine.telemetryState.collectAsState()
    val toolResults by toolEngine.recentResults.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Dossier, 1: Armor Sensors, 2: 3D Hologram, 3: Tool Synthesizer
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = {
            briefingEngine.stopSpeaking()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 700.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(NeonCyan, NeonAmber, NeonPurple))
                    ),
                    RoundedCornerShape(20.dp)
                ),
            color = CyberDarkSurface.copy(alpha = 0.98f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .padding(bottom = 44.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.2f))
                                    .border(1.dp, NeonCyan, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "J.A.R.V.I.S. MATRIX",
                                    color = NeonCyan,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Physical Autonomous Operating Intelligence",
                                    color = CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                briefingEngine.stopSpeaking()
                                onDismiss()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = CyberTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tab Selector Deck
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        JarvisNavTab(
                            title = "P1: DOSSIER",
                            isSelected = selectedTab == 0,
                            color = NeonCyan,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        JarvisNavTab(
                            title = "P2: SENSORS",
                            isSelected = selectedTab == 1,
                            color = NeonAmber,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                        JarvisNavTab(
                            title = "P3: 3D HUD",
                            isSelected = selectedTab == 2,
                            color = NeonPurple,
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.weight(1f)
                        )
                        JarvisNavTab(
                            title = "P4: SYNTH",
                            isSelected = selectedTab == 3,
                            color = NeonEmerald,
                            onClick = { selectedTab = 3 },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Main Tab Content Area
                    when (selectedTab) {
                        0 -> JarvisDossierTab(briefingEngine, dossierState)
                        1 -> JarvisSensorTelemetryTab(telemetryState)
                        2 -> Jarvis3dHologramTab(telemetryState)
                        3 -> JarvisToolSynthesizerTab(toolEngine, toolResults)
                    }
                }

                // Bottom Floating Scroll Controller
                val isScrollable = scrollState.maxValue > 0
                if (isScrollable) {
                    val isAtBottom = scrollState.value >= scrollState.maxValue - 40
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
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
                                .testTag("jarvis_cockpit_scroll_btn")
                                .height(36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAtBottom) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isAtBottom) "TOP" else "BOTTOM",
                                    color = NeonCyan,
                                    fontSize = 9.sp,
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

@Composable
fun JarvisNavTab(
    title: String,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(34.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) color.copy(alpha = 0.22f) else CyberCardSurface,
        border = BorderStroke(1.dp, if (isSelected) color else CyberCardBorder)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                color = if (isSelected) color else CyberTextSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun JarvisDossierTab(
    briefingEngine: JarvisProactiveBriefingEngine,
    state: com.example.system.jarvis.ExecutiveDossierState
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Voice Briefing Bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CyberBlack.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (state.isSpeaking) Icons.Default.GraphicEq else Icons.Default.Mic,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = state.greeting,
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = state.timeFormatted,
                            color = CyberTextSecondary,
                            fontSize = 9.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            if (state.isSpeaking) briefingEngine.stopSpeaking() else briefingEngine.speakDossier()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.25f)),
                        border = BorderStroke(1.dp, NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (state.isSpeaking) "STOP AUDIO" else "PLAY DOSSIER",
                            color = NeonCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(
                        onClick = { briefingEngine.generateProactiveDossier() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NeonCyan, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Environmental & Battery Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = state.weatherSummary, color = CyberTextPrimary, fontSize = 9.sp, maxLines = 1)
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = state.batteryHealth, color = CyberTextPrimary, fontSize = 9.sp, maxLines = 1)
                }
            }
        }

        // Agenda & Action Items
        Text(
            text = "PRIORITY ACTION ITEMS & TRAJECTORY",
            color = NeonCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        state.items.forEach { item ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberCardSurface,
                border = BorderStroke(
                    1.dp,
                    if (item.priority == "HIGH") NeonAmber.copy(alpha = 0.6f) else CyberCardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            color = if (item.priority == "HIGH") NeonAmber else CyberTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (item.priority == "HIGH") NeonAmber.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = item.priority,
                                color = if (item.priority == "HIGH") NeonAmber else NeonCyan,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(text = item.description, color = CyberTextSecondary, fontSize = 9.5.sp)
                }
            }
        }
    }
}

@Composable
fun JarvisSensorTelemetryTab(state: com.example.system.jarvis.ArmorTelemetryState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "LIVE ARMOR HARDWARE SENSORS",
            color = NeonAmber,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SensorGaugeCard(
                title = "AMBIENT LUX",
                value = "%.1f lx".format(state.lux),
                subtitle = state.lightStatus,
                accentColor = NeonAmber,
                icon = Icons.Default.WbSunny,
                modifier = Modifier.weight(1f)
            )
            SensorGaugeCard(
                title = "BAROMETER",
                value = "%.1f hPa".format(state.barometricPressureHpa),
                subtitle = "Alt: %.1fm".format(state.estimatedAltitudeMeters),
                accentColor = NeonCyan,
                icon = Icons.Default.Speed,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SensorGaugeCard(
                title = "MAGNETIC EMF",
                value = "%.1f µT".format(state.magneticFieldStrengthUt),
                subtitle = "Heading: ${state.compassDirection} (${state.compassAzimuthDegrees.toInt()}°)",
                accentColor = NeonPurple,
                icon = Icons.Default.CompassCalibration,
                modifier = Modifier.weight(1f)
            )
            SensorGaugeCard(
                title = "G-FORCE & TILT",
                value = "%.2f G".format(state.gForce),
                subtitle = "Pitch: ${state.pitchAngleDegrees.toInt()}° | Roll: ${state.rollAngleDegrees.toInt()}°",
                accentColor = NeonEmerald,
                icon = Icons.Default.Speed,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SensorGaugeCard(
                title = "BATTERY TEMP",
                value = "%.1f °C".format(state.batteryTempCelsius),
                subtitle = "Voltage: ${state.batteryVoltageMv} mV",
                accentColor = NeonAmber,
                icon = Icons.Default.Thermostat,
                modifier = Modifier.weight(1f)
            )
            SensorGaugeCard(
                title = "CPU GOVERNOR",
                value = "${state.cpuGovernorLoadPercent}% Load",
                subtitle = "Hardware state nominal",
                accentColor = NeonCyan,
                icon = Icons.Default.Dashboard,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SensorGaugeCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(84.dp),
        shape = RoundedCornerShape(10.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
            }
            Text(text = value, color = accentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(text = subtitle, color = CyberTextMuted, fontSize = 8.sp, maxLines = 1)
        }
    }
}

@Composable
fun Jarvis3dHologramTab(state: com.example.system.jarvis.ArmorTelemetryState) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "3D GYROSCOPIC RESONANCE ORB",
            color = NeonPurple,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "Tilt device or drag orb to test physical gyro tracking",
            color = CyberTextSecondary,
            fontSize = 9.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        JarvisHologram3dPhysicsOrb(
            size = 200.dp,
            pitchTilt = state.pitchAngleDegrees,
            rollTilt = state.rollAngleDegrees,
            primaryColor = NeonCyan,
            secondaryColor = NeonPurple
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CyberBlack.copy(alpha = 0.8f),
            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
        ) {
            Text(
                text = "PITCH: ${state.pitchAngleDegrees.toInt()}°  •  ROLL: ${state.rollAngleDegrees.toInt()}°  •  HEADING: ${state.compassDirection}",
                color = NeonPurple,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun JarvisToolSynthesizerTab(
    toolEngine: JarvisDynamicToolSynthesizerEngine,
    results: List<com.example.system.jarvis.SynthesizedToolResult>
) {
    var customExpr by remember { mutableStateOf("") }
    var customLabel by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "DYNAMIC AGENTIC TOOL & MATH SYNTHESIZER",
            color = NeonEmerald,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CyberCardSurface,
            border = BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = { Text("Tool / Formula Name (e.g. KINEMATIC_THRUST)", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonEmerald,
                        unfocusedBorderColor = CyberCardBorder
                    ),
                    singleLine = true
                )
                OutlinedTextField(
                    value = customExpr,
                    onValueChange = { customExpr = it },
                    placeholder = { Text("Expression (e.g. sqrt(144) or SHA256(omega))", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonEmerald,
                        unfocusedBorderColor = CyberCardBorder
                    ),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (customExpr.isNotBlank()) {
                            toolEngine.evaluateExpression(customLabel, customExpr)
                            customExpr = ""
                            customLabel = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, NeonEmerald),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                ) {
                    Text(
                        text = "SYNTHESIZE & COMPUTE NOW",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Text(
            text = "RECENT SYNTHESIZED RESULTS",
            color = CyberTextSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        results.forEach { res ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, if (res.status == "SUCCESS") NeonEmerald.copy(alpha = 0.4f) else NeonAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = res.toolName, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(text = "${res.executionTimeMs}ms", color = CyberTextMuted, fontSize = 8.sp)
                    }
                    Text(text = "Expr: ${res.expression}", color = CyberTextSecondary, fontSize = 9.sp)
                    Text(text = "Output: ${res.output}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
