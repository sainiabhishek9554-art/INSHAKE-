package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tsunami
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.SatelliteGpsAnomalyDetector
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

enum class WaterAlertSeverity(
    val label: String,
    val color: Color,
    val bgAlpha: Float,
    val description: String
) {
    NORMAL("NORMAL FLOW", NeonEmerald, 0.15f, "Water levels within safe operational seasonal banks."),
    ADVISORY("RIVER ADVISORY", NeonCyan, 0.20f, "Minor rise observed; baseline catchment filling."),
    ELEVATED_WATCH("FLOOD WATCH", NeonAmber, 0.25f, "Rising water approaching bankfull capacity."),
    WARNING("FLOOD WARNING", Color(0xFFFF9100), 0.30f, "Water overflow imminent across low-lying floodplains."),
    SEVERE_FLOOD("SEVERE FLOOD ALERT", NeonCoral, 0.35f, "Extensive inundation active; critical infrastructure endangered."),
    FLASH_EMERGENCY("FLASH FLOOD EMERGENCY", Color(0xFFFF1744), 0.40f, "Rapid torrential surge; catastrophic inundation underway.")
}

enum class WaterwayType(val iconEmoji: String, val title: String) {
    RIVER("🌊", "River Basin"),
    COASTAL("🏖️", "Coastal Tide / Surge"),
    TRIBUTARY("🏔️", "Mountain Runoff Creek"),
    RESERVOIR("🏗️", "Reservoir & Dam"),
    URBAN_CULVERT("🏙️", "City Storm Drainage")
}

data class WaterStationTelemetry(
    val id: String,
    val name: String,
    val type: WaterwayType,
    val distanceKm: Double,
    val currentStageMeters: Double,
    val baseStageMeters: Double,
    val floodStageMeters: Double,
    val dangerStageMeters: Double,
    val flowVelocityMs: Double,
    val dischargeM3s: Double,
    val surgeRateCmPerHour: Double,
    val capacityPercent: Int,
    val severity: WaterAlertSeverity,
    val forecast24hPeakHours: Int,
    val telemetryNotes: String,
    val hydrographPoints: List<Float>
)

/**
 * WaterLevelMonitor:
 * Component that uses live GPS location coupled with simulated real-time telemetry streaming
 * to track nearby river, coastal, mountain runoff, reservoir, and urban water levels.
 * Features dynamic color-coded alerts, animated wave fluid graphics, 24h hydrographs,
 * and emergency defense protocols for the Hacker Deck.
 */
@Composable
fun WaterLevelMonitor(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    onNavigateTo3dDeck: (() -> Unit)? = null
) {
    val liveGps by SatelliteGpsAnomalyDetector.liveTelemetry.collectAsState()
    val mapCenter by viewModel.mapCenter.collectAsState()

    val currentLat = if (liveGps.isRealHardwareFix && liveGps.latitude != 0.0) liveGps.latitude else mapCenter.lat
    val currentLon = if (liveGps.isRealHardwareFix && liveGps.longitude != 0.0) liveGps.longitude else mapCenter.lon

    var simScenarioIndex by remember { mutableIntStateOf(0) } // 0: Normal, 1: Storm Surge, 2: Flash Flood, 3: Dam Spillway Release
    var simTick by remember { mutableFloatStateOf(0f) }
    var selectedStationId by remember { mutableStateOf("STN-RIV-01") }
    var isSimulationRunning by remember { mutableStateOf(true) }

    // Simulated Real-Time Dynamic Streamer Loop
    LaunchedEffect(isSimulationRunning, simScenarioIndex) {
        while (isSimulationRunning) {
            delay(1200)
            simTick += 0.15f
        }
    }

    // Dynamic calculation of stations based on GPS location + SimTick + Scenario
    val stations = remember(currentLat, currentLon, simTick, simScenarioIndex) {
        generateLiveSimulatedWaterStations(currentLat, currentLon, simTick, simScenarioIndex)
    }

    val selectedStation = stations.find { it.id == selectedStationId } ?: stations.first()
    val maxSeverity = stations.maxByOrNull { it.severity.ordinal }?.severity ?: WaterAlertSeverity.NORMAL

    // Pulsing Strobe Transition for High Risk Alerts
    val infiniteTransition = rememberInfiniteTransition(label = "water_alert_pulse")
    val alertPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alert_pulse"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("water_level_monitor_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. MASTER WATER LEVEL ALERT BANNER
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("water_level_master_alert_banner"),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(
                    1.5.dp,
                    maxSeverity.color.copy(alpha = if (maxSeverity.ordinal >= WaterAlertSeverity.WARNING.ordinal) alertPulseAlpha else 0.8f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    maxSeverity.color.copy(alpha = maxSeverity.bgAlpha),
                                    CyberDarkSurface,
                                    CyberBlack.copy(alpha = 0.95f)
                                )
                            )
                        )
                        .padding(14.dp),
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
                                    .size(28.dp)
                                    .background(maxSeverity.color.copy(alpha = 0.25f), CircleShape)
                                    .border(1.dp, maxSeverity.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (maxSeverity.ordinal >= WaterAlertSeverity.WARNING.ordinal) Icons.Default.CrisisAlert else Icons.Default.Water,
                                    contentDescription = null,
                                    tint = maxSeverity.color,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "WATER LEVEL & HYDROLOGICAL RADAR",
                                    color = maxSeverity.color,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "Live GPS: ${String.format(Locale.US, "%.4f°N, %.4f°E", currentLat, currentLon)} • ±${liveGps.accuracyMeters}m",
                                    color = CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Severity Status Tag
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = maxSeverity.color.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, maxSeverity.color)
                        ) {
                            Text(
                                text = maxSeverity.label,
                                color = maxSeverity.color,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = maxSeverity.description,
                        color = CyberTextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )

                    // Scenario Simulation Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HYDRO STREAM TEST SCENARIOS:",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val scenarios = listOf("Baseline", "Storm Surge", "Flash Flood", "Dam Sluice")
                            scenarios.forEachIndexed { idx, scName ->
                                val isSelected = simScenarioIndex == idx
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            simScenarioIndex = idx
                                            simTick = 0f
                                            viewModel.phoneController.hapticTick()
                                        }
                                        .testTag("sim_scenario_btn_$idx"),
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isSelected) NeonCyan.copy(alpha = 0.3f) else CyberBlack.copy(alpha = 0.6f),
                                    border = BorderStroke(0.8.dp, if (isSelected) NeonCyan else CyberCardBorder)
                                ) {
                                    Text(
                                        text = scName,
                                        color = if (isSelected) NeonCyan else CyberTextSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. WATERWAY BASIN SELECTOR CAROUSEL
        item {
            Text(
                text = "NEARBY MONITORED HYDROLOGICAL STATIONS (${stations.size})",
                color = NeonCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stations) { stn ->
                    val isSelected = stn.id == selectedStationId
                    Surface(
                        modifier = Modifier
                            .width(180.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedStationId = stn.id
                                viewModel.phoneController.hapticTick()
                            }
                            .testTag("water_station_card_${stn.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) CyberDarkSurface else CyberCardSurface,
                        border = BorderStroke(
                            1.2.dp,
                            if (isSelected) stn.severity.color else CyberCardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) Brush.verticalGradient(
                                        listOf(stn.severity.color.copy(alpha = 0.15f), CyberDarkSurface)
                                    ) else Brush.verticalGradient(listOf(CyberCardSurface, CyberBlack))
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${stn.type.iconEmoji} ${stn.name}",
                                    color = CyberTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", stn.distanceKm)}km",
                                    color = CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", stn.currentStageMeters)} m",
                                    color = stn.severity.color,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = stn.severity.color.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "${stn.capacityPercent}% CAP",
                                        color = stn.severity.color,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            // Linear progress capacity
                            LinearProgressIndicator(
                                progress = { (stn.capacityPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = stn.severity.color,
                                trackColor = CyberCardBorder
                            )
                        }
                    }
                }
            }
        }

        // 3. FOCUSED STATION: ANIMATED WATER COLUMN & FLUID MESH
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focused_water_gauge_card"),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, selectedStation.severity.color.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Title Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${selectedStation.type.iconEmoji} ${selectedStation.name.uppercase()}",
                                    color = CyberTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = selectedStation.severity.color.copy(alpha = 0.2f),
                                    border = BorderStroke(0.8.dp, selectedStation.severity.color)
                                ) {
                                    Text(
                                        text = selectedStation.severity.label,
                                        color = selectedStation.severity.color,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Station ID: ${selectedStation.id} • ${selectedStation.type.title} • Distance: ${String.format(Locale.US, "%.1f", selectedStation.distanceKm)} km",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        if (onNavigateTo3dDeck != null) {
                            Surface(
                                onClick = onNavigateTo3dDeck,
                                shape = RoundedCornerShape(6.dp),
                                color = NeonCyan.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier.testTag("water_view_3d_deck_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Waves, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
                                    Text("3D TERRAIN", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    // 4. ANIMATED 2.5D WATER WAVE & GAUGE CANVAS
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBlack)
                            .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                    ) {
                        WaterFluidCanvas(
                            station = selectedStation,
                            wavePhase = wavePhase,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Telemetry Metric Tiles Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HydroMetricTile(
                            label = "CURRENT STAGE",
                            value = "${String.format(Locale.US, "%.2f", selectedStation.currentStageMeters)} m",
                            subtext = "Base: ${String.format(Locale.US, "%.1f", selectedStation.baseStageMeters)}m",
                            color = selectedStation.severity.color,
                            modifier = Modifier.weight(1f)
                        )
                        HydroMetricTile(
                            label = "FLOOD STAGE",
                            value = "${String.format(Locale.US, "%.2f", selectedStation.floodStageMeters)} m",
                            subtext = "Danger: ${String.format(Locale.US, "%.1f", selectedStation.dangerStageMeters)}m",
                            color = if (selectedStation.currentStageMeters >= selectedStation.floodStageMeters) NeonCoral else CyberTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        HydroMetricTile(
                            label = "FLOW VELOCITY",
                            value = "${String.format(Locale.US, "%.2f", selectedStation.flowVelocityMs)} m/s",
                            subtext = "Discharge: ${selectedStation.dischargeM3s.toInt()} m³/s",
                            color = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        HydroMetricTile(
                            label = "SURGE RATE",
                            value = "${if (selectedStation.surgeRateCmPerHour >= 0) "+" else ""}${String.format(Locale.US, "%.1f", selectedStation.surgeRateCmPerHour)} cm/h",
                            subtext = "24h Peak in ${selectedStation.forecast24hPeakHours}h",
                            color = if (selectedStation.surgeRateCmPerHour > 5.0) NeonCoral else NeonAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Tactical Advisory Text
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF101724),
                        border = BorderStroke(0.6.dp, CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = selectedStation.severity.color,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedStation.telemetryNotes,
                                color = CyberTextPrimary,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // 4. 24-HOUR HYDROGRAPH CHART (Simulated Forecast & Trend)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("water_hydrograph_card"),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "24-HOUR HYDROGRAPH & CREST PROJECTION",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Live Stream Interval: 1.2s",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyberBlack)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        HydrographCanvas(
                            data = selectedStation.hydrographPoints,
                            floodStageNorm = (selectedStation.floodStageMeters / selectedStation.dangerStageMeters).toFloat().coerceIn(0.2f, 0.9f),
                            stationColor = selectedStation.severity.color,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("-12h (Recorded)", color = CyberTextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        Text("NOW (Current Stage)", color = selectedStation.severity.color, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text("+12h (AI Projection)", color = CyberTextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // 5. EMERGENCY FLOOD DEFENSE PROTOCOLS
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TACTICAL FLOOD DEFENSE & ACTION PROTOCOLS",
                        color = NeonAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    val protocols = listOf(
                        "🛡️ Storm Culvert Auto-Pump Status: 3/4 Mains Active",
                        "🚨 Floodplain Barrier Gate: ${if (selectedStation.severity.ordinal >= WaterAlertSeverity.WARNING.ordinal) "ARMED / DEPLOYED" else "STANDBY"}",
                        "📍 Evacuation Bearing: 045° NE towards Highland Ridge (+42m AMSL)",
                        "⚡ Sluice Discharge Vector: Stable downstream bypass active"
                    )

                    protocols.forEach { pt ->
                        Text(
                            text = pt,
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HydroMetricTile(
    label: String,
    value: String,
    subtext: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = CyberBlack.copy(alpha = 0.6f),
        border = BorderStroke(0.6.dp, CyberCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, maxLines = 1)
            Text(subtext, color = CyberTextMuted, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
        }
    }
}

@Composable
private fun WaterFluidCanvas(
    station: WaterStationTelemetry,
    wavePhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Calculate fill height based on stage vs danger stage
        val fillFraction = (station.currentStageMeters / station.dangerStageMeters).toFloat().coerceIn(0.1f, 0.95f)
        val waterSurfaceY = h * (1f - fillFraction)

        // Draw grid lines
        for (i in 1..4) {
            val y = h * (i / 5f)
            drawLine(
                color = Color(0xFF1E293B).copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        // Flood stage threshold line
        val floodStageY = (h * (1f - (station.floodStageMeters / station.dangerStageMeters).toFloat())).coerceIn(0f, h)
        drawLine(
            color = NeonCoral.copy(alpha = 0.7f),
            start = Offset(0f, floodStageY),
            end = Offset(w, floodStageY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
        )

        // Secondary deeper wave path
        val backWavePath = Path()
        backWavePath.moveTo(0f, h)
        backWavePath.lineTo(0f, waterSurfaceY + 6f)
        val segments = 24
        val radOffset = Math.toRadians(wavePhase.toDouble() + 90.0)
        for (i in 0..segments) {
            val x = w * (i.toFloat() / segments)
            val rad = Math.toRadians((i * 20.0)) + radOffset
            val y = waterSurfaceY + 6f + (sin(rad) * 4f).toFloat()
            backWavePath.lineTo(x, y)
        }
        backWavePath.lineTo(w, h)
        backWavePath.close()

        drawPath(
            path = backWavePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    station.severity.color.copy(alpha = 0.35f),
                    station.severity.color.copy(alpha = 0.15f)
                ),
                startY = waterSurfaceY,
                endY = h
            )
        )

        // Primary front wave path
        val frontWavePath = Path()
        frontWavePath.moveTo(0f, h)
        frontWavePath.lineTo(0f, waterSurfaceY)
        val primaryRadOffset = Math.toRadians(wavePhase.toDouble())
        for (i in 0..segments) {
            val x = w * (i.toFloat() / segments)
            val rad = Math.toRadians((i * 22.0)) + primaryRadOffset
            val y = waterSurfaceY + (sin(rad) * 6f).toFloat()
            frontWavePath.lineTo(x, y)
        }
        frontWavePath.lineTo(w, h)
        frontWavePath.close()

        drawPath(
            path = frontWavePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    station.severity.color.copy(alpha = 0.75f),
                    station.severity.color.copy(alpha = 0.3f),
                    Color(0xFF0F172A).copy(alpha = 0.9f)
                ),
                startY = waterSurfaceY,
                endY = h
            )
        )

        // Wave surface highlight crest line
        val crestPath = Path()
        crestPath.moveTo(0f, waterSurfaceY + (sin(primaryRadOffset) * 6f).toFloat())
        for (i in 0..segments) {
            val x = w * (i.toFloat() / segments)
            val rad = Math.toRadians((i * 22.0)) + primaryRadOffset
            val y = waterSurfaceY + (sin(rad) * 6f).toFloat()
            crestPath.lineTo(x, y)
        }
        drawPath(
            path = crestPath,
            color = Color.White.copy(alpha = 0.7f),
            style = Stroke(width = 2.5f)
        )

        // Floating Telemetry Sensor Buoy in the middle
        val buoyX = w * 0.48f
        val buoyRad = Math.toRadians(0.48 * 22.0 * segments) + primaryRadOffset
        val buoyY = waterSurfaceY + (sin(buoyRad) * 6f).toFloat()

        // Buoy antenna & blinking strobe
        drawLine(
            color = Color.White,
            start = Offset(buoyX, buoyY),
            end = Offset(buoyX, buoyY - 16f),
            strokeWidth = 2f
        )
        drawCircle(
            color = station.severity.color,
            radius = 3.5f,
            center = Offset(buoyX, buoyY - 16f)
        )
        drawCircle(
            color = Color(0xFFF1F5F9),
            radius = 6f,
            center = Offset(buoyX, buoyY)
        )
    }
}

@Composable
private fun HydrographCanvas(
    data: List<Float>,
    floodStageNorm: Float,
    stationColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (data.size < 2) return@Canvas

        // Background horizontal lines
        for (i in 1..3) {
            val y = h * (i / 4f)
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        // Flood stage line
        val floodY = h * (1f - floodStageNorm)
        drawLine(
            color = NeonCoral.copy(alpha = 0.6f),
            start = Offset(0f, floodY),
            end = Offset(w, floodY),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
        )

        val minVal = (data.minOrNull() ?: 0f) * 0.8f
        val maxVal = ((data.maxOrNull() ?: 1f) * 1.2f).coerceAtLeast(minVal + 0.1f)

        val stepX = w / (data.size - 1)
        val path = Path()
        val fillPath = Path()

        fillPath.moveTo(0f, h)

        data.forEachIndexed { idx, point ->
            val normY = ((point - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
            val x = idx * stepX
            val y = h * (1f - normY)

            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(stationColor.copy(alpha = 0.4f), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )

        drawPath(
            path = path,
            color = stationColor,
            style = Stroke(width = 2.5f)
        )

        // Draw current NOW point marker
        val nowIdx = data.size / 2
        val nowNorm = ((data[nowIdx] - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
        val nowX = nowIdx * stepX
        val nowY = h * (1f - nowNorm)

        drawCircle(color = stationColor, radius = 4.5f, center = Offset(nowX, nowY))
        drawCircle(color = Color.White, radius = 2f, center = Offset(nowX, nowY))
    }
}

private fun generateLiveSimulatedWaterStations(
    lat: Double,
    lon: Double,
    tick: Float,
    scenarioIndex: Int
): List<WaterStationTelemetry> {
    // Dynamic multiplier depending on scenario
    val surgeBoost = when (scenarioIndex) {
        1 -> 1.45 // Storm Surge
        2 -> 1.85 // Flash Flood
        3 -> 1.30 // Dam Sluice Release
        else -> 1.00 // Baseline Normal
    }

    // Dynamic wave oscillation
    val osc1 = sin(tick.toDouble()) * 0.18
    val osc2 = sin(tick.toDouble() * 1.4 + 1.2) * 0.24
    val osc3 = sin(tick.toDouble() * 0.8 + 2.5) * 0.15

    // Station 1: Major River Basin
    val stn1Base = 2.80
    val stn1Flood = 5.20
    val stn1Danger = 6.50
    val stn1Stage = ((3.60 + osc1) * surgeBoost).coerceIn(1.5, 7.2)
    val stn1Cap = ((stn1Stage / stn1Danger) * 100).toInt().coerceIn(10, 100)
    val stn1Sev = determineSeverity(stn1Stage, stn1Flood, stn1Danger, scenarioIndex)

    // Station 2: Coastal Tidal Estuary
    val stn2Base = 1.20
    val stn2Flood = 3.20
    val stn2Danger = 4.50
    val stn2Stage = ((2.10 + osc2) * (if (scenarioIndex == 1) 1.9 else surgeBoost)).coerceIn(0.5, 5.0)
    val stn2Cap = ((stn2Stage / stn2Danger) * 100).toInt().coerceIn(10, 100)
    val stn2Sev = determineSeverity(stn2Stage, stn2Flood, stn2Danger, scenarioIndex)

    // Station 3: Mountain Runoff Creek
    val stn3Base = 0.80
    val stn3Flood = 2.20
    val stn3Danger = 3.10
    val stn3Stage = ((1.20 + osc3) * (if (scenarioIndex == 2) 2.1 else surgeBoost)).coerceIn(0.3, 3.8)
    val stn3Cap = ((stn3Stage / stn3Danger) * 100).toInt().coerceIn(10, 100)
    val stn3Sev = determineSeverity(stn3Stage, stn3Flood, stn3Danger, scenarioIndex)

    // Station 4: Regional Reservoir & Hydro Dam
    val stn4Base = 45.0
    val stn4Flood = 78.0
    val stn4Danger = 90.0
    val stn4Stage = ((62.0 + osc1 * 4) * (if (scenarioIndex == 3) 1.25 else surgeBoost)).coerceIn(30.0, 95.0)
    val stn4Cap = ((stn4Stage / stn4Danger) * 100).toInt().coerceIn(20, 100)
    val stn4Sev = determineSeverity(stn4Stage, stn4Flood, stn4Danger, scenarioIndex)

    // Station 5: Metropolitan Stormwater Culvert
    val stn5Base = 0.50
    val stn5Flood = 1.80
    val stn5Danger = 2.60
    val stn5Stage = ((1.10 + osc2) * surgeBoost).coerceIn(0.2, 3.0)
    val stn5Cap = ((stn5Stage / stn5Danger) * 100).toInt().coerceIn(10, 100)
    val stn5Sev = determineSeverity(stn5Stage, stn5Flood, stn5Danger, scenarioIndex)

    fun makeHydroPoints(baseVal: Double, currVal: Double, floodVal: Double): List<Float> {
        val list = mutableListOf<Float>()
        for (i in 0..11) {
            val factor = (i - 6) / 6f
            val v = (currVal + factor * (currVal - baseVal) * 0.4f + sin(i.toDouble() + tick) * 0.15).toFloat()
            list.add(v.coerceAtLeast(0.1f))
        }
        return list
    }

    return listOf(
        WaterStationTelemetry(
            id = "STN-RIV-01",
            name = "Main River Catchment",
            type = WaterwayType.RIVER,
            distanceKm = 1.8,
            currentStageMeters = stn1Stage,
            baseStageMeters = stn1Base,
            floodStageMeters = stn1Flood,
            dangerStageMeters = stn1Danger,
            flowVelocityMs = 1.8 + (stn1Stage * 0.35),
            dischargeM3s = 420.0 * stn1Stage,
            surgeRateCmPerHour = (osc1 * 12.0) + (if (scenarioIndex > 0) 8.5 else 1.2),
            capacityPercent = stn1Cap,
            severity = stn1Sev,
            forecast24hPeakHours = 6,
            telemetryNotes = if (stn1Stage >= stn1Flood) "CRITICAL: Overflow active along agricultural & low bank sectors." else "Flow stabilized within central flood-retention channel.",
            hydrographPoints = makeHydroPoints(stn1Base, stn1Stage, stn1Flood)
        ),
        WaterStationTelemetry(
            id = "STN-CST-02",
            name = "Coastal Tidal Gauge",
            type = WaterwayType.COASTAL,
            distanceKm = 14.5,
            currentStageMeters = stn2Stage,
            baseStageMeters = stn2Base,
            floodStageMeters = stn2Flood,
            dangerStageMeters = stn2Danger,
            flowVelocityMs = 2.4 + (stn2Stage * 0.2),
            dischargeM3s = 980.0 * stn2Stage,
            surgeRateCmPerHour = (osc2 * 15.0) + (if (scenarioIndex == 1) 18.0 else 2.5),
            capacityPercent = stn2Cap,
            severity = stn2Sev,
            forecast24hPeakHours = 4,
            telemetryNotes = if (stn2Stage >= stn2Flood) "STORM SURGE WARNING: High spring tide combined with offshore atmospheric depression." else "Tidal ebb/flow cycling normally.",
            hydrographPoints = makeHydroPoints(stn2Base, stn2Stage, stn2Flood)
        ),
        WaterStationTelemetry(
            id = "STN-RUN-03",
            name = "Mountain Runoff Gorge",
            type = WaterwayType.TRIBUTARY,
            distanceKm = 3.6,
            currentStageMeters = stn3Stage,
            baseStageMeters = stn3Base,
            floodStageMeters = stn3Flood,
            dangerStageMeters = stn3Danger,
            flowVelocityMs = 3.8 + (stn3Stage * 0.8),
            dischargeM3s = 150.0 * stn3Stage,
            surgeRateCmPerHour = (osc3 * 22.0) + (if (scenarioIndex == 2) 28.0 else 4.0),
            capacityPercent = stn3Cap,
            severity = stn3Sev,
            forecast24hPeakHours = 2,
            telemetryNotes = if (stn3Stage >= stn3Flood) "FLASH FLOOD DISCHARGE: High-speed debris flow descending ravine." else "Runoff channels clear; baseline streamflow.",
            hydrographPoints = makeHydroPoints(stn3Base, stn3Stage, stn3Flood)
        ),
        WaterStationTelemetry(
            id = "STN-RES-04",
            name = "Hydro Dam Reservoir",
            type = WaterwayType.RESERVOIR,
            distanceKm = 22.0,
            currentStageMeters = stn4Stage,
            baseStageMeters = stn4Base,
            floodStageMeters = stn4Flood,
            dangerStageMeters = stn4Danger,
            flowVelocityMs = 0.9,
            dischargeM3s = 120.0 + (if (scenarioIndex == 3) 450.0 else 50.0),
            surgeRateCmPerHour = (osc1 * 5.0),
            capacityPercent = stn4Cap,
            severity = stn4Sev,
            forecast24hPeakHours = 12,
            telemetryNotes = if (stn4Stage >= stn4Flood) "SLUICE GATES EMERGENCY DISCHARGE: Spillway 2 and 3 opened to alleviate pressure." else "Retention pool safe; turbine hydroelectric generation active.",
            hydrographPoints = makeHydroPoints(stn4Base, stn4Stage, stn4Flood)
        ),
        WaterStationTelemetry(
            id = "STN-URB-05",
            name = "Urban Storm Culvert",
            type = WaterwayType.URBAN_CULVERT,
            distanceKm = 0.8,
            currentStageMeters = stn5Stage,
            baseStageMeters = stn5Base,
            floodStageMeters = stn5Flood,
            dangerStageMeters = stn5Danger,
            flowVelocityMs = 1.4 + (stn5Stage * 0.5),
            dischargeM3s = 65.0 * stn5Stage,
            surgeRateCmPerHour = (osc2 * 8.0) + (if (scenarioIndex > 0) 10.0 else 1.0),
            capacityPercent = stn5Cap,
            severity = stn5Sev,
            forecast24hPeakHours = 3,
            telemetryNotes = if (stn5Stage >= stn5Flood) "STREET WATERLOGGING RISK: Surcharge backing up into arterial stormwater junctions." else "Municipal storm drains operating at nominal capacity.",
            hydrographPoints = makeHydroPoints(stn5Base, stn5Stage, stn5Flood)
        )
    )
}

private fun determineSeverity(
    stage: Double,
    flood: Double,
    danger: Double,
    scenarioIndex: Int
): WaterAlertSeverity {
    return when {
        stage >= danger || (scenarioIndex == 2 && stage >= flood * 0.95) -> WaterAlertSeverity.FLASH_EMERGENCY
        stage >= flood -> WaterAlertSeverity.SEVERE_FLOOD
        stage >= flood * 0.85 -> WaterAlertSeverity.WARNING
        stage >= flood * 0.70 -> WaterAlertSeverity.ELEVATED_WATCH
        stage >= flood * 0.50 -> WaterAlertSeverity.ADVISORY
        else -> WaterAlertSeverity.NORMAL
    }
}
