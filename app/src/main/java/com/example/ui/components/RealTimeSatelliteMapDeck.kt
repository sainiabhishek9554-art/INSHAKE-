package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.satellite.RealTimeSatelliteTrackingEngine
import com.example.system.satellite.SatelliteCategory
import com.example.system.satellite.TrackedOrbitalSatellite
import com.example.ui.InshakeViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.*

/**
 * RealTimeSatelliteMapDeck: High-precision interactive 2D orbital map surface.
 * Plots active satellites, ground station observer pinpoint, predicted orbital ground tracks,
 * coverage footprint visibility cones, and the solar day/night terminator.
 */
@Composable
fun RealTimeSatelliteMapDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    onNavigateToSkyPointer: ((Float, Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Engine states
    val satellites by RealTimeSatelliteTrackingEngine.trackedSatellites.collectAsState()
    val selectedSat by RealTimeSatelliteTrackingEngine.selectedSatellite.collectAsState()
    val activeCategory by RealTimeSatelliteTrackingEngine.selectedCategory.collectAsState()
    val simSpeed by RealTimeSatelliteTrackingEngine.simulationSpeed.collectAsState()
    val isSimRunning by RealTimeSatelliteTrackingEngine.isSimulationRunning.collectAsState()
    val isSyncingTle by RealTimeSatelliteTrackingEngine.isSyncingTle.collectAsState()
    val syncStatusMsg by RealTimeSatelliteTrackingEngine.syncStatusMessage.collectAsState()
    val lastSyncTime by RealTimeSatelliteTrackingEngine.lastSyncTimeUtc.collectAsState()
    val solarSubPoint by RealTimeSatelliteTrackingEngine.solarSubPoint.collectAsState()
    val groundStation by RealTimeSatelliteTrackingEngine.groundStation.collectAsState()

    // Map display settings
    var showGroundTracks by remember { mutableStateOf(true) }
    var showFootprintCircles by remember { mutableStateOf(true) }
    var showSolarTerminator by remember { mutableStateOf(true) }
    var showCoordGrid by remember { mutableStateOf(true) }
    var followSelectedSat by remember { mutableStateOf(false) }

    // Map Viewport Transformations
    var zoomLevel by remember { mutableFloatStateOf(1.0f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }

    // Filter satellites based on category
    val filteredSatellites = remember(satellites, activeCategory) {
        if (activeCategory == SatelliteCategory.ALL) {
            satellites
        } else {
            satellites.filter { it.category == activeCategory }
        }
    }

    // Auto-center on selected satellite if follow mode is active
    LaunchedEffect(selectedSat?.currentLat, selectedSat?.currentLon, followSelectedSat) {
        if (followSelectedSat && selectedSat != null) {
            val sat = selectedSat!!
            // Normalized to canvas pan
            panOffsetX = (-sat.currentLon / 180f * 300f * zoomLevel).toFloat().coerceIn(-600f, 600f)
            panOffsetY = (sat.currentLat / 90f * 150f * zoomLevel).toFloat().coerceIn(-400f, 400f)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("real_time_satellite_map_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. MASTER HEADER & TLE SYNC STATUS
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.2.dp, NeonCyan)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(NeonCyan.copy(alpha = 0.12f), CyberDarkSurface, CyberBlack)
                            )
                        )
                        .padding(12.dp),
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
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "GLOBAL ORBITAL TRACKING MATRIX",
                                    color = NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "WGS84 SGP4/KEPLERIAN EPHEMERIS PROPAGATOR",
                                    color = CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Sync TLE Button
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    RealTimeSatelliteTrackingEngine.fetchLiveOrbitalTleData()
                                    Toast.makeText(context, "Orbital TLE ephemeris synchronized", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !isSyncingTle,
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("btn_sync_tle"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSyncingTle) CyberCardBorder else NeonCyan
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            if (isSyncingTle) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = NeonCyan,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SYNCING...", color = CyberTextPrimary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Sync",
                                    tint = CyberBlack,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SYNC TLE", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }

                    // Telemetry Status Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberBlack.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .border(0.8.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = syncStatusMsg,
                            color = if (isSyncingTle) NeonAmber else NeonEmerald,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "TIME: $lastSyncTime",
                            color = CyberTextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 2. INTERACTIVE SATELLITE MAP CANVAS
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CyberBlack,
                border = BorderStroke(1.2.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    // Map Controls HUD Ribbon
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Zoom Out
                            IconButton(
                                onClick = { zoomLevel = (zoomLevel - 0.25f).coerceAtLeast(1.0f) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(CyberDarkSurface, CircleShape)
                                    .border(0.8.dp, CyberCardBorder, CircleShape)
                                    .testTag("btn_zoom_out")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = NeonCyan, modifier = Modifier.size(14.dp))
                            }

                            // Zoom In
                            IconButton(
                                onClick = { zoomLevel = (zoomLevel + 0.25f).coerceAtMost(3.5f) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(CyberDarkSurface, CircleShape)
                                    .border(0.8.dp, CyberCardBorder, CircleShape)
                                    .testTag("btn_zoom_in")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = NeonCyan, modifier = Modifier.size(14.dp))
                            }

                            // Reset View
                            IconButton(
                                onClick = {
                                    zoomLevel = 1.0f
                                    panOffsetX = 0f
                                    panOffsetY = 0f
                                    followSelectedSat = false
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(CyberDarkSurface, CircleShape)
                                    .border(0.8.dp, CyberCardBorder, CircleShape)
                            ) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset", tint = CyberTextSecondary, modifier = Modifier.size(14.dp))
                            }

                            // Center on User GPS
                            IconButton(
                                onClick = {
                                    followSelectedSat = false
                                    panOffsetX = (-groundStation.longitude / 180f * 300f * zoomLevel).toFloat().coerceIn(-600f, 600f)
                                    panOffsetY = (groundStation.latitude / 90f * 150f * zoomLevel).toFloat().coerceIn(-400f, 400f)
                                    Toast.makeText(context, "Centered on Ground Station (${String.format(Locale.US, "%.2f°N, %.2f°E", groundStation.latitude, groundStation.longitude)})", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(CyberDarkSurface, CircleShape)
                                    .border(0.8.dp, NeonEmerald.copy(alpha = 0.5f), CircleShape)
                                    .testTag("btn_center_gps")
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = "My GPS", tint = NeonEmerald, modifier = Modifier.size(14.dp))
                            }
                        }

                        // Follow Satellite Toggle
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (selectedSat != null) {
                                        followSelectedSat = !followSelectedSat
                                    } else {
                                        Toast.makeText(context, "Select a satellite first", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .testTag("btn_follow_sat"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (followSelectedSat) NeonAmber.copy(alpha = 0.2f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (followSelectedSat) NeonAmber else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (followSelectedSat) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = if (followSelectedSat) NeonAmber else CyberTextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (followSelectedSat) "FOLLOW SAT" else "FREE CAM",
                                    color = if (followSelectedSat) NeonAmber else CyberTextSecondary,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Simulation Play/Pause & Speed Chip
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { RealTimeSatelliteTrackingEngine.toggleSimulation() }
                                .testTag("btn_sim_toggle"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSimRunning) NeonEmerald.copy(alpha = 0.18f) else NeonCoral.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, if (isSimRunning) NeonEmerald else NeonCoral)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSimRunning) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = if (isSimRunning) NeonEmerald else NeonCoral,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${simSpeed}x ${if (isSimRunning) "ACTIVE" else "PAUSED"}",
                                    color = if (isSimRunning) NeonEmerald else NeonCoral,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Map Surface Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF040810))
                            .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                    ) {
                        SatelliteMapCanvas(
                            satellites = filteredSatellites,
                            selectedSat = selectedSat,
                            groundStation = groundStation,
                            solarSubPoint = solarSubPoint,
                            showGroundTracks = showGroundTracks,
                            showFootprintCircles = showFootprintCircles,
                            showSolarTerminator = showSolarTerminator,
                            showCoordGrid = showCoordGrid,
                            zoom = zoomLevel,
                            panX = panOffsetX,
                            panY = panOffsetY,
                            onPanChanged = { dx, dy ->
                                if (!followSelectedSat) {
                                    panOffsetX = (panOffsetX + dx).coerceIn(-600f, 600f)
                                    panOffsetY = (panOffsetY + dy).coerceIn(-400f, 400f)
                                }
                            },
                            onSatelliteTapped = { sat ->
                                RealTimeSatelliteTrackingEngine.selectSatellite(sat)
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top-Left Legend HUD Overlay
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .background(CyberBlack.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                .border(0.6.dp, CyberCardBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "TRACKED TARGETS: ${filteredSatellites.size}",
                                color = NeonCyan,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            val losCount = filteredSatellites.count { it.isInDirectLos }
                            Text(
                                text = "IN DIRECT LOS: $losCount SATELLITES",
                                color = if (losCount > 0) NeonEmerald else CyberTextSecondary,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Bottom-Right Coordinate Pointer HUD
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .background(CyberBlack.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                .border(0.6.dp, CyberCardBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "EQUIRECTANGULAR WGS84",
                                color = CyberTextSecondary,
                                fontSize = 7.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            if (selectedSat != null) {
                                Text(
                                    text = "${selectedSat!!.name.take(15)}: ${String.format(Locale.US, "%.1f°N %.1f°E", selectedSat!!.currentLat, selectedSat!!.currentLon)}",
                                    color = NeonAmber,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Map Layer Chips Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MapLayerFilterChip("Tracks", showGroundTracks, { showGroundTracks = !showGroundTracks })
                        MapLayerFilterChip("Footprint", showFootprintCircles, { showFootprintCircles = !showFootprintCircles })
                        MapLayerFilterChip("Day/Night", showSolarTerminator, { showSolarTerminator = !showSolarTerminator })
                        MapLayerFilterChip("Grid", showCoordGrid, { showCoordGrid = !showCoordGrid })
                    }
                }
            }
        }

        // 3. SIMULATION SPEED CHIPS
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PROPAGATION TIME WARP:",
                        color = CyberTextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1, 5, 15, 60, 300).forEach { speed ->
                            val isSelected = simSpeed == speed
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { RealTimeSatelliteTrackingEngine.setSimulationSpeed(speed) }
                                    .testTag("speed_${speed}x"),
                                shape = RoundedCornerShape(4.dp),
                                color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else CyberBlack,
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                            ) {
                                Text(
                                    text = "${speed}x",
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

        // 4. CONSTELLATION CATEGORY SELECTOR CHIPS
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "TARGET CONSTELLATION FILTER",
                    color = NeonCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SatelliteCategory.entries.toTypedArray()) { cat ->
                        val isSelected = activeCategory == cat
                        val badgeColor = Color(cat.badgeColorHex)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { RealTimeSatelliteTrackingEngine.selectCategory(cat) }
                                .testTag("cat_chip_${cat.name}"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) badgeColor.copy(alpha = 0.2f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) badgeColor else CyberCardBorder)
                        ) {
                            Text(
                                text = cat.label,
                                color = if (isSelected) badgeColor else CyberTextSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. QUICK SATELLITE SELECTION CAROUSEL
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ACTIVE SATELLITE ROSTER (${filteredSatellites.size})",
                    color = CyberTextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filteredSatellites) { sat ->
                        val isSelected = selectedSat?.noradId == sat.noradId
                        val categoryColor = Color(sat.category.badgeColorHex)

                        Surface(
                            modifier = Modifier
                                .width(200.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { RealTimeSatelliteTrackingEngine.selectSatellite(sat) }
                                .testTag("sat_roster_card_${sat.noradId}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) categoryColor.copy(alpha = 0.15f) else CyberDarkSurface,
                            border = BorderStroke(1.2.dp, if (isSelected) categoryColor else CyberCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sat.name,
                                        color = if (isSelected) categoryColor else CyberTextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (sat.isInDirectLos) {
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = NeonEmerald.copy(alpha = 0.2f),
                                            border = BorderStroke(0.6.dp, NeonEmerald)
                                        ) {
                                            Text(
                                                text = "IN LOS",
                                                color = NeonEmerald,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "NORAD #${sat.noradId} • ${sat.country}",
                                    color = CyberTextSecondary,
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "ALT: ${sat.altitudeKm.toInt()} km",
                                        color = NeonCyan,
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "VEL: ${String.format(Locale.US, "%.2f", sat.velocityKmS)} km/s",
                                        color = NeonAmber,
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Text(
                                    text = "ELEV: ${String.format(Locale.US, "%.1f°", sat.observerElevationDeg)} | AZ: ${sat.observerAzimuthDeg.toInt()}°",
                                    color = if (sat.isInDirectLos) NeonEmerald else CyberTextSecondary,
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. SELECTED SATELLITE FULL TELEMETRY DOSSIER
        if (selectedSat != null) {
            item {
                val sat = selectedSat!!
                val catColor = Color(sat.category.badgeColorHex)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_sat_dossier"),
                    shape = RoundedCornerShape(12.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.5.dp, catColor)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Title Bar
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
                                    imageVector = Icons.Default.Sensors,
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "TARGET DOSSIER: ${sat.name}",
                                    color = catColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            IconButton(
                                onClick = { RealTimeSatelliteTrackingEngine.selectSatellite(null) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Deselect",
                                    tint = CyberTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Real-Time Coordinates Ribbon
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, catColor.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("SUB-SATELLITE LATITUDE", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                    Text("${String.format(Locale.US, "%.4f", sat.currentLat)}°", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("SUB-SATELLITE LONGITUDE", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                    Text("${String.format(Locale.US, "%.4f", sat.currentLon)}°", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("ORBITAL ALTITUDE", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                    Text("${sat.altitudeKm.toInt()} km", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        // Observer Slant Range & Geometry Grid
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "OBSERVER GROUND STATION VECTORS (${groundStation.stationName}):",
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                DossierDataRow("Line-of-Sight Visibility:", if (sat.isInDirectLos) "ACQUIRED • IN DIRECT VIEW" else "OCCULTED • BELOW HORIZON", if (sat.isInDirectLos) NeonEmerald else CyberTextSecondary)
                                DossierDataRow("Elevation from Ground Zero:", "${String.format(Locale.US, "%.2f", sat.observerElevationDeg)}°", if (sat.isInDirectLos) NeonEmerald else CyberTextSecondary)
                                DossierDataRow("Azimuth Bearing:", "${String.format(Locale.US, "%.1f", sat.observerAzimuthDeg)}° (${getCompassSector(sat.observerAzimuthDeg)})", NeonCyan)
                                DossierDataRow("Slant Range Distance:", "${sat.observerRangeKm.toInt()} km", CyberTextPrimary)
                                DossierDataRow("Doppler Frequency Shift:", "${sat.dopplerShiftHz} Hz", if (abs(sat.dopplerShiftHz) > 2000) NeonAmber else CyberTextSecondary)
                                DossierDataRow("Next Observer Pass:", sat.nextPassAosEstimate, NeonAmber)
                            }
                        }

                        // Orbital Elements & Physics
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ORBITAL MECHANICS & KEPLERIAN ELEMENTS:",
                                    color = NeonCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                DossierDataRow("Orbital Period:", "${String.format(Locale.US, "%.1f", sat.orbitalPeriodMinutes)} minutes (${String.format(Locale.US, "%.2f", sat.meanMotionRevPerDay)} revs/day)", CyberTextPrimary)
                                DossierDataRow("Orbital Velocity:", "${String.format(Locale.US, "%.3f", sat.velocityKmS)} km/s (${(sat.velocityKmS * 3600).toInt()} km/h)", NeonAmber)
                                DossierDataRow("Orbital Inclination:", "${String.format(Locale.US, "%.4f", sat.inclinationDeg)}°", CyberTextPrimary)
                                DossierDataRow("Eccentricity:", "${sat.eccentricity}", CyberTextSecondary)
                                DossierDataRow("Coverage Footprint Radius:", "${sat.footprintRadiusKm.toInt()} km (Area: ${(PI * sat.footprintRadiusKm * sat.footprintRadiusKm / 1e6).toInt()}M km²)", NeonCyan)
                                DossierDataRow("Country / Space Agency:", sat.country, CyberTextPrimary)
                                DossierDataRow("NORAD Catalog ID:", "#${sat.noradId} (COSPAR ${sat.internationalDesignator})", CyberTextPrimary)
                            }
                        }

                        // Radio & Transponder Payload
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "RADIO PAYLOAD & TRANSPONDER SPECIFICATIONS:",
                                    color = NeonPurple,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                DossierDataRow("Downlink Frequency:", sat.downlinkMhz, NeonEmerald)
                                DossierDataRow("Uplink Frequency:", sat.uplinkMhz, CyberTextPrimary)
                                DossierDataRow("RF Transponder Mode:", sat.transponderMode, CyberTextSecondary)
                            }
                        }

                        // Raw Two-Line Element (TLE) Box with Copy Action
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF03060C),
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "NORAD TWO-LINE ELEMENT SET (TLE)",
                                        color = CyberTextSecondary,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    Button(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("Satellite TLE", "${sat.name}\n${sat.tleLine1}\n${sat.tleLine2}")
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "Copied TLE for ${sat.name}", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.height(24.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                        border = BorderStroke(0.8.dp, NeonCyan),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = NeonCyan, modifier = Modifier.size(11.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("COPY TLE", color = NeonCyan, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }

                                Text(
                                    text = "${sat.name}\n${sat.tleLine1}\n${sat.tleLine2}",
                                    color = NeonCyan,
                                    fontSize = 7.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 11.sp
                                )
                            }
                        }

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    followSelectedSat = true
                                    Toast.makeText(context, "Target Lock Engaged: Tracking ${sat.name}", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                            ) {
                                Icon(Icons.Default.GpsFixed, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("LOCK TARGET ON MAP", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }

                            if (onNavigateToSkyPointer != null) {
                                Button(
                                    onClick = {
                                        onNavigateToSkyPointer(sat.observerAzimuthDeg, sat.observerElevationDeg)
                                    },
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .height(38.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                    border = BorderStroke(1.dp, NeonEmerald)
                                ) {
                                    Icon(Icons.Default.Explore, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("AR SKY POINTER", color = NeonEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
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
private fun MapLayerFilterChip(
    label: String,
    isActive: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onToggle() },
        shape = RoundedCornerShape(4.dp),
        color = if (isActive) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
        border = BorderStroke(0.8.dp, if (isActive) NeonCyan else CyberCardBorder)
    ) {
        Text(
            text = "$label: ${if (isActive) "ON" else "OFF"}",
            color = if (isActive) NeonCyan else CyberTextSecondary,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun DossierDataRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CyberTextSecondary,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

private fun getCompassSector(azimDeg: Float): String {
    val norm = (azimDeg % 360f + 360f) % 360f
    return when {
        norm >= 337.5 || norm < 22.5 -> "N"
        norm < 67.5 -> "NE"
        norm < 112.5 -> "E"
        norm < 157.5 -> "SE"
        norm < 202.5 -> "S"
        norm < 247.5 -> "SW"
        norm < 292.5 -> "W"
        else -> "NW"
    }
}

/**
 * Custom High-Precision 2D Canvas rendering the Equirectangular World Map,
 * Continents, Solar Terminator Curve, Ground Tracks, Radio Footprints, and Satellites.
 */
@Composable
private fun SatelliteMapCanvas(
    satellites: List<TrackedOrbitalSatellite>,
    selectedSat: TrackedOrbitalSatellite?,
    groundStation: com.example.system.satellite.GroundStationCoords,
    solarSubPoint: Pair<Double, Double>,
    showGroundTracks: Boolean,
    showFootprintCircles: Boolean,
    showSolarTerminator: Boolean,
    showCoordGrid: Boolean,
    zoom: Float,
    panX: Float,
    panY: Float,
    onPanChanged: (Float, Float) -> Unit,
    onSatelliteTapped: (TrackedOrbitalSatellite) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "sat_map_anim")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_anim"
    )

    Canvas(
        modifier = modifier
            .pointerInput(satellites, zoom, panX, panY) {
                detectTapGestures { tapOffset ->
                    val mapWidth = size.width
                    val mapHeight = size.height
                    val centerX = mapWidth / 2f + panX
                    val centerY = mapHeight / 2f + panY

                    var closestSat: TrackedOrbitalSatellite? = null
                    var minDist = Float.MAX_VALUE

                    for (sat in satellites) {
                        val pxX = centerX + (sat.currentLon / 180f).toFloat() * (mapWidth / 2f) * zoom
                        val pxY = centerY - (sat.currentLat / 90f).toFloat() * (mapHeight / 2f) * zoom

                        val dist = sqrt((tapOffset.x - pxX).pow(2) + (tapOffset.y - pxY).pow(2))
                        if (dist < 28.dp.toPx() && dist < minDist) {
                            closestSat = sat
                            minDist = dist
                        }
                    }

                    closestSat?.let { onSatelliteTapped(it) }
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, _, _ ->
                    onPanChanged(pan.x, pan.y)
                }
            }
    ) {
        val mapWidth = size.width
        val mapHeight = size.height
        val centerX = mapWidth / 2f + panX
        val centerY = mapHeight / 2f + panY

        // 1. Ocean Background Grid
        drawRect(color = Color(0xFF030712))

        // 2. Draw World Continents
        drawWorldContinents(centerX, centerY, mapWidth, mapHeight, zoom)

        // 3. Draw Coordinate Grid (Equator, Prime Meridian, Parallels)
        if (showCoordGrid) {
            drawCoordinateGrid(centerX, centerY, mapWidth, mapHeight, zoom, textMeasurer)
        }

        // 4. Draw Day/Night Solar Terminator
        if (showSolarTerminator) {
            drawSolarTerminator(centerX, centerY, mapWidth, mapHeight, zoom, solarSubPoint)
        }

        // 5. Draw Ground Station (Observer GPS location)
        val obsX = centerX + (groundStation.longitude / 180.0).toFloat() * (mapWidth / 2f) * zoom
        val obsY = centerY - (groundStation.latitude / 90.0).toFloat() * (mapHeight / 2f) * zoom

        // Ground station blip with pulsing radar wave
        drawCircle(
            color = NeonEmerald.copy(alpha = 0.25f * (1f - pulsePhase)),
            radius = 12.dp.toPx() * (1f + pulsePhase),
            center = Offset(obsX, obsY)
        )
        drawCircle(
            color = NeonEmerald,
            radius = 3.5.dp.toPx(),
            center = Offset(obsX, obsY)
        )
        // Crosshairs on ground station
        drawLine(
            color = NeonEmerald.copy(alpha = 0.6f),
            start = Offset(obsX - 7.dp.toPx(), obsY),
            end = Offset(obsX + 7.dp.toPx(), obsY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = NeonEmerald.copy(alpha = 0.6f),
            start = Offset(obsX, obsY - 7.dp.toPx()),
            end = Offset(obsX, obsY + 7.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        // 6. Draw Satellites & Selected Ground Track
        for (sat in satellites) {
            val isSelected = selectedSat?.noradId == sat.noradId
            val satColor = Color(sat.category.badgeColorHex)

            val satX = centerX + (sat.currentLon / 180.0).toFloat() * (mapWidth / 2f) * zoom
            val satY = centerY - (sat.currentLat / 90.0).toFloat() * (mapHeight / 2f) * zoom

            // Draw Ground Footprint Circle
            if (showFootprintCircles && (isSelected || sat.isInDirectLos || zoom > 1.4f)) {
                // Footprint radius in degrees of Earth arc: alpha = footprintRadiusKm / EarthRadius * (180/pi)
                val alphaDeg = (sat.footprintRadiusKm / 6371.0) * (180.0 / PI)
                val fpRadiusPx = (alphaDeg / 180.0).toFloat() * (mapWidth / 2f) * zoom

                drawCircle(
                    color = satColor.copy(alpha = if (isSelected) 0.12f else 0.05f),
                    radius = fpRadiusPx,
                    center = Offset(satX, satY)
                )
                drawCircle(
                    color = satColor.copy(alpha = if (isSelected) 0.5f else 0.2f),
                    radius = fpRadiusPx,
                    center = Offset(satX, satY),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Draw Ground Track Ribbon if selected or tracks enabled
            if (showGroundTracks && (isSelected || sat.isInDirectLos)) {
                drawGroundTrackRibbon(
                    trackPoints = sat.groundTrack,
                    centerX = centerX,
                    centerY = centerY,
                    mapWidth = mapWidth,
                    mapHeight = mapHeight,
                    zoom = zoom,
                    color = satColor.copy(alpha = if (isSelected) 0.85f else 0.4f)
                )
            }

            // Draw Direct Line-of-Sight Laser Beam to Ground Station if in view
            if (sat.isInDirectLos) {
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(NeonEmerald, satColor)
                    ),
                    start = Offset(obsX, obsY),
                    end = Offset(satX, satY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), pulsePhase * 18f)
                )
            }

            // Draw Satellite Marker on Map
            val baseRadius = if (isSelected) 6.dp.toPx() else 4.dp.toPx()
            drawCircle(
                color = satColor.copy(alpha = 0.35f),
                radius = baseRadius * 1.8f,
                center = Offset(satX, satY)
            )
            drawCircle(
                color = satColor,
                radius = baseRadius,
                center = Offset(satX, satY)
            )
            drawCircle(
                color = Color.White,
                radius = 1.5.dp.toPx(),
                center = Offset(satX, satY)
            )

            // Draw Selected Satellite Reticle & Direction of Flight Arrow
            if (isSelected) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = baseRadius * 2.8f,
                    center = Offset(satX, satY),
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                )

                // Name label above satellite
                drawText(
                    textMeasurer = textMeasurer,
                    text = "${sat.name} [${sat.altitudeKm.toInt()}km]",
                    topLeft = Offset(satX - 35.dp.toPx(), satY - 18.dp.toPx()),
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        background = CyberBlack.copy(alpha = 0.75f)
                    )
                )
            }
        }
    }
}

/**
 * Renders vector continent polygons on the equirectangular projection map.
 */
private fun DrawScope.drawWorldContinents(
    centerX: Float,
    centerY: Float,
    mapWidth: Float,
    mapHeight: Float,
    zoom: Float
) {
    val continentColor = Color(0xFF0F1B2B)
    val coastColor = NeonCyan.copy(alpha = 0.28f)

    // Simplified equirectangular continent polygon vertices: (lat, lon)
    val continents = listOf(
        // North America
        listOf(
            70.0 to -160.0, 72.0 to -130.0, 68.0 to -90.0, 58.0 to -60.0,
            46.0 to -52.0, 30.0 to -80.0, 25.0 to -80.0, 18.0 to -95.0,
            10.0 to -80.0, 8.0 to -78.0, 16.0 to -94.0, 22.0 to -105.0,
            32.0 to -118.0, 48.0 to -125.0, 60.0 to -140.0, 65.0 to -168.0
        ),
        // South America
        listOf(
            11.0 to -74.0, 5.0 to -52.0, -5.0 to -35.0, -22.0 to -40.0,
            -35.0 to -55.0, -54.0 to -68.0, -50.0 to -75.0, -35.0 to -72.0,
            -18.0 to -70.0, -5.0 to -80.0, 8.0 to -78.0
        ),
        // Eurasia
        listOf(
            72.0 to 175.0, 70.0 to 140.0, 72.0 to 80.0, 70.0 to 30.0,
            60.0 to 5.0, 48.0 to -5.0, 36.0 to -8.0, 36.0 to 35.0,
            30.0 to 50.0, 24.0 to 60.0, 10.0 to 76.0, 22.0 to 90.0,
            10.0 to 104.0, 1.0 to 104.0, 20.0 to 110.0, 32.0 to 122.0,
            40.0 to 128.0, 60.0 to 140.0, 66.0 to 170.0
        ),
        // Africa
        listOf(
            36.0 to -6.0, 32.0 to 32.0, 12.0 to 44.0, -12.0 to 40.0,
            -34.0 to 20.0, -32.0 to 16.0, -5.0 to 12.0, 5.0 to 0.0,
            5.0 to -10.0, 15.0 to -17.0, 28.0 to -12.0
        ),
        // Australia
        listOf(
            -12.0 to 132.0, -16.0 to 146.0, -28.0 to 153.0, -38.0 to 148.0,
            -36.0 to 138.0, -32.0 to 116.0, -22.0 to 114.0, -16.0 to 124.0
        ),
        // Antarctica
        listOf(
            -68.0 to -180.0, -66.0 to -120.0, -64.0 to -60.0, -68.0 to 0.0,
            -66.0 to 60.0, -64.0 to 120.0, -68.0 to 180.0, -85.0 to 180.0,
            -85.0 to -180.0
        )
    )

    for (poly in continents) {
        val path = Path()
        var isFirst = true
        for ((lat, lon) in poly) {
            val px = centerX + (lon / 180.0).toFloat() * (mapWidth / 2f) * zoom
            val py = centerY - (lat / 90.0).toFloat() * (mapHeight / 2f) * zoom
            if (isFirst) {
                path.moveTo(px, py)
                isFirst = false
            } else {
                path.lineTo(px, py)
            }
        }
        path.close()
        drawPath(path, color = continentColor, style = Fill)
        drawPath(path, color = coastColor, style = Stroke(width = 1.dp.toPx()))
    }
}

/**
 * Draws latitude/longitude coordinate grid lines.
 */
private fun DrawScope.drawCoordinateGrid(
    centerX: Float,
    centerY: Float,
    mapWidth: Float,
    mapHeight: Float,
    zoom: Float,
    textMeasurer: TextMeasurer
) {
    val gridColor = NeonCyan.copy(alpha = 0.14f)
    val equatorColor = NeonCyan.copy(alpha = 0.38f)

    // Parallels: -60, -30, 0 (Equator), +30, +60
    for (lat in listOf(-60.0, -30.0, 0.0, 30.0, 60.0)) {
        val y = centerY - (lat / 90.0).toFloat() * (mapHeight / 2f) * zoom
        val isEquator = lat == 0.0
        drawLine(
            color = if (isEquator) equatorColor else gridColor,
            start = Offset(0f, y),
            end = Offset(mapWidth, y),
            strokeWidth = if (isEquator) 1.2.dp.toPx() else 0.8.dp.toPx(),
            pathEffect = if (isEquator) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
        )
    }

    // Meridians: -120, -60, 0 (Prime), +60, +120
    for (lon in listOf(-120.0, -60.0, 0.0, 60.0, 120.0)) {
        val x = centerX + (lon / 180.0).toFloat() * (mapWidth / 2f) * zoom
        val isPrime = lon == 0.0
        drawLine(
            color = if (isPrime) equatorColor else gridColor,
            start = Offset(x, 0f),
            end = Offset(x, mapHeight),
            strokeWidth = if (isPrime) 1.2.dp.toPx() else 0.8.dp.toPx(),
            pathEffect = if (isPrime) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
        )
    }
}

/**
 * Draws the solar terminator day/night illumination shadow on Earth.
 */
private fun DrawScope.drawSolarTerminator(
    centerX: Float,
    centerY: Float,
    mapWidth: Float,
    mapHeight: Float,
    zoom: Float,
    solarSubPoint: Pair<Double, Double>
) {
    val (solarLat, solarLon) = solarSubPoint
    val path = Path()
    var isFirst = true

    // Compute terminator curve across longitudes:
    // tan(phi_term) = -cos(lon - solarLon) / tan(solarLat)
    val tanSolarLat = tan(Math.toRadians(solarLat.coerceIn(-23.4, 23.4)))
    val stepDeg = 6.0

    var lon = -180.0
    while (lon <= 180.0) {
        val deltaLonRad = Math.toRadians(lon - solarLon)
        val termLatRad = if (abs(tanSolarLat) > 1e-4) {
            atan(-cos(deltaLonRad) / tanSolarLat)
        } else {
            0.0
        }
        val termLatDeg = Math.toDegrees(termLatRad).coerceIn(-85.0, 85.0)

        val px = centerX + (lon / 180.0).toFloat() * (mapWidth / 2f) * zoom
        val py = centerY - (termLatDeg / 90.0).toFloat() * (mapHeight / 2f) * zoom

        if (isFirst) {
            path.moveTo(px, py)
            isFirst = false
        } else {
            path.lineTo(px, py)
        }
        lon += stepDeg
    }

    // Draw twilight border line
    drawPath(
        path = path,
        color = NeonAmber.copy(alpha = 0.35f),
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
    )

    // Subsolar point marker (Sun icon indicator)
    val sunX = centerX + (solarLon / 180.0).toFloat() * (mapWidth / 2f) * zoom
    val sunY = centerY - (solarLat / 90.0).toFloat() * (mapHeight / 2f) * zoom
    drawCircle(
        color = NeonAmber.copy(alpha = 0.35f),
        radius = 8.dp.toPx(),
        center = Offset(sunX, sunY)
    )
    drawCircle(
        color = NeonAmber,
        radius = 3.5.dp.toPx(),
        center = Offset(sunX, sunY)
    )
}

/**
 * Draws the smooth ground track ribbon for past and future orbit passes.
 */
private fun DrawScope.drawGroundTrackRibbon(
    trackPoints: List<com.example.system.satellite.GroundTrackPoint>,
    centerX: Float,
    centerY: Float,
    mapWidth: Float,
    mapHeight: Float,
    zoom: Float,
    color: Color
) {
    if (trackPoints.size < 2) return

    var lastLon = trackPoints[0].longitude
    var currentPath = Path()
    var isPathStarted = false

    for (pt in trackPoints) {
        // If track crosses the date line (-180 / +180 deg), break the path to prevent horizontal wrap lines
        if (abs(pt.longitude - lastLon) > 180.0) {
            if (isPathStarted) {
                drawPath(currentPath, color = color, style = Stroke(width = 1.5.dp.toPx()))
                currentPath = Path()
                isPathStarted = false
            }
        }

        val px = centerX + (pt.longitude / 180.0).toFloat() * (mapWidth / 2f) * zoom
        val py = centerY - (pt.latitude / 90.0).toFloat() * (mapHeight / 2f) * zoom

        if (!isPathStarted) {
            currentPath.moveTo(px, py)
            isPathStarted = true
        } else {
            currentPath.lineTo(px, py)
        }
        lastLon = pt.longitude
    }

    if (isPathStarted) {
        drawPath(currentPath, color = color, style = Stroke(width = 1.5.dp.toPx()))
    }
}
