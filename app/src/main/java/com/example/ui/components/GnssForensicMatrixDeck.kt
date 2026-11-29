package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.satellite.ForensicThreatClass
import com.example.system.satellite.GnssForensicMatrixEngine
import com.example.system.satellite.GnssSiliconSV
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import java.util.Locale

@Composable
fun GnssForensicMatrixDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val forensicState by GnssForensicMatrixEngine.forensicState.collectAsState()
    val trackedSvs by GnssForensicMatrixEngine.trackedSiliconSvs.collectAsState()
    val auditLogs by GnssForensicMatrixEngine.auditLogs.collectAsState()
    val agcHistory by GnssForensicMatrixEngine.recentAgcHistory.collectAsState()

    var selectedFilterConstellation by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        GnssForensicMatrixEngine.initialize(context)
    }

    val isUnderThreat = forensicState.threatClass != ForensicThreatClass.NOMINAL_SECURE
    val statusColor = when (forensicState.threatClass) {
        ForensicThreatClass.NOMINAL_SECURE -> NeonEmerald
        ForensicThreatClass.MULTIPATH_ANOMALY -> NeonAmber
        ForensicThreatClass.RF_JAMMING_ATTACK -> NeonCoral
        ForensicThreatClass.SYNTHETIC_SPOOF_INJECTION -> NeonCoral
        ForensicThreatClass.MEACONING_REBROADCAST -> Color(0xFFDC2626)
        ForensicThreatClass.IONOSPHERIC_SCINTILLATION -> NeonPurple
    }

    val infiniteTransition = rememberInfiniteTransition(label = "strobe_pulse")
    val threatPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "threat_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gnss_forensic_matrix_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. MASTER DEFENSE & THREAT SCORE HEADER BANNER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isUnderThreat) Color(0xFF26050A) else CyberDarkSurface,
            border = BorderStroke(1.5.dp, if (isUnderThreat) statusColor.copy(alpha = threatPulse) else CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (isUnderThreat) statusColor.copy(alpha = threatPulse) else statusColor)
                        )
                        Text(
                            text = "FORENSIC MATRIX: ${forensicState.threatClass.label}",
                            color = statusColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = statusColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, statusColor)
                    ) {
                        Text(
                            text = "SCORE: ${String.format(Locale.US, "%.1f", forensicState.overallThreatScore)}%",
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Probability Progress Indicators
                LinearProgressIndicator(
                    progress = { (forensicState.overallThreatScore / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = statusColor,
                    trackColor = Color(0xFF1E293B)
                )

                Text(
                    text = forensicState.detectedAnomalyReason,
                    color = CyberTextPrimary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 14.sp
                )

                if (isUnderThreat) {
                    Text(
                        text = "ACTION: ${forensicState.recommendedCountermeasure}",
                        color = NeonAmber,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 2. RAW HARDWARE SILICON RF FRONT-END METRICS DECK
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🛰️ SILICON RF FRONT-END TELEMETRY",
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Text(
                        text = if (forensicState.isRealHardwareSiliconActive) "LIVE HARDWARE" else "SYNCHRONIZED BASELINE",
                        color = if (forensicState.isRealHardwareSiliconActive) NeonEmerald else NeonAmber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // AGC Level Oscilloscope View
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("AUTOMATIC GAIN CONTROL (AGC):", color = CyberTextSecondary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(Locale.US, "%.1f", forensicState.agcLevelDb)} dB",
                                color = if (forensicState.agcLevelDb < -10f) NeonCoral else NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Dynamic Canvas Mini Waveform of AGC History
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val width = size.width
                                val height = size.height
                                val points = agcHistory

                                // Baseline center line (-12 dB warning threshold)
                                val threshY = height * 0.6f
                                drawLine(
                                    color = NeonCoral.copy(alpha = 0.4f),
                                    start = Offset(0f, threshY),
                                    end = Offset(width, threshY),
                                    strokeWidth = 1.dp.toPx()
                                )

                                if (points.size > 1) {
                                    val dx = width / (points.size - 1)
                                    val path = Path()
                                    points.forEachIndexed { i, agc ->
                                        // map 0 dB to 0.1f height, -30 dB to 0.95f height
                                        val normY = ((-agc) / 30f).coerceIn(0.05f, 0.95f) * height
                                        val x = i * dx
                                        if (i == 0) path.moveTo(x, normY) else path.lineTo(x, normY)
                                    }
                                    drawPath(
                                        path = path,
                                        color = if (forensicState.agcLevelDb < -10f) NeonCoral else NeonEmerald,
                                        style = Stroke(2.dp.toPx())
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0 dB (Nominal)", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text("-12 dB Threshold", color = NeonCoral.copy(alpha = 0.8f), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text("-30 dB (Saturation)", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                // 3 Key Silicon Vector Indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricVectorTile(
                        title = "C/N0 UNIFORMITY",
                        value = "σ ${String.format(Locale.US, "%.2f", forensicState.cn0StandardDeviation)}",
                        subtitle = if (forensicState.cn0StandardDeviation < 1.1f) "SYNTHETIC SPIKE" else "NATURAL ATTEN.",
                        color = if (forensicState.cn0StandardDeviation < 1.1f) NeonCoral else NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )

                    MetricVectorTile(
                        title = "DOPPLER/IMU",
                        value = "${String.format(Locale.US, "%.2f", forensicState.dopplerKinematicCorrelation)} r",
                        subtitle = if (forensicState.dopplerKinematicCorrelation < 0.2f) "MEACON DIVERG." else "KINEMATIC OK",
                        color = if (forensicState.dopplerKinematicCorrelation < 0.2f) NeonCoral else NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )

                    MetricVectorTile(
                        title = "L1/L5 COHERENCE",
                        value = if (forensicState.dualBandL1L5Verified) "DUAL-BAND" else "L1 ONLY",
                        subtitle = if (forensicState.galileoOsNmaVerified) "OS-NMA AUTH" else "CIVILIAN",
                        color = if (forensicState.dualBandL1L5Verified) NeonCyan else NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. TACTICAL CARRIER-TO-NOISE (C/N0) SPECTROGRAM
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📶 CARRIER-TO-NOISE SPECTROGRAM",
                        color = NeonEmerald,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Text(
                        text = "${trackedSvs.size} SVs Tracked",
                        color = CyberTextSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Constellation Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val constellations = listOf("ALL", "GPS", "GALILEO", "BEIDOU", "GLONASS", "NAVIC")
                    items(constellations) { constName ->
                        val isSelected = selectedFilterConstellation == constName
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { selectedFilterConstellation = constName },
                            color = if (isSelected) NeonEmerald.copy(alpha = 0.25f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSelected) NeonEmerald else CyberCardBorder)
                        ) {
                            Text(
                                text = constName,
                                color = if (isSelected) NeonEmerald else CyberTextSecondary,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Satellite Silicon Channels List
                val filteredSvs = if (selectedFilterConstellation == "ALL") {
                    trackedSvs
                } else {
                    trackedSvs.filter { it.constellation.equals(selectedFilterConstellation, ignoreCase = true) }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredSvs.take(8).forEach { sv ->
                        SiliconChannelRow(sv = sv)
                    }
                }
            }
        }

        // 4. ELECTRONIC WARFARE (EW) ATTACK SIMULATOR & DEFENSE CONTROLS
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, if (forensicState.activeShieldEngaged) NeonEmerald else CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚡ EW INJECTION & DEFENSIVE COUNTERMEASURES",
                        color = NeonAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    if (forensicState.simulatedAttackMode != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonCoral.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonCoral)
                        ) {
                            Text(
                                text = "TEST DRILL ACTIVE",
                                color = NeonCoral,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Execute controlled electronic warfare attack drills to verify autonomous silicon anti-spoofing and AGC defense loops.",
                    color = CyberTextSecondary,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                // Attack Injections Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EwActionButton(
                        label = "RF JAMMER",
                        icon = Icons.Default.CrisisAlert,
                        accentColor = NeonCoral,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            GnssForensicMatrixEngine.simulateRfJammingAttack()
                            Toast.makeText(context, "Executing RF Jammer injection (AGC -24 dB)", Toast.LENGTH_SHORT).show()
                        }
                    )

                    EwActionButton(
                        label = "SDR SPOOFER",
                        icon = Icons.Default.Warning,
                        accentColor = NeonCoral,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            GnssForensicMatrixEngine.simulateSyntheticSpooferAttack()
                            Toast.makeText(context, "Injecting uniform C/N0 spoofer profile", Toast.LENGTH_SHORT).show()
                        }
                    )

                    EwActionButton(
                        label = "MEACONING",
                        icon = Icons.Default.Speed,
                        accentColor = Color(0xFFDC2626),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            GnssForensicMatrixEngine.simulateMeaconingAttack()
                            Toast.makeText(context, "Injecting kinematic Doppler meaconing delay", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                // Defensive Countermeasure Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            if (forensicState.activeShieldEngaged) {
                                GnssForensicMatrixEngine.disengageKalmanShield()
                                Toast.makeText(context, "Kalman Inertial Shield Disengaged", Toast.LENGTH_SHORT).show()
                            } else {
                                GnssForensicMatrixEngine.engageKalmanAntiSpoofShield()
                                Toast.makeText(context, "Kalman Multi-Carrier Shield Engaged", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (forensicState.activeShieldEngaged) NeonEmerald else NeonCyan.copy(alpha = 0.2f),
                            contentColor = if (forensicState.activeShieldEngaged) Color.Black else NeonCyan
                        ),
                        border = BorderStroke(1.dp, if (forensicState.activeShieldEngaged) NeonEmerald else NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (forensicState.activeShieldEngaged) "SHIELD ACTIVE" else "ENGAGE KALMAN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            GnssForensicMatrixEngine.resetToLiveSilicon()
                            Toast.makeText(context, "Restored live silicon monitoring", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberBlack,
                            contentColor = CyberTextPrimary
                        ),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "LIVE RESET",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 5. FORENSIC AUDIT LOG & EXPORT STREAM
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📜 FORENSIC EVENT AUDIT STREAM",
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            val report = GnssForensicMatrixEngine.exportForensicReport()
                            clipboard.setText(AnnotatedString(report))
                            Toast.makeText(context, "Forensic audit report copied to clipboard", Toast.LENGTH_LONG).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.15f),
                            contentColor = NeonCyan
                        ),
                        border = BorderStroke(1.dp, NeonCyan),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Export Report", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("EXPORT REPORT", fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    if (auditLogs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No forensic events logged...", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            auditLogs.take(20).forEach { log ->
                                val logColor = when (log.severity) {
                                    "CRITICAL" -> NeonCoral
                                    "WARN" -> NeonAmber
                                    "SHIELD" -> NeonEmerald
                                    else -> NeonCyan
                                }
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "[${log.timestamp}] ${log.eventTitle}",
                                            color = logColor,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = log.severity,
                                            color = logColor,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        text = log.details,
                                        color = CyberTextSecondary,
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 11.sp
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
private fun MetricVectorTile(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = CyberBlack,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(subtitle, color = color.copy(alpha = 0.8f), fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun SiliconChannelRow(sv: GnssSiliconSV) {
    val constColor = when (sv.constellation) {
        "GPS" -> NeonEmerald
        "GALILEO" -> NeonCyan
        "BEIDOU" -> NeonCoral
        "GLONASS" -> NeonAmber
        "NAVIC" -> NeonPurple
        else -> NeonEmerald
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = CyberBlack,
        border = BorderStroke(0.8.dp, if (sv.isSpoofSuspect) NeonCoral.copy(alpha = 0.6f) else CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(constColor)
                )
                Text(
                    text = "${sv.constellation} #${sv.svid}",
                    color = CyberTextPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = sv.carrierBand,
                    color = NeonAmber,
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // C/N0 Bar Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (sv.cn0DbHz / 55f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .width(70.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.5.dp)),
                    color = constColor,
                    trackColor = Color(0xFF1E293B)
                )

                Text(
                    text = "${String.format(Locale.US, "%.1f", sv.cn0DbHz)} dB-Hz",
                    color = if (sv.cn0DbHz > 40f) NeonEmerald else CyberTextSecondary,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = if (sv.usedInFix) "FIX" else "TRK",
                    color = if (sv.usedInFix) NeonCyan else CyberTextSecondary,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun EwActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor.copy(alpha = 0.12f),
            contentColor = accentColor
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.height(48.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}
