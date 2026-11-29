package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InshakeViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

data class AnomalousSignal(
    val id: String,
    val designation: String,
    val frequencyMhz: Double,
    val azimuthDeg: Float,
    val normalizedDistance: Float, // 0.1 to 0.95 (distance from center)
    val snrDb: Double,
    val dopplerShiftKhz: Double,
    val signalType: AnomalySignalType,
    val classification: String,
    val originDescription: String,
    val isTrackingLocked: Boolean = false,
    val timestamp: String = ""
)

enum class AnomalySignalType(val label: String, val color: Color) {
    HYDROGEN_RESONANCE("1420 MHz H-Line Echo", NeonEmerald),
    FAST_RADIO_BURST("Extragalactic FRB Pulse", NeonPurple),
    KINEMATIC_DOPPLER("Non-Ballistic Velocity", NeonCoral),
    TERAHERTZ_TRANSIENT("Coherent THz Emission", NeonCyan),
    UNREGISTERED_EPHEMERIS("Uncatalogued Transponder", NeonAmber)
}

@Composable
fun HolographicAnomalyRadarView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    // Sweep speed control
    var sweepDurationMs by remember { mutableStateOf(3500) }
    var isSweepActive by remember { mutableStateOf(true) }
    var selectedBandFilter by remember { mutableStateOf(0) } // 0: All Bands, 1: 1.42GHz SETI, 2: Microwave (2-8GHz), 3: Terahertz
    var sensitivityGain by remember { mutableStateOf(0.85f) }
    var selectedSignal by remember { mutableStateOf<AnomalousSignal?>(null) }
    var audioChirpEnabled by remember { mutableStateOf(false) }

    // Signals state
    val initialSignals = remember {
        listOf(
            AnomalousSignal(
                id = "SIG-WOW-77",
                designation = "H-LINE NARROWBAND EMISSION (WOW! ECHO)",
                frequencyMhz = 1420.4057,
                azimuthDeg = 48.5f,
                normalizedDistance = 0.68f,
                snrDb = 38.4,
                dopplerShiftKhz = 0.12,
                signalType = AnomalySignalType.HYDROGEN_RESONANCE,
                classification = "SETI Class-1 Hydrogen Window Coherence",
                originDescription = "Right Ascension: 19h 25m, Declination: -27° 15'. Continuous narrow-band peak with zero terrestrial harmonics.",
                timestamp = "02:14:09 UTC"
            ),
            AnomalousSignal(
                id = "SIG-FRB-121102",
                designation = "FRB COSMIC DISPERSION BURST",
                frequencyMhz = 1280.0,
                azimuthDeg = 142.0f,
                normalizedDistance = 0.82f,
                snrDb = 29.1,
                dopplerShiftKhz = -1.45,
                signalType = AnomalySignalType.FAST_RADIO_BURST,
                classification = "Dispersion Measure: 540 pc/cm³ (Extragalactic)",
                originDescription = "High-energy millisecond radio pulse with quadratic frequency dispersion characteristic of deep cosmological transit.",
                timestamp = "02:19:44 UTC"
            ),
            AnomalousSignal(
                id = "SIG-DOPPLER-X4",
                designation = "ANOMALOUS KINEMATIC DOPPLER VECTOR",
                frequencyMhz = 5840.25,
                azimuthDeg = 285.0f,
                normalizedDistance = 0.38f,
                snrDb = 44.8,
                dopplerShiftKhz = 88.60,
                signalType = AnomalySignalType.KINEMATIC_DOPPLER,
                classification = "Instantaneous Mach 24.2 Doppler Shift",
                originDescription = "Unusual rate of angular shift: 120°/s with instantaneous deceleration vector and zero sonic atmospheric friction.",
                timestamp = "02:28:11 UTC"
            ),
            AnomalousSignal(
                id = "SIG-THZ-PULSAR",
                designation = "SUB-MM TERAHERTZ COHERENT TRANSIENT",
                frequencyMhz = 342000.0, // 342 GHz
                azimuthDeg = 210.0f,
                normalizedDistance = 0.52f,
                snrDb = 22.5,
                dopplerShiftKhz = 0.0,
                signalType = AnomalySignalType.TERAHERTZ_TRANSIENT,
                classification = "Coherent 0.342 THz Optical-RF Bridge",
                originDescription = "High-frequency sub-millimeter pulse wave passing through atmosphere without expected water-vapor absorption.",
                timestamp = "02:31:05 UTC"
            ),
            AnomalousSignal(
                id = "SIG-UNID-NORAD",
                designation = "DARK ORBITAL TRANSPONDER (UNID-09)",
                frequencyMhz = 2215.50,
                azimuthDeg = 330.0f,
                normalizedDistance = 0.74f,
                snrDb = 33.2,
                dopplerShiftKhz = -12.4,
                signalType = AnomalySignalType.UNREGISTERED_EPHEMERIS,
                classification = "Non-Keplerian Retrograde Orbital Vector",
                originDescription = "Transponder broadcasting encrypted 4-carrier phase-shift beacon. No matching NORAD TLE catalog entry found.",
                timestamp = "02:35:19 UTC"
            )
        )
    }

    var signalList by remember { mutableStateOf(initialSignals) }

    // Filter signals by band
    val filteredSignals = remember(signalList, selectedBandFilter) {
        when (selectedBandFilter) {
            1 -> signalList.filter { it.signalType == AnomalySignalType.HYDROGEN_RESONANCE }
            2 -> signalList.filter { it.frequencyMhz in 1000.0..10000.0 && it.signalType != AnomalySignalType.HYDROGEN_RESONANCE }
            3 -> signalList.filter { it.signalType == AnomalySignalType.TERAHERTZ_TRANSIENT }
            else -> signalList
        }
    }

    // Set default selection
    LaunchedEffect(Unit) {
        if (selectedSignal == null && initialSignals.isNotEmpty()) {
            selectedSignal = initialSignals.first()
        }
    }

    // Sweep Infinite Animation
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweepTransition")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = sweepDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RadarSweepAngle"
    )

    // Pulse Ring Animation for detected blips
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RadarPulseProgress"
    )

    // Periodic sound / haptic chirp when sweep passes blip
    LaunchedEffect(sweepAngle) {
        if (audioChirpEnabled && isSweepActive) {
            for (sig in filteredSignals) {
                val diff = abs(sweepAngle - sig.azimuthDeg)
                if (diff < 3.0f) {
                    viewModel.phoneController.hapticTick()
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonCyan.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "HOLOGRAPHIC ANOMALY RADAR",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Deep-Sky & Non-Terrestrial Signal Spectrogram",
                                fontSize = 9.5.sp,
                                color = CyberTextMuted
                            )
                        }
                    }

                    NeonBadge(
                        text = "AZIMUTH: ${String.format("%03d", sweepAngle.toInt())}°",
                        color = NeonEmerald
                    )
                }
            }
        }

        // Radar Canvas Box
        item {
            CyberCard(borderColor = NeonCyan) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Canvas View
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(Color(0xFF040B14))
                            .pointerInput(filteredSignals) {
                                detectTapGestures { tapOffset ->
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val radius = size.width / 2f

                                    // Find tapped blip
                                    for (sig in filteredSignals) {
                                        val angleRad = Math.toRadians((sig.azimuthDeg - 90.0))
                                        val blipDist = sig.normalizedDistance * radius
                                        val bx = centerX + (blipDist * cos(angleRad)).toFloat()
                                        val by = centerY + (blipDist * sin(angleRad)).toFloat()

                                        val distFromTap = hypot(tapOffset.x - bx, tapOffset.y - by)
                                        if (distFromTap < 35.dp.toPx()) {
                                            selectedSignal = sig
                                            viewModel.phoneController.hapticTick()
                                            break
                                        }
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val radius = size.width / 2f

                            // 1. Draw Background Grid & Concentric Range Rings
                            drawRadarGridAndRings(centerX, centerY, radius)

                            // 2. Draw Degree Markers (0, 90, 180, 270)
                            drawCompassMarkers(centerX, centerY, radius)

                            // 3. Draw Rotating Holographic Sweep Beam & Phosphor Trail
                            if (isSweepActive) {
                                drawHolographicSweepBeam(
                                    centerX = centerX,
                                    centerY = centerY,
                                    radius = radius,
                                    sweepAngleDeg = sweepAngle
                                )
                            }

                            // 4. Draw Detected Anomalous Signal Blips
                            for (sig in filteredSignals) {
                                val isSelected = selectedSignal?.id == sig.id
                                val angleRad = Math.toRadians((sig.azimuthDeg - 90.0))
                                val blipDist = sig.normalizedDistance * radius
                                val bx = centerX + (blipDist * cos(angleRad)).toFloat()
                                val by = centerY + (blipDist * sin(angleRad)).toFloat()

                                val sweepDiff = (sweepAngle - sig.azimuthDeg + 360f) % 360f
                                val isRecentlySwept = sweepDiff in 0f..45f

                                drawSignalBlip(
                                    bx = bx,
                                    by = by,
                                    signal = sig,
                                    isSelected = isSelected,
                                    isRecentlySwept = isRecentlySwept,
                                    pulseProgress = pulseProgress
                                )
                            }

                            // 5. Draw Central Holographic Reticle Hub
                            drawCentralHub(centerX, centerY)
                        }
                    }

                    // Quick Telemetry Strip underneath Radar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(6.dp).background(NeonEmerald, CircleShape))
                            Text(
                                text = "TRACKING ${filteredSignals.size} ANOMALOUS SPIKES",
                                fontSize = 9.5.sp,
                                color = NeonEmerald,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Text(
                            text = "TAP BLIP TO LOCK TARGET",
                            fontSize = 9.sp,
                            color = CyberTextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Filter / Band Selection Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val bands = listOf(
                    "🌌 Full Spectrum",
                    "💫 1.42 GHz H-Line",
                    "📡 Microwave (2-8GHz)",
                    "⚡ Terahertz (THz)"
                )
                bands.forEachIndexed { idx, label ->
                    val isSel = selectedBandFilter == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                selectedBandFilter = idx
                                viewModel.phoneController.hapticTick()
                            },
                        color = if (isSel) NeonCyan.copy(alpha = 0.22f) else CyberDarkSurface,
                        border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                    ) {
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) NeonCyan else CyberTextSecondary,
                            textAlign = TextAlign.Center,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Detailed Inspector Card for Selected Anomalous Signal
        if (selectedSignal != null) {
            val sig = selectedSignal!!
            item {
                CyberCard(borderColor = sig.signalType.color) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = sig.id,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = sig.signalType.color,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = sig.designation,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberTextPrimary
                                )
                            }

                            NeonBadge(
                                text = "LOCKED [${sig.timestamp}]",
                                color = sig.signalType.color
                            )
                        }

                        Divider(color = CyberCardBorder, thickness = 0.5.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SignalParamCol("CARRIER FREQ", "${sig.frequencyMhz} MHz", NeonCyan)
                            SignalParamCol("AZIMUTH", "${sig.azimuthDeg}°", NeonEmerald)
                            SignalParamCol("SNR LEVEL", "+${sig.snrDb} dB", NeonAmber)
                            SignalParamCol("DOPPLER DRIFT", "${sig.dopplerShiftKhz} kHz", if (abs(sig.dopplerShiftKhz) > 10) NeonCoral else NeonPurple)
                        }

                        Divider(color = CyberCardBorder, thickness = 0.5.dp)

                        Text(
                            text = "CLASSIFICATION: ${sig.classification}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = sig.signalType.color,
                            fontFamily = FontFamily.Monospace
                        )

                        Text(
                            text = sig.originDescription,
                            fontSize = 9.5.sp,
                            color = CyberTextMuted,
                            lineHeight = 13.sp
                        )

                        // Action Bar for Target
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.phoneController.hapticTick()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = sig.signalType.color.copy(alpha = 0.2f)),
                                border = BorderStroke(1.dp, sig.signalType.color),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = sig.signalType.color, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Analyze FFT Harmonics",
                                    color = sig.signalType.color,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.phoneController.hapticTick()
                                    viewModel.setHackerDeckSubTab(12) // Switch to SDR Spectrogram
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                border = BorderStroke(1.dp, CyberCardBorder),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Radio, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Send to SDR Radio",
                                    color = NeonCyan,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // Radar Controls Card (Sweep Speed, Chirp Sound, Synthetic Injector)
        item {
            CyberCard(borderColor = NeonAmber) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "RADAR KERNEL & SCANNER CONTROLS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonAmber,
                        fontFamily = FontFamily.Monospace
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SWEEP SPEED", fontSize = 10.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                Pair("Fast (1.8s)", 1800),
                                Pair("Standard (3.5s)", 3500),
                                Pair("Deep (6.0s)", 6000)
                            ).forEach { (label, duration) ->
                                val isSel = sweepDurationMs == duration
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isSel) NeonAmber.copy(alpha = 0.25f) else CyberDarkSurface,
                                    border = BorderStroke(0.5.dp, if (isSel) NeonAmber else CyberCardBorder),
                                    modifier = Modifier.clickable {
                                        sweepDurationMs = duration
                                        viewModel.phoneController.hapticTick()
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 8.5.sp,
                                        color = if (isSel) NeonAmber else CyberTextMuted,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Audio Chirp / Haptic Feedback Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("HAPTIC SIGNAL INTERCEPT CHIRP", fontSize = 10.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace)
                        Switch(
                            checked = audioChirpEnabled,
                            onCheckedChange = {
                                audioChirpEnabled = it
                                viewModel.phoneController.hapticTick()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonCyan,
                                checkedTrackColor = NeonCyan.copy(alpha = 0.4f)
                            )
                        )
                    }

                    // Sweep Freeze/Resume
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                isSweepActive = !isSweepActive
                                viewModel.phoneController.hapticTick()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isSweepActive) CyberDarkSurface else NeonEmerald),
                            border = BorderStroke(1.dp, if (isSweepActive) CyberCardBorder else NeonEmerald),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isSweepActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (isSweepActive) NeonCyan else CyberBlack,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isSweepActive) "Freeze Sweep" else "Resume Sweep",
                                color = if (isSweepActive) NeonCyan else CyberBlack,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.phoneController.hapticTick()
                                val randomAzimuth = (10..350).random().toFloat()
                                val randomDist = (0.25f + (Math.random() * 0.65f)).toFloat()
                                val randomFreq = (1000.0 + (Math.random() * 9000.0)).let { Math.round(it * 100) / 100.0 }
                                val newSig = AnomalousSignal(
                                    id = "SIG-SPK-${(100..999).random()}",
                                    designation = "UNKNOWN RF SPIKE (AUTO-CAPTURED)",
                                    frequencyMhz = randomFreq,
                                    azimuthDeg = randomAzimuth,
                                    normalizedDistance = randomDist,
                                    snrDb = (15.0 + (Math.random() * 30.0)).let { Math.round(it * 10) / 10.0 },
                                    dopplerShiftKhz = (-20.0 + (Math.random() * 40.0)).let { Math.round(it * 10) / 10.0 },
                                    signalType = AnomalySignalType.values().random(),
                                    classification = "High-SNR Deep Radar Return",
                                    originDescription = "Real-time spectrum spike intercepted during continuous holographic sweep.",
                                    timestamp = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).format(Date())
                                )
                                signalList = listOf(newSig) + signalList
                                selectedSignal = newSig
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple.copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, NeonPurple),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.AddLocation, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Inject Test Spike",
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

// =========================================================================
// CANVAS RADAR DRAWING FUNCTIONS
// =========================================================================

private fun DrawScope.drawRadarGridAndRings(centerX: Float, centerY: Float, radius: Float) {
    val ringCount = 4
    val ringColor = Color(0xFF0D3B52)

    // Range rings
    for (i in 1..ringCount) {
        val r = (radius * (i.toFloat() / ringCount))
        drawCircle(
            color = ringColor,
            radius = r,
            center = Offset(centerX, centerY),
            style = Stroke(
                width = 1.dp.toPx(),
                pathEffect = if (i < ringCount) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
            )
        )
    }

    // Crosshairs
    drawLine(
        color = ringColor,
        start = Offset(centerX - radius, centerY),
        end = Offset(centerX + radius, centerY),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = ringColor,
        start = Offset(centerX, centerY - radius),
        end = Offset(centerX, centerY + radius),
        strokeWidth = 1.dp.toPx()
    )

    // 45 degree diagonals
    val diag = radius * 0.7071f
    drawLine(
        color = ringColor.copy(alpha = 0.5f),
        start = Offset(centerX - diag, centerY - diag),
        end = Offset(centerX + diag, centerY + diag),
        strokeWidth = 0.8.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
    )
    drawLine(
        color = ringColor.copy(alpha = 0.5f),
        start = Offset(centerX + diag, centerY - diag),
        end = Offset(centerX - diag, centerY + diag),
        strokeWidth = 0.8.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
    )
}

private fun DrawScope.drawCompassMarkers(centerX: Float, centerY: Float, radius: Float) {
    val tickColor = NeonCyan.copy(alpha = 0.6f)
    for (deg in 0 until 360 step 15) {
        val rad = Math.toRadians((deg - 90.0))
        val isMajor = deg % 90 == 0
        val tickLength = if (isMajor) 10.dp.toPx() else 5.dp.toPx()

        val startX = centerX + ((radius - tickLength) * cos(rad)).toFloat()
        val startY = centerY + ((radius - tickLength) * sin(rad)).toFloat()
        val endX = centerX + (radius * cos(rad)).toFloat()
        val endY = centerY + (radius * sin(rad)).toFloat()

        drawLine(
            color = if (isMajor) NeonCyan else tickColor,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
        )
    }
}

private fun DrawScope.drawHolographicSweepBeam(
    centerX: Float,
    centerY: Float,
    radius: Float,
    sweepAngleDeg: Float
) {
    // 1. Draw Phosphor Trail Arc
    val trailDegrees = 50f
    val path = Path().apply {
        moveTo(centerX, centerY)
        for (a in 0..trailDegrees.toInt() step 2) {
            val currentDeg = sweepAngleDeg - trailDegrees + a
            val rad = Math.toRadians((currentDeg - 90.0))
            val px = centerX + (radius * cos(rad)).toFloat()
            val py = centerY + (radius * sin(rad)).toFloat()
            lineTo(px, py)
        }
        close()
    }

    drawPath(
        path = path,
        brush = Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                NeonCyan.copy(alpha = 0.05f),
                NeonEmerald.copy(alpha = 0.25f),
                NeonCyan.copy(alpha = 0.45f)
            ),
            center = Offset(centerX, centerY)
        )
    )

    // 2. Main High-Brightness Sweep Line
    val rad = Math.toRadians((sweepAngleDeg - 90.0))
    val endX = centerX + (radius * cos(rad)).toFloat()
    val endY = centerY + (radius * sin(rad)).toFloat()

    drawLine(
        color = NeonCyan,
        start = Offset(centerX, centerY),
        end = Offset(endX, endY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Outer edge glow dot on sweep tip
    drawCircle(
        color = NeonEmerald,
        radius = 3.5.dp.toPx(),
        center = Offset(endX, endY)
    )
}

private fun DrawScope.drawSignalBlip(
    bx: Float,
    by: Float,
    signal: AnomalousSignal,
    isSelected: Boolean,
    isRecentlySwept: Boolean,
    pulseProgress: Float
) {
    val color = signal.signalType.color

    // Outer pulsing wave
    if (isRecentlySwept || isSelected) {
        val pulseRadius = 14.dp.toPx() * (1f + pulseProgress * 0.8f)
        val pulseAlpha = (1f - pulseProgress).coerceIn(0f, 1f)
        drawCircle(
            color = color.copy(alpha = pulseAlpha * 0.7f),
            radius = pulseRadius,
            center = Offset(bx, by),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    // Selected Target Acquisition Brackets
    if (isSelected) {
        val bracketSize = 12.dp.toPx()
        val bracketColor = NeonCyan

        // Top-left
        drawLine(bracketColor, Offset(bx - bracketSize, by - bracketSize), Offset(bx - bracketSize + 6f, by - bracketSize), 2.dp.toPx())
        drawLine(bracketColor, Offset(bx - bracketSize, by - bracketSize), Offset(bx - bracketSize, by - bracketSize + 6f), 2.dp.toPx())

        // Top-right
        drawLine(bracketColor, Offset(bx + bracketSize, by - bracketSize), Offset(bx + bracketSize - 6f, by - bracketSize), 2.dp.toPx())
        drawLine(bracketColor, Offset(bx + bracketSize, by - bracketSize), Offset(bx + bracketSize, by - bracketSize + 6f), 2.dp.toPx())

        // Bottom-left
        drawLine(bracketColor, Offset(bx - bracketSize, by + bracketSize), Offset(bx - bracketSize + 6f, by + bracketSize), 2.dp.toPx())
        drawLine(bracketColor, Offset(bx - bracketSize, by + bracketSize), Offset(bx - bracketSize, by + bracketSize - 6f), 2.dp.toPx())

        // Bottom-right
        drawLine(bracketColor, Offset(bx + bracketSize, by + bracketSize), Offset(bx + bracketSize - 6f, by + bracketSize), 2.dp.toPx())
        drawLine(bracketColor, Offset(bx + bracketSize, by + bracketSize), Offset(bx + bracketSize, by + bracketSize - 6f), 2.dp.toPx())
    }

    // Core Glowing Blip Dot
    drawCircle(
        color = if (isRecentlySwept) Color.White else color,
        radius = if (isSelected) 5.dp.toPx() else 4.dp.toPx(),
        center = Offset(bx, by)
    )
}

private fun DrawScope.drawCentralHub(centerX: Float, centerY: Float) {
    drawCircle(
        color = NeonCyan,
        radius = 4.dp.toPx(),
        center = Offset(centerX, centerY)
    )
    drawCircle(
        color = NeonCyan.copy(alpha = 0.4f),
        radius = 8.dp.toPx(),
        center = Offset(centerX, centerY),
        style = Stroke(width = 1.dp.toPx())
    )
}

@Composable
private fun SignalParamCol(title: String, value: String, color: Color) {
    Column {
        Text(text = title, fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Monospace)
    }
}
