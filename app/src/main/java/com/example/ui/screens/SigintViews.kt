package com.example.ui.screens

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun LiveRfSpectrumAnalyzerView(
    selectedBand: RfBandType,
    peaks: List<RfSignalPeak>,
    isScanning: Boolean,
    onSelectBand: (RfBandType) -> Unit,
    onTriggerScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var waterfallOffset by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(120)
            waterfallOffset = (waterfallOffset + 1) % 20
        }
    }

    CyberCard(borderColor = NeonCyan, glowColor = NeonCyan.copy(alpha = 0.08f), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(imageVector = Icons.Default.CellTower, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Text("LIVE RF SPECTRUM ANALYZER & WATERFALL", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                IconButton(
                    onClick = onTriggerScan,
                    modifier = Modifier.size(28.dp).testTag("rf_refresh_sweep_button")
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = "Live frequency waterfall capturing Bluetooth Low Energy, Wi-Fi beacons, and Cellular telemetry using high-speed sampling.",
                color = CyberTextSecondary,
                fontSize = 11.sp
            )

            // RF Band Selector Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(RfBandType.values()) { band ->
                    val isSelected = band == selectedBand
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectBand(band) }
                            .testTag("rf_band_chip_${band.name}"),
                        color = if (isSelected) NeonCyan.copy(alpha = 0.22f) else CyberDarkSurface,
                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                    ) {
                        Text(
                            text = band.label,
                            color = if (isSelected) NeonCyan else CyberTextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Frequency Range & Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("BAND RANGE: ${selectedBand.startFreqMhz} - ${selectedBand.endFreqMhz} MHz", color = NeonAmber, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text(selectedBand.description, color = CyberTextMuted, fontSize = 9.sp, maxLines = 1)
            }

            // Real-Time Oscilloscope Waveform Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(65.dp)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                    .background(CyberBlack)
            ) {
                val width = size.width
                val height = size.height
                val path = Path()
                path.moveTo(0f, height - 8f)

                val points = 64
                for (i in 0 until points) {
                    val x = (i / (points - 1).toFloat()) * width
                    val currentFreq = selectedBand.startFreqMhz + (i / (points - 1).toFloat()) * (selectedBand.endFreqMhz - selectedBand.startFreqMhz)
                    
                    // Check distance to peak frequencies
                    var signalAmp = 8f + (Random.nextFloat() * 8f)
                    peaks.forEach { peak ->
                        val freqDelta = kotlin.math.abs(currentFreq - peak.frequencyMhz)
                        val maxDelta = (selectedBand.endFreqMhz - selectedBand.startFreqMhz) * 0.08f
                        if (freqDelta < maxDelta) {
                            val factor = 1.0f - (freqDelta / maxDelta)
                            signalAmp += factor * (height - 18f)
                        }
                    }

                    val y = (height - signalAmp).coerceIn(4f, height - 4f)
                    path.lineTo(x, y)
                }
                path.lineTo(width, height - 8f)

                drawPath(
                    path = path,
                    color = NeonCyan.copy(alpha = 0.5f),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            // Visual Waterfall Canvas Grid
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                    .background(CyberBlack)
            ) {
                val cols = 32
                val rows = 12
                val cellW = size.width / cols
                val cellH = size.height / rows

                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val pseudoSeed = (c * 7 + r * 13 + waterfallOffset * 5) % 100
                        val amp = pseudoSeed / 100f

                        val color = when {
                            amp > 0.8f -> NeonCoral.copy(alpha = amp)
                            amp > 0.55f -> NeonAmber.copy(alpha = amp)
                            amp > 0.3f -> NeonCyan.copy(alpha = amp)
                            else -> NeonCyan.copy(alpha = amp * 0.35f)
                        }

                        drawRect(
                            color = color,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 1f, cellH + 1f)
                        )
                    }
                }
            }

            // Signal Peak Markers
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("DETECTED CARRIER PEAKS (${selectedBand.label}):", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                peaks.forEach { peak ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonEmerald))
                                Text(peak.label, color = CyberTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("${peak.frequencyMhz} MHz • ${peak.signalPowerDbm} dBm", color = NeonAmber, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BleBeaconMapperSpoofView(
    reports: List<BleBeaconSpoofReport>,
    isScanning: Boolean,
    onRescan: () -> Unit,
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
                    Icon(imageVector = Icons.Default.BluetoothSearching, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                    Text("BLE BEACON MAPPER & SPOOF DETECTOR", color = NeonAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                NeonBadge(
                    text = "${reports.count { it.isSpoofed }} SPOOF ALERTS",
                    color = if (reports.any { it.isSpoofed }) NeonCoral else NeonEmerald
                )
            }

            Text(
                text = "Scans surrounding Bluetooth Low Energy peripherals, calculates real-time RSSI distance metrics, and flags cloned AirTags or BLE packet flooders.",
                color = CyberTextSecondary,
                fontSize = 11.sp
            )

            // Radar Distance Rings Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberBlack)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = kotlin.math.min(size.width, size.height) * 0.44f

                    // 3 Concentric RSSI distance zones: <1m, 1-3m, >3m
                    val ringLabels = listOf(0.33f to "1m", 0.66f to "3m", 1.0f to "6m")
                    ringLabels.forEach { (fraction, _) ->
                        drawCircle(
                            color = NeonCyan.copy(alpha = 0.2f),
                            radius = maxRadius * fraction,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Axis lines
                    drawLine(color = NeonCyan.copy(alpha = 0.25f), start = Offset(center.x - maxRadius, center.y), end = Offset(center.x + maxRadius, center.y), strokeWidth = 1.dp.toPx())
                    drawLine(color = NeonCyan.copy(alpha = 0.25f), start = Offset(center.x, center.y - maxRadius), end = Offset(center.x, center.y + maxRadius), strokeWidth = 1.dp.toPx())

                    // Center scanner dot
                    drawCircle(color = NeonCyan, radius = 4.dp.toPx(), center = center)

                    // Plot beacons based on angle and calculated distance
                    reports.forEach { beacon ->
                        val distanceFraction = (beacon.calculatedDistanceM / 6.0f).coerceIn(0.15f, 0.95f)
                        val r = maxRadius * distanceFraction
                        val rad = Math.toRadians(beacon.radarAngleDeg.toDouble())
                        val bPos = Offset(
                            (center.x + r * cos(rad)).toFloat(),
                            (center.y + r * sin(rad)).toFloat()
                        )

                        val bColor = if (beacon.isSpoofed) NeonCoral else NeonEmerald

                        drawCircle(color = bColor.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = bPos)
                        drawCircle(color = bColor, radius = 5.dp.toPx(), center = bPos)
                    }
                }
            }

            // Beacon Reports List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                reports.forEach { beacon ->
                    val bColor = if (beacon.isSpoofed) NeonCoral else NeonEmerald
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ble_beacon_${beacon.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, if (beacon.isSpoofed) NeonCoral else CyberCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (beacon.isSpoofed) Icons.Default.Warning else Icons.Default.Bluetooth,
                                        contentDescription = null,
                                        tint = bColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(beacon.name, color = CyberTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                NeonBadge(if (beacon.isSpoofed) "SPOOFED / ROGUE" else "AUTHENTIC", color = bColor)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("MAC: ${beacon.macAddress} • ${beacon.beaconType}", color = CyberTextSecondary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                Text("RSSI: ${beacon.rssiDbm} dBm (~${beacon.calculatedDistanceM}m)", color = NeonAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }

                            if (beacon.isSpoofed && beacon.spoofIndicators.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NeonCoral.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                        .padding(6.dp)
                                ) {
                                    beacon.spoofIndicators.forEach { ind ->
                                        Text("⚠️ $ind", color = NeonCoral, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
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

@Composable
fun RogueApDetectorView(
    alerts: List<RogueApAlert>,
    isScanning: Boolean,
    onQuarantine: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    CyberCard(borderColor = NeonCoral, glowColor = NeonCoral.copy(alpha = 0.08f), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(imageVector = Icons.Default.Router, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(18.dp))
                    Text("ROGUE ACCESS POINT & EVIL TWIN DETECTOR", color = NeonCoral, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                NeonBadge(
                    text = "${alerts.count { it.isEvilTwin || it.isCaptivePortalTrap }} ROGUES DETECTED",
                    color = NeonCoral
                )
            }

            Text(
                text = "Automatically flags duplicate BSSIDs spoofing authorized network names, unencrypted rogue clones, and captive portals designed to harvest credentials.",
                color = CyberTextSecondary,
                fontSize = 11.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                alerts.forEach { ap ->
                    val isDangerous = ap.isEvilTwin || ap.isCaptivePortalTrap
                    val alertColor = if (isDangerous) NeonCoral else NeonEmerald

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rogue_ap_card_${ap.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, if (ap.isQuarantined) NeonAmber else alertColor)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (isDangerous) Icons.Default.Dangerous else Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = alertColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(ap.ssid, color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                if (ap.isQuarantined) {
                                    NeonBadge("QUARANTINED", color = NeonAmber)
                                } else if (ap.isEvilTwin) {
                                    NeonBadge("EVIL TWIN CLONE", color = NeonCoral)
                                } else if (ap.isCaptivePortalTrap) {
                                    NeonBadge("CAPTIVE TRAP", color = NeonAmber)
                                } else {
                                    NeonBadge("AUTHENTIC NODE", color = NeonEmerald)
                                }
                            }

                            Text("BSSID: ${ap.bssid} • Channel ${ap.channel} • RSSI: ${ap.signalDbm} dBm", color = CyberTextSecondary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            Text("Security: ${ap.securityType}", color = if (isDangerous) NeonCoral else NeonEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text(ap.alertDetails, color = CyberTextPrimary, fontSize = 10.sp)

                            if (isDangerous && !ap.isQuarantined) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Button(
                                    onClick = { onQuarantine(ap.bssid) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .testTag("quarantine_ap_button_${ap.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral.copy(alpha = 0.25f)),
                                    border = BorderStroke(1.dp, NeonCoral),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Block, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("QUARANTINE & BLOCK ACCESS POINT", color = NeonCoral, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
