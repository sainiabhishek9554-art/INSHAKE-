package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tsunami
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.LiveGpsTelemetry
import com.example.system.SatelliteGpsAnomalyDetector
import com.example.system.disaster.DisasterThreatLevel
import com.example.system.disaster.RealDisasterSituationReport
import com.example.system.disaster.RealDisasterTelemetryService
import com.example.system.disaster.RealEarthquakeEvent
import com.example.system.disaster.RealHydroPrecipitationData
import com.example.system.disaster.RealRiverDischargeData
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class DisasterDeckTab(val label: String) {
    SITUATION_AI("🧠 LIVE SITUATION INTEL"),
    RIVER_WATER_3D("🌊 3D RIVER WATER & DISCHARGE"),
    SEISMIC_3D("🌋 3D SEISMIC & TSUNAMI DEPTH"),
    SOIL_RAIN_3D("🌧️ 3D SOIL & PRECIPITATION")
}

@Composable
fun DisasterTelemetry3dDeck(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val telemetry by SatelliteGpsAnomalyDetector.liveTelemetry.collectAsState()
    val situationReport by RealDisasterTelemetryService.situationReport.collectAsState()
    val earthquakes by RealDisasterTelemetryService.earthquakes.collectAsState()
    val riverHistory by RealDisasterTelemetryService.riverDischargeHistory.collectAsState()
    val hydro by RealDisasterTelemetryService.hydroPrecipitation.collectAsState()
    val isLoading by RealDisasterTelemetryService.isLoading.collectAsState()
    val syncError by RealDisasterTelemetryService.lastSyncError.collectAsState()

    var selectedTab by remember { mutableStateOf(DisasterDeckTab.SITUATION_AI) }
    var selectedEarthquake by remember { mutableStateOf<RealEarthquakeEvent?>(null) }

    // Initial sync trigger
    LaunchedEffect(Unit) {
        if (!situationReport.isLiveNetworkSynced) {
            RealDisasterTelemetryService.syncRealDisasterData(telemetry.latitude, telemetry.longitude)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. MASTER DISASTER HEADER & LIVE GPS GROUND BEACON
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberDarkSurface,
            border = BorderStroke(
                1.5.dp,
                when (situationReport.overallThreatLevel) {
                    DisasterThreatLevel.CRITICAL_DEFCON1 -> NeonCoral
                    DisasterThreatLevel.WARNING -> NeonAmber
                    DisasterThreatLevel.ELEVATED_WATCH -> NeonAmber
                    DisasterThreatLevel.NOMINAL -> NeonCyan
                }
            )
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            Icons.Default.Public,
                            contentDescription = null,
                            tint = Color(situationReport.overallThreatLevel.colorHex),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "REAL-WORLD SATELLITE DISASTER INTELLIGENCE",
                            color = Color(situationReport.overallThreatLevel.colorHex),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(situationReport.overallThreatLevel.colorHex).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(situationReport.overallThreatLevel.colorHex))
                    ) {
                        Text(
                            text = situationReport.overallThreatLevel.label,
                            color = Color(situationReport.overallThreatLevel.colorHex),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // GPS Ground Position & Real Sync Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "📍 GPS FIX: ${String.format(Locale.US, "%.5f°N, %.5f°E", telemetry.latitude, telemetry.longitude)} (±${telemetry.accuracyMeters}m)",
                            color = CyberTextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "🛰️ SYNC: ${situationReport.lastSyncTimestamp}",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val success = RealDisasterTelemetryService.syncRealDisasterData(telemetry.latitude, telemetry.longitude)
                                Toast.makeText(
                                    context,
                                    if (success) "Live USGS & Copernicus Satellite Feeds Synced!" else "Sync Error: Check Internet Connection",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = CyberBlack, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync", tint = CyberBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("FORCE LIVE SYNC", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (syncError != null) {
                    Text(
                        text = "⚠️ $syncError",
                        color = NeonCoral,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 2. DISASTER TAB NAVIGATION
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(DisasterDeckTab.values()) { tab ->
                val isSelected = selectedTab == tab
                Surface(
                    modifier = Modifier.clickable { selectedTab = tab },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) NeonCyan else CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3. TAB VIEWS & 3D GRAPHS
        when (selectedTab) {
            DisasterDeckTab.SITUATION_AI -> {
                SituationAiUnderstandingView(
                    situationReport = situationReport,
                    telemetry = telemetry,
                    nearestEarthquake = situationReport.nearestEarthquake,
                    onViewEarthquake = {
                        selectedEarthquake = it
                        selectedTab = DisasterDeckTab.SEISMIC_3D
                    }
                )
            }

            DisasterDeckTab.RIVER_WATER_3D -> {
                RiverWater3dDeck(
                    riverData = riverHistory,
                    hydro = hydro,
                    telemetry = telemetry
                )
            }

            DisasterDeckTab.SEISMIC_3D -> {
                SeismicTsunami3dDeck(
                    earthquakes = earthquakes,
                    selectedEvent = selectedEarthquake,
                    onSelectEvent = { selectedEarthquake = it },
                    telemetry = telemetry
                )
            }

            DisasterDeckTab.SOIL_RAIN_3D -> {
                SoilRain3dDeck(
                    hydro = hydro,
                    telemetry = telemetry
                )
            }
        }
    }
}

/**
 * 1. Comprehensive AI Situation Understanding View with real natural language interpretation
 */
@Composable
private fun SituationAiUnderstandingView(
    situationReport: RealDisasterSituationReport,
    telemetry: LiveGpsTelemetry,
    nearestEarthquake: RealEarthquakeEvent?,
    onViewEarthquake: (RealEarthquakeEvent) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Natural Language Situation Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberBlack,
            border = BorderStroke(1.dp, NeonCyan)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "🤖 AI REAL-TIME SITUATION ASSESSMENT",
                    color = NeonCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = situationReport.summaryTitle,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = situationReport.situationAssessment,
                    color = CyberTextPrimary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "ACTIONABLE SAFETY ADVISORIES:",
                    color = NeonAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                situationReport.actionableSafetyAdvisories.forEach { adv ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("•", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(adv, color = CyberTextPrimary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // Live Environmental Matrices Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Flood & River Flow Telemetry Card
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Waves, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Text("RIVER & FLOOD", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Text(situationReport.floodAssessment, color = CyberTextPrimary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Seismic Activity Card
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Tsunami, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Text("SEISMIC & TSUNAMI", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Text(situationReport.seismicAssessment, color = CyberTextPrimary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Nearest Earthquake Quick-Action Banner
        if (nearestEarthquake != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onViewEarthquake(nearestEarthquake) },
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF140D04),
                border = BorderStroke(1.dp, if (nearestEarthquake.magnitude >= 4.5) NeonCoral else NeonAmber)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (nearestEarthquake.magnitude >= 4.5) NeonCoral else NeonAmber,
                            ) {
                                Text(
                                    text = "M ${nearestEarthquake.magnitude}",
                                    color = CyberBlack,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "NEAREST REAL SEISMIC EVENT",
                                color = NeonAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(nearestEarthquake.place, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
                        Text(
                            text = "Distance: ${nearestEarthquake.distanceKm.toInt()} km | Depth: ${nearestEarthquake.depthKm} km | Bearing: ${nearestEarthquake.bearingDeg.toInt()}°",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Icon(Icons.Default.OpenInNew, contentDescription = "View", tint = NeonAmber, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * 2. 3D Isometric River Water Flow, Depth & Discharge Volume Graph
 */
@Composable
private fun RiverWater3dDeck(
    riverData: List<RealRiverDischargeData>,
    hydro: RealHydroPrecipitationData?,
    telemetry: LiveGpsTelemetry
) {
    val infiniteTransition = rememberInfiniteTransition(label = "water_flow")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "water_waves"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 3D Isometric River Flow & Discharge Canvas Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberBlack,
            border = BorderStroke(1.5.dp, NeonCyan)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🌊 3D ISOMETRIC RIVER WATER & DISCHARGE GRAPH",
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    val today = riverData.firstOrNull()
                    if (today != null) {
                        Text(
                            text = "${today.currentDischargeM3s} m³/s",
                            color = if (today.floodSeverityIndexPercent > 70) NeonCoral else NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Text(
                    text = "Copernicus GloFAS real hydrodynamic catchment basin telemetry for Lat ${String.format(Locale.US, "%.3f", telemetry.latitude)}°, Lon ${String.format(Locale.US, "%.3f", telemetry.longitude)}°.",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )

                // 3D Isometric Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF030D14))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        draw3dRiverDischargeMesh(
                            riverData = riverData,
                            wavePhaseDeg = waveOffset
                        )
                    }
                }

                // Telemetry Metrics Grid
                val today = riverData.firstOrNull()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Current Flow Rate:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("${today?.currentDischargeM3s ?: 0.0} m³/s", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Column {
                        Text("Historical Mean:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("${today?.meanDischargeM3s ?: 0.0} m³/s", color = CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Column {
                        Text("Max Forecast (7d):", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("${today?.maxDischargeM3s ?: 0.0} m³/s", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Column {
                        Text("Flood Stage Index:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("${today?.floodSeverityIndexPercent ?: 0}%", color = if ((today?.floodSeverityIndexPercent ?: 0) > 70) NeonCoral else NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // 7-Day Catchment Forecast Table
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "7-DAY RIVER DISCHARGE & FLOOD STAGE FORECAST:",
                    color = NeonCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                riverData.forEach { day ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(day.date, color = CyberTextPrimary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("${String.format(Locale.US, "%.1f", day.currentDischargeM3s)} m³/s", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(
                            text = day.waterLevelStatus,
                            color = if (day.floodSeverityIndexPercent > 70) NeonCoral else if (day.floodSeverityIndexPercent > 50) NeonAmber else NeonEmerald,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3. 3D Hypocenter Seismic Earth Crust Depth & Tsunami Wave Propagation Graph
 */
@Composable
private fun SeismicTsunami3dDeck(
    earthquakes: List<RealEarthquakeEvent>,
    selectedEvent: RealEarthquakeEvent?,
    onSelectEvent: (RealEarthquakeEvent) -> Unit,
    telemetry: LiveGpsTelemetry
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "seismic_wave")
    val pulseWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_radius"
    )

    val activeFocus = selectedEvent ?: earthquakes.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 3D Hypocenter Depth & Lithosphere Cross-Section Canvas
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberBlack,
            border = BorderStroke(1.5.dp, if (activeFocus?.magnitude ?: 0.0 >= 4.5) NeonCoral else NeonAmber)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🌋 3D SEISMIC HYPOCENTER & TSUNAMI RADAR",
                        color = NeonAmber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    if (activeFocus != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (activeFocus.magnitude >= 4.5) NeonCoral else NeonAmber
                        ) {
                            Text(
                                text = "M ${activeFocus.magnitude}",
                                color = CyberBlack,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Live USGS global seismic network + oceanic tsunami buoy telemetry. 3D cross-section down to 700km crustal depth.",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )

                // 3D Seismic Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0C0604))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        draw3dSeismicHypocenterMesh(
                            earthquakes = earthquakes,
                            activeFocus = activeFocus,
                            pulseProgress = pulseWave,
                            userLat = telemetry.latitude,
                            userLon = telemetry.longitude
                        )
                    }
                }

                if (activeFocus != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Focus Epicenter:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(activeFocus.place, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hypocenter Depth:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("${activeFocus.depthKm} km (Crustal Lithosphere)", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Distance to Device GPS:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("${activeFocus.distanceKm.toInt()} km (Bearing ${activeFocus.bearingDeg.toInt()}°)", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tsunami Hazard Flag:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                if (activeFocus.hasTsunamiAlert) "🚨 ACTIVE TSUNAMI RISK" else "ZERO TSUNAMI ALERT",
                                color = if (activeFocus.hasTsunamiAlert) NeonCoral else NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activeFocus.url))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Opening USGS Report...", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(32.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonAmber)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("VIEW OFFICIAL USGS SEISMIC REPORT", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Live Real-Time Earthquakes List
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "REAL-TIME USGS GLOBAL FEED (${earthquakes.size} EVENTS PAST 24H):",
                    color = NeonAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                earthquakes.take(8).forEach { eq ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectEvent(eq) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selectedEvent?.id == eq.id) Color(0xFF2B1A08) else CyberBlack,
                        border = BorderStroke(1.dp, if (selectedEvent?.id == eq.id) NeonAmber else CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (eq.magnitude >= 4.5) NeonCoral else NeonAmber
                                ) {
                                    Text(
                                        text = "M ${eq.magnitude}",
                                        color = CyberBlack,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                                Column {
                                    Text(eq.place, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
                                    Text("${eq.distanceKm.toInt()} km away • Depth: ${eq.depthKm} km", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                }
                            }

                            if (eq.hasTsunamiAlert) {
                                Icon(Icons.Default.Tsunami, contentDescription = "Tsunami", tint = NeonCoral, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. 3D Multi-Layer Soil Water Saturation & Precipitation Column Graph
 */
@Composable
private fun SoilRain3dDeck(
    hydro: RealHydroPrecipitationData?,
    telemetry: LiveGpsTelemetry
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 3D Soil Moisture Strata Canvas
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberBlack,
            border = BorderStroke(1.5.dp, NeonEmerald)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🌧️ 3D SOIL WATER SATURATION & RAIN STRATA",
                        color = NeonEmerald,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    if (hydro != null) {
                        Text(
                            text = "${hydro.precipitationSumTodayMm} mm Today",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Text(
                    text = "Satellite microwave precipitation & 4-strata soil moisture radar for flood runoff calculations.",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )

                // 3D Soil Strata Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF041009))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        draw3dSoilStrataMesh(hydro = hydro)
                    }
                }

                // Hydro Telemetry Grid
                if (hydro != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Current Rain Rate:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("${hydro.currentRainRateMmPerHour} mm/h", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("Surface Pressure:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("${hydro.surfacePressureHpa} hPa", color = if (hydro.surfacePressureHpa < 995.0) NeonCoral else CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("Topsoil Saturation:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("${hydro.soilMoisture.surface0to1cmPercent.toInt()}%", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("Runoff Hazard:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                if (hydro.precipitationSumTodayMm > 25.0) "ELEVATED" else "LOW",
                                color = if (hydro.precipitationSumTodayMm > 25.0) NeonCoral else NeonEmerald,
                                fontSize = 11.sp,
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

// -------------------------------------------------------------
// 3D DRAWING FUNCTIONS (COMPOSE CANVAS ISOMETRIC RENDERING)
// -------------------------------------------------------------

private fun DrawScope.draw3dRiverDischargeMesh(
    riverData: List<RealRiverDischargeData>,
    wavePhaseDeg: Float
) {
    val w = size.width
    val h = size.height
    val originX = w * 0.15f
    val originY = h * 0.72f

    // 1. Isometric Grid lines (River Channel Ground Plane)
    for (i in 0..6) {
        val x0 = originX + i * (w * 0.11f)
        val y0 = originY - i * (h * 0.05f)
        val x1 = x0 + (w * 0.35f)
        val y1 = y0 - (h * 0.22f)

        drawLine(
            color = CyberCardBorder.copy(alpha = 0.4f),
            start = Offset(x0, y0),
            end = Offset(x1, y1),
            strokeWidth = 1f
        )
    }

    // 2. 3D Discharge Bars & Volumetric Water Column
    val maxM3 = (riverData.maxOfOrNull { it.maxDischargeM3s } ?: 50.0).coerceAtLeast(10.0)

    riverData.take(7).forEachIndexed { idx, day ->
        val barBaseX = originX + idx * (w * 0.11f)
        val barBaseY = originY - idx * (h * 0.05f)

        val heightPx = ((day.currentDischargeM3s / maxM3) * (h * 0.45f)).toFloat().coerceAtLeast(8f)
        val meanHeightPx = ((day.meanDischargeM3s / maxM3) * (h * 0.45f)).toFloat().coerceAtLeast(4f)

        val barW = w * 0.065f
        val isoDepth = w * 0.035f

        val waterColor = if (day.floodSeverityIndexPercent > 70) NeonCoral else NeonCyan

        // Front Face
        drawRect(
            brush = Brush.verticalGradient(listOf(waterColor.copy(alpha = 0.85f), waterColor.copy(alpha = 0.3f))),
            topLeft = Offset(barBaseX, barBaseY - heightPx),
            size = Size(barW, heightPx)
        )

        // Top 3D Isometric Cap
        val topPath = Path().apply {
            moveTo(barBaseX, barBaseY - heightPx)
            lineTo(barBaseX + isoDepth, barBaseY - heightPx - (isoDepth * 0.55f))
            lineTo(barBaseX + barW + isoDepth, barBaseY - heightPx - (isoDepth * 0.55f))
            lineTo(barBaseX + barW, barBaseY - heightPx)
            close()
        }
        drawPath(topPath, color = waterColor.copy(alpha = 0.95f))

        // Side 3D Extrusion Face
        val sidePath = Path().apply {
            moveTo(barBaseX + barW, barBaseY - heightPx)
            lineTo(barBaseX + barW + isoDepth, barBaseY - heightPx - (isoDepth * 0.55f))
            lineTo(barBaseX + barW + isoDepth, barBaseY - (isoDepth * 0.55f))
            lineTo(barBaseX + barW, barBaseY)
            close()
        }
        drawPath(sidePath, color = waterColor.copy(alpha = 0.55f))

        // Historical Mean Marker (Orange line)
        drawLine(
            color = NeonAmber,
            start = Offset(barBaseX - 2.dp.toPx(), barBaseY - meanHeightPx),
            end = Offset(barBaseX + barW + 4.dp.toPx(), barBaseY - meanHeightPx),
            strokeWidth = 2.dp.toPx()
        )
    }

    // 3. Danger Flood Threshold Plane (Red Dashed Line)
    val dangerHeight = h * 0.45f * 0.75f
    drawLine(
        color = NeonCoral,
        start = Offset(originX, originY - dangerHeight),
        end = Offset(originX + (w * 0.75f), originY - (h * 0.35f) - dangerHeight),
        strokeWidth = 1.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )
}

private fun DrawScope.draw3dSeismicHypocenterMesh(
    earthquakes: List<RealEarthquakeEvent>,
    activeFocus: RealEarthquakeEvent?,
    pulseProgress: Float,
    userLat: Double,
    userLon: Double
) {
    val w = size.width
    val h = size.height
    val centerX = w * 0.5f
    val crustSurfaceY = h * 0.28f

    // 1. Earth Crust Layer & Strata Depth Guides
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF2A150C),
                Color(0xFF1F0C05),
                Color(0xFF100502)
            )
        ),
        topLeft = Offset(0f, crustSurfaceY),
        size = Size(w, h - crustSurfaceY)
    )

    // Crust Surface Line
    drawLine(
        color = NeonAmber,
        start = Offset(0f, crustSurfaceY),
        end = Offset(w, crustSurfaceY),
        strokeWidth = 2.dp.toPx()
    )

    // Depth Lines (100km, 300km, 600km)
    listOf(0.30f to "100 km", 0.55f to "300 km", 0.85f to "600 km").forEach { (ratio, label) ->
        val y = crustSurfaceY + (h - crustSurfaceY) * ratio
        drawLine(
            color = CyberCardBorder.copy(alpha = 0.5f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
    }

    // 2. User's GPS Location Beacon on Crust Surface
    val userX = centerX
    drawCircle(color = NeonCyan, radius = 6.dp.toPx(), center = Offset(userX, crustSurfaceY))
    drawCircle(color = NeonCyan.copy(alpha = 0.3f), radius = 14.dp.toPx(), center = Offset(userX, crustSurfaceY))

    // 3. Plot Earthquakes as 3D Hypocenters in the Crust
    val maxDepth = 650.0

    earthquakes.take(12).forEach { eq ->
        val depthRatio = (eq.depthKm / maxDepth).toFloat().coerceIn(0.05f, 0.95f)
        val hypY = crustSurfaceY + (h - crustSurfaceY) * depthRatio

        // X position based on bearing relative to user
        val rad = Math.toRadians(eq.bearingDeg.toDouble())
        val hypX = centerX + (sin(rad) * (w * 0.42f)).toFloat()

        val isFocused = activeFocus?.id == eq.id
        val sphereRadius = (eq.magnitude.toFloat() * 2.2f).coerceIn(4f, 16f).dp.toPx()
        val sphereColor = if (eq.magnitude >= 4.5) NeonCoral else NeonAmber

        // Hypocenter Sphere
        drawCircle(color = sphereColor, radius = sphereRadius, center = Offset(hypX, hypY))

        // Connection line to epicenter surface
        drawLine(
            color = sphereColor.copy(alpha = 0.4f),
            start = Offset(hypX, crustSurfaceY),
            end = Offset(hypX, hypY),
            strokeWidth = 1f
        )

        // Surface Epicenter Marker
        drawRect(
            color = sphereColor,
            topLeft = Offset(hypX - 3.dp.toPx(), crustSurfaceY - 3.dp.toPx()),
            size = Size(6.dp.toPx(), 6.dp.toPx())
        )

        // If active focus, draw propagating P and S wave spheres
        if (isFocused) {
            val waveRadius = pulseProgress * 70.dp.toPx()
            drawCircle(
                color = sphereColor.copy(alpha = (1f - pulseProgress) * 0.8f),
                radius = waveRadius,
                center = Offset(hypX, hypY),
                style = Stroke(2.dp.toPx())
            )
            drawCircle(
                color = sphereColor.copy(alpha = (1f - pulseProgress) * 0.5f),
                radius = waveRadius * 0.6f,
                center = Offset(hypX, hypY),
                style = Stroke(1.5.dp.toPx())
            )

            // Direct line to user's device
            drawLine(
                color = NeonCyan,
                start = Offset(hypX, hypY),
                end = Offset(userX, crustSurfaceY),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
            )
        }
    }
}

private fun DrawScope.draw3dSoilStrataMesh(hydro: RealHydroPrecipitationData?) {
    val w = size.width
    val h = size.height

    val profile = hydro?.soilMoisture

    val layers = listOf(
        "Topsoil (0-1cm)" to (profile?.surface0to1cmPercent ?: 25.0),
        "Root Zone (1-3cm)" to (profile?.rootZone1to3cmPercent ?: 28.0),
        "Vadose Subsoil (3-9cm)" to (profile?.deepZone3to9cmPercent ?: 30.0),
        "Bedrock/Aquifer (9-27cm)" to (profile?.bedrock9to27cmPercent ?: 32.0)
    )

    val layerHeight = (h * 0.80f) / layers.size

    layers.forEachIndexed { idx, (label, saturation) ->
        val y = h * 0.10f + idx * layerHeight
        val satFraction = (saturation / 100.0).toFloat().coerceIn(0.05f, 1.0f)

        val layerColor = when (idx) {
            0 -> Color(0xFF1B5E20)
            1 -> Color(0xFF2E7D32)
            2 -> Color(0xFF33691E)
            else -> Color(0xFF1B3B2B)
        }

        // Background Layer Strata Box
        drawRect(
            color = layerColor.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.08f, y),
            size = Size(w * 0.84f, layerHeight * 0.88f)
        )

        // Water Saturation Extrusion Bar (Emerald Fill)
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(NeonEmerald.copy(alpha = 0.8f), NeonCyan.copy(alpha = 0.6f))
            ),
            topLeft = Offset(w * 0.08f, y),
            size = Size(w * 0.84f * satFraction, layerHeight * 0.88f)
        )

        // Border Outline
        drawRect(
            color = NeonEmerald,
            topLeft = Offset(w * 0.08f, y),
            size = Size(w * 0.84f, layerHeight * 0.88f),
            style = Stroke(1.dp.toPx())
        )
    }
}
