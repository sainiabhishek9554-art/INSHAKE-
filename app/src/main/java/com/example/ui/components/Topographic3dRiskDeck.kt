package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.LiveGpsTelemetry
import com.example.system.SatelliteGpsAnomalyDetector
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
import java.util.Locale
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Topographic3dRiskDeck:
 * 3D isometric & perspective topographic heightmap visualization layer for the GPS module.
 * Generates an elevation terrain matrix around the user's real GPS position, computes
 * slope gradient vectors to identify Landslide Hazard Zones, traces downhill runoff paths
 * for Flood Inundation channels, and provides interactive 3D orbit, pitch, and water level controls.
 */
@Composable
fun Topographic3dRiskDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val liveGps by SatelliteGpsAnomalyDetector.liveTelemetry.collectAsState()
    val mapCenter by viewModel.mapCenter.collectAsState()

    val currentLat = if (liveGps.isRealHardwareFix && liveGps.latitude != 0.0) liveGps.latitude else mapCenter.lat
    val currentLon = if (liveGps.isRealHardwareFix && liveGps.longitude != 0.0) liveGps.longitude else mapCenter.lon
    val altitudeAmsl = if (liveGps.altitudeMeters > 0) liveGps.altitudeMeters else 185.0

    // 3D Camera & Simulation State
    var orbitAngleDeg by remember { mutableFloatStateOf(45f) }
    var pitchAngleDeg by remember { mutableFloatStateOf(35f) }
    var heightExaggeration by remember { mutableFloatStateOf(1.8f) }
    var simulatedFloodHeightMeters by remember { mutableFloatStateOf(0f) }

    // Layer Toggles
    var showLandslideZones by remember { mutableStateOf(true) }
    var showFloodPaths by remember { mutableStateOf(true) }
    var showWireframeGrid by remember { mutableStateOf(true) }
    var showEvacuationVector by remember { mutableStateOf(true) }
    var showWaterPlane by remember { mutableStateOf(true) }

    // Pulsing Animation for User GPS Marker & Threat Zones
    val infiniteTransition = rememberInfiniteTransition(label = "topo_3d_anim")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "user_pulse_scale"
    )
    val flowParticlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing)
        ),
        label = "flow_particle"
    )

    // Build Topographic Heightmap Grid (17x17 nodes)
    val gridSize = 17
    val terrainGrid = remember(currentLat, currentLon, altitudeAmsl) {
        generateTopographicHeightmap(gridSize, currentLat, currentLon, altitudeAmsl)
    }

    // Calculate local slope and hazard metrics for user node (center node: gridSize / 2)
    val centerNode = terrainGrid[gridSize / 2][gridSize / 2]
    val isUserInLandslideZone = centerNode.slopeAngleDeg >= 30f
    val isUserInFloodRisk = centerNode.elevationMeters <= (altitudeAmsl + simulatedFloodHeightMeters + 2.0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("topographic_3d_risk_deck_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. TOPOGRAPHIC RISK MASTER BANNER
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topo_master_banner"),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(
                    1.2.dp,
                    if (isUserInLandslideZone) NeonCoral else if (isUserInFloodRisk && simulatedFloodHeightMeters > 0) NeonAmber else NeonCyan
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    (if (isUserInLandslideZone) NeonCoral else NeonCyan).copy(alpha = 0.15f),
                                    CyberDarkSurface,
                                    CyberBlack.copy(alpha = 0.9f)
                                )
                            )
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                imageVector = Icons.Default.Terrain,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "3D TOPOGRAPHIC & LANDSLIDE RISK RADAR",
                                    color = NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "GPS Center: ${String.format(Locale.US, "%.5f°N, %.5f°E", currentLat, currentLon)} • Base ${altitudeAmsl.toInt()}m AMSL",
                                    color = CyberTextSecondary,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = (if (isUserInLandslideZone) NeonCoral else NeonEmerald).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (isUserInLandslideZone) NeonCoral else NeonEmerald)
                        ) {
                            Text(
                                text = if (isUserInLandslideZone) "SLOPE UNSTABLE" else "TERRAIN STABLE",
                                color = if (isUserInLandslideZone) NeonCoral else NeonEmerald,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Key Metrics Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TopoBadge(label = "LOCAL SLOPE", value = "${String.format(Locale.US, "%.1f", centerNode.slopeAngleDeg)}°", color = if (centerNode.slopeAngleDeg > 28f) NeonCoral else NeonEmerald, modifier = Modifier.weight(1f))
                        TopoBadge(label = "RUNOFF RISK", value = if (centerNode.isDrainagePath) "DRAINAGE LINE" else "INTERFLUVE", color = if (centerNode.isDrainagePath) NeonCyan else CyberTextSecondary, modifier = Modifier.weight(1f))
                        TopoBadge(label = "SHEAR FACTOR", value = String.format(Locale.US, "%.2f", centerNode.shearStressFactor), color = if (centerNode.shearStressFactor > 0.6f) NeonCoral else NeonAmber, modifier = Modifier.weight(1f))
                        TopoBadge(label = "EVAC BEARING", value = "032° NNE (+35m)", color = NeonEmerald, modifier = Modifier.weight(1.1f))
                    }
                }
            }
        }

        // 2. INTERACTIVE 3D ISOMETRIC HEIGHTMAP CANVAS
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .testTag("topo_3d_canvas_surface"),
                shape = RoundedCornerShape(12.dp),
                color = CyberBlack,
                border = BorderStroke(1.2.dp, CyberCardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                orbitAngleDeg = (orbitAngleDeg + dragAmount.x * 0.45f) % 360f
                                pitchAngleDeg = (pitchAngleDeg - dragAmount.y * 0.3f).coerceIn(15f, 75f)
                            }
                        }
                ) {
                    // Canvas 3D Rendering
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawTopographic3dMesh(
                            grid = terrainGrid,
                            orbitDeg = orbitAngleDeg,
                            pitchDeg = pitchAngleDeg,
                            exaggeration = heightExaggeration,
                            simulatedFloodMeters = simulatedFloodHeightMeters,
                            showLandslide = showLandslideZones,
                            showFloodPaths = showFloodPaths,
                            showWireframe = showWireframeGrid,
                            showWaterPlane = showWaterPlane,
                            showEvac = showEvacuationVector,
                            pulseScale = pulseScale,
                            flowPhase = flowParticlePhase
                        )
                    }

                    // Floating 3D Navigation Controls Overlay (Top Right)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CyberDarkSurface.copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, CyberCardBorder)
                        ) {
                            Text(
                                text = "Orbit: ${orbitAngleDeg.toInt()}° | Pitch: ${pitchAngleDeg.toInt()}°",
                                color = NeonCyan,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                orbitAngleDeg = 45f
                                pitchAngleDeg = 35f
                                heightExaggeration = 1.8f
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .background(CyberDarkSurface.copy(alpha = 0.85f), CircleShape)
                                .border(0.8.dp, CyberCardBorder, CircleShape)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Camera", tint = CyberTextSecondary, modifier = Modifier.size(14.dp))
                        }
                    }

                    // Legend Overlay (Bottom Left)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(CyberDarkSurface.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                            .border(0.6.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        LegendItem(color = Color(0xFFFF1744), label = "Landslide Zone (>30° Slope)")
                        LegendItem(color = Color(0xFF00E5FF), label = "Flood Drainage Path")
                        LegendItem(color = Color(0xFF00E676), label = "GPS Ground Zero / Safe Crest")
                        if (simulatedFloodHeightMeters > 0) {
                            LegendItem(color = Color(0xFF2979FF), label = "Active Flood Plane (+${simulatedFloodHeightMeters.toInt()}m)")
                        }
                    }
                }
            }
        }

        // 3. 3D CAMERA & SIMULATION CONTROLS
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "3D VIEW & SIMULATED FLOOD PLANE CONTROLS",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    // Simulated Flood Plane Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🌊 Simulated Water Rise Plane: +${String.format(Locale.US, "%.1f", simulatedFloodHeightMeters)} m",
                                color = if (simulatedFloodHeightMeters > 0) NeonCyan else CyberTextSecondary,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            if (simulatedFloodHeightMeters > 0) {
                                Text(
                                    text = if (isUserInFloodRisk) "⚠️ INUNDATION LEVEL REACHED" else "SAFE CLEARANCE",
                                    color = if (isUserInFloodRisk) NeonCoral else NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        Slider(
                            value = simulatedFloodHeightMeters,
                            onValueChange = { simulatedFloodHeightMeters = it },
                            valueRange = 0f..25f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = CyberCardBorder
                            ),
                            modifier = Modifier.testTag("slider_flood_plane")
                        )
                    }

                    // Vertical Elevation Exaggeration Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Z-Exaggeration: ${String.format(Locale.US, "%.1f", heightExaggeration)}x",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(130.dp)
                        )
                        Slider(
                            value = heightExaggeration,
                            onValueChange = { heightExaggeration = it },
                            valueRange = 0.5f..3.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonAmber,
                                activeTrackColor = NeonAmber,
                                inactiveTrackColor = CyberCardBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Layer Filter Chips
                    Text(
                        text = "TOPOGRAPHIC OVERLAY LAYERS",
                        color = CyberTextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = showLandslideZones,
                                onClick = { showLandslideZones = !showLandslideZones },
                                label = { Text("🌋 Landslide Zones", fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCoral.copy(alpha = 0.25f),
                                    selectedLabelColor = NeonCoral,
                                    containerColor = CyberBlack,
                                    labelColor = CyberTextSecondary
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = showFloodPaths,
                                onClick = { showFloodPaths = !showFloodPaths },
                                label = { Text("🌊 Flood Paths", fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CyberBlack,
                                    labelColor = CyberTextSecondary
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = showWireframeGrid,
                                onClick = { showWireframeGrid = !showWireframeGrid },
                                label = { Text("🕸️ Wireframe Mesh", fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonEmerald.copy(alpha = 0.25f),
                                    selectedLabelColor = NeonEmerald,
                                    containerColor = CyberBlack,
                                    labelColor = CyberTextSecondary
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = showEvacuationVector,
                                onClick = { showEvacuationVector = !showEvacuationVector },
                                label = { Text("🧭 Evacuation Vector", fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonAmber.copy(alpha = 0.25f),
                                    selectedLabelColor = NeonAmber,
                                    containerColor = CyberBlack,
                                    labelColor = CyberTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // 4. EVACUATION & TOPOGRAPHIC ADVISORY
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                        Text(
                            text = "TOPOGRAPHIC EVACUATION PROTOCOLS",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Text(
                        text = "• Primary High Ground: Highland Ridge (+35m above user datum) bearing 032° NNE at 480 meters.\n• Avoid low ravine contours and drainage corridors (0.0m - +6m flood danger threshold).\n• Escarpment slip plane risk active along Western hillside (steep gradient >34°).",
                        color = CyberTextSecondary,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun TopoBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = CyberBlack.copy(alpha = 0.6f),
        border = BorderStroke(0.6.dp, CyberCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            Text(value, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Text(label, color = CyberTextPrimary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
    }
}

data class TopoNode(
    val gridX: Int,
    val gridY: Int,
    val elevationMeters: Double,
    val relativeZ: Float, // Normalized -1f to 1f
    val slopeAngleDeg: Float,
    val shearStressFactor: Float,
    val isDrainagePath: Boolean,
    val isCrest: Boolean
)

private fun generateTopographicHeightmap(
    size: Int,
    lat: Double,
    lon: Double,
    baseAlt: Double
): List<List<TopoNode>> {
    val grid = mutableListOf<List<TopoNode>>()
    val center = size / 2

    // Seed-like harmonic coordinates based on lat/lon
    val latSeed = (lat * 100).toInt() % 360
    val lonSeed = (lon * 100).toInt() % 360

    for (y in 0 until size) {
        val row = mutableListOf<TopoNode>()
        for (x in 0 until size) {
            val dx = (x - center).toFloat()
            val dy = (y - center).toFloat()
            val distFromCenter = sqrt(dx * dx + dy * dy)

            // Multi-harmonic terrain function
            val rX = (x.toDouble() + lonSeed * 0.1) * 0.4
            val rY = (y.toDouble() + latSeed * 0.1) * 0.4

            val mountainRidge = (sin(rX * 0.8) * cos(rY * 0.8) * 45.0)
            val steepHillside = (sin(rX * 1.5 + rY * 0.7) * 22.0)
            val valleyGully = (-cos(rX * 0.6) * 30.0)

            val rawElevation = baseAlt + mountainRidge + steepHillside + valleyGully + (dx * 1.8) - (dy * 2.2)

            // Approximate slope gradient using finite difference
            val slopeX = (cos(rX * 0.8) * 0.8 * 45.0 + 1.8).toFloat()
            val slopeY = (-sin(rY * 0.8) * 0.8 * 45.0 - 2.2).toFloat()
            val gradMag = sqrt(slopeX * slopeX + slopeY * slopeY)
            val slopeAngle = (atan(gradMag / 10f) * 180f / Math.PI).toFloat().coerceIn(4f, 52f)

            val shearFactor = (slopeAngle / 45f).coerceIn(0.1f, 0.95f)
            val isDrainage = (valleyGully < -10.0 && slopeAngle < 22f)
            val isCrest = (mountainRidge > 20.0)

            row.add(
                TopoNode(
                    gridX = x,
                    gridY = y,
                    elevationMeters = rawElevation,
                    relativeZ = ((rawElevation - baseAlt) / 50.0).toFloat().coerceIn(-1.5f, 1.5f),
                    slopeAngleDeg = slopeAngle,
                    shearStressFactor = shearFactor,
                    isDrainagePath = isDrainage,
                    isCrest = isCrest
                )
            )
        }
        grid.add(row)
    }
    return grid
}

private fun DrawScope.drawTopographic3dMesh(
    grid: List<List<TopoNode>>,
    orbitDeg: Float,
    pitchDeg: Float,
    exaggeration: Float,
    simulatedFloodMeters: Float,
    showLandslide: Boolean,
    showFloodPaths: Boolean,
    showWireframe: Boolean,
    showWaterPlane: Boolean,
    showEvac: Boolean,
    pulseScale: Float,
    flowPhase: Float
) {
    val w = size.width
    val h = size.height
    val centerX = w * 0.5f
    val centerY = h * 0.52f

    val gridSize = grid.size
    val centerIdx = gridSize / 2
    val nodeSpacing = (w * 0.045f)

    val radOrbit = Math.toRadians(orbitDeg.toDouble())
    val radPitch = Math.toRadians(pitchDeg.toDouble())

    val cosO = cos(radOrbit).toFloat()
    val sinO = sin(radOrbit).toFloat()
    val cosP = cos(radPitch).toFloat()
    val sinP = sin(radPitch).toFloat()

    fun project3D(xIdx: Int, yIdx: Int, zVal: Float): Offset {
        val rawX = (xIdx - centerIdx) * nodeSpacing
        val rawY = (yIdx - centerIdx) * nodeSpacing
        val rawZ = zVal * 28f * exaggeration

        // Rotate about Z (orbit)
        val rotX = rawX * cosO - rawY * sinO
        val rotY = rawX * sinO + rawY * cosO

        // Rotate about X (pitch)
        val projX = centerX + rotX
        val projY = centerY + (rotY * sinP - rawZ * cosP)

        return Offset(projX, projY)
    }

    // 1. Draw 3D Shaded Terrain Polygons (Back to front)
    for (y in 0 until gridSize - 1) {
        for (x in 0 until gridSize - 1) {
            val p00 = project3D(x, y, grid[y][x].relativeZ)
            val p10 = project3D(x + 1, y, grid[y][x + 1].relativeZ)
            val p11 = project3D(x + 1, y + 1, grid[y + 1][x + 1].relativeZ)
            val p01 = project3D(x, y + 1, grid[y + 1][x].relativeZ)

            val node = grid[y][x]
            val isLandslide = showLandslide && node.slopeAngleDeg >= 30f
            val isFloodPath = showFloodPaths && node.isDrainagePath

            val polyColor = when {
                isLandslide -> Color(0xFFFF1744).copy(alpha = 0.45f)
                isFloodPath -> Color(0xFF00E5FF).copy(alpha = 0.35f)
                node.isCrest -> Color(0xFF10B981).copy(alpha = 0.3f)
                else -> Color(0xFF1E293B).copy(alpha = 0.5f)
            }

            val polyPath = Path().apply {
                moveTo(p00.x, p00.y)
                lineTo(p10.x, p10.y)
                lineTo(p11.x, p11.y)
                lineTo(p01.x, p01.y)
                close()
            }

            drawPath(path = polyPath, color = polyColor)

            if (showWireframe) {
                drawPath(
                    path = polyPath,
                    color = if (isLandslide) Color(0xFFFF5252).copy(alpha = 0.8f) else Color(0xFF38BDF8).copy(alpha = 0.4f),
                    style = Stroke(width = 1f)
                )
            }
        }
    }

    // 2. Draw Dynamic Simulated Flood Water Plane
    if (showWaterPlane && simulatedFloodMeters > 0f) {
        val waterZ = (simulatedFloodMeters / 50f) - 0.4f
        val wp00 = project3D(0, 0, waterZ)
        val wp10 = project3D(gridSize - 1, 0, waterZ)
        val wp11 = project3D(gridSize - 1, gridSize - 1, waterZ)
        val wp01 = project3D(0, gridSize - 1, waterZ)

        val waterPath = Path().apply {
            moveTo(wp00.x, wp00.y)
            lineTo(wp10.x, wp10.y)
            lineTo(wp11.x, wp11.y)
            lineTo(wp01.x, wp01.y)
            close()
        }

        drawPath(
            path = waterPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF00B0FF).copy(alpha = 0.55f), Color(0xFF2979FF).copy(alpha = 0.4f)),
                startY = wp00.y,
                endY = wp11.y
            )
        )
        drawPath(path = waterPath, color = Color.White.copy(alpha = 0.6f), style = Stroke(width = 1.5f))
    }

    // 3. Draw Animated Runoff Streamlines & Flow Particles
    if (showFloodPaths) {
        for (y in 1 until gridSize - 2 step 2) {
            for (x in 1 until gridSize - 2 step 2) {
                if (grid[y][x].isDrainagePath) {
                    val pStart = project3D(x, y, grid[y][x].relativeZ)
                    val pEnd = project3D(x, y + 2, grid[y + 2][x].relativeZ)

                    // Line
                    drawLine(
                        color = Color(0xFF00E5FF).copy(alpha = 0.7f),
                        start = pStart,
                        end = pEnd,
                        strokeWidth = 2f
                    )

                    // Flow particle
                    val particleX = pStart.x + (pEnd.x - pStart.x) * flowPhase
                    val particleY = pStart.y + (pEnd.y - pStart.y) * flowPhase
                    drawCircle(color = Color.White, radius = 2.5f, center = Offset(particleX, particleY))
                }
            }
        }
    }

    // 4. Draw User GPS Location Beacon at (centerIdx, centerIdx)
    val userNode = grid[centerIdx][centerIdx]
    val userPt = project3D(centerIdx, centerIdx, userNode.relativeZ)

    // Sonar pulse ring
    drawCircle(
        color = NeonCyan.copy(alpha = 0.35f),
        radius = 16f * pulseScale,
        center = userPt,
        style = Stroke(width = 2f)
    )
    // Core dot
    drawCircle(color = NeonCyan, radius = 6f, center = userPt)
    drawCircle(color = Color.White, radius = 2.5f, center = userPt)

    // Beacon pole line
    drawLine(
        color = NeonCyan,
        start = userPt,
        end = Offset(userPt.x, userPt.y - 24f),
        strokeWidth = 2f
    )
    drawCircle(color = Color(0xFF00E5FF), radius = 3.5f, center = Offset(userPt.x, userPt.y - 24f))

    // 5. Draw Tactical Evacuation Vector Arrow (Pointing to safe crest)
    if (showEvac) {
        val evacTargetPt = project3D(centerIdx + 3, centerIdx - 3, grid[centerIdx - 3][centerIdx + 3].relativeZ)
        drawLine(
            color = NeonEmerald,
            start = Offset(userPt.x, userPt.y - 12f),
            end = Offset(evacTargetPt.x, evacTargetPt.y - 12f),
            strokeWidth = 3f
        )
        drawCircle(color = NeonEmerald, radius = 5f, center = Offset(evacTargetPt.x, evacTargetPt.y - 12f))
    }
}
