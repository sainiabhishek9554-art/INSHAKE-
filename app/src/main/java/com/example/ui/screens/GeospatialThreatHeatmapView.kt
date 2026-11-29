package com.example.ui.screens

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.navigation.GeoPoint
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import java.util.Locale
import kotlin.math.*

private val NeonCyan = Color(0xFF00F0FF)
private val NeonEmerald = Color(0xFF10B981)
private val NeonAmber = Color(0xFFF59E0B)
private val NeonCoral = Color(0xFFFF3366)
private val StealthRed = Color(0xFFFF2A2A)
private val NeonPurple = Color(0xFFA855F7)

/**
 * Interactive Geospatial Threat Heatmap for the Visual Defense Matrix.
 * Maps detected rogue access points, honeypots, IMSI catchers, and suspicious RF emitters
 * to a global latitude/longitude coordinate grid with kernel density heat rendering.
 */
@Composable
fun GeospatialThreatHeatmapWidget(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    isCompactOverlayMode: Boolean = false
) {
    val context = LocalContext.current
    val threats by viewModel.geospatialThreats.collectAsState()
    val filterMode by viewModel.heatmapFilterMode.collectAsState()
    val zoomLevel by viewModel.heatmapGridZoom.collectAsState()
    val isScanning by viewModel.isHeatmapScanning.collectAsState()
    val selectedThreat by viewModel.selectedGeospatialThreat.collectAsState()
    val showDensityGlow by viewModel.showHeatmapDensityGlow.collectAsState()
    val showGridCoords by viewModel.showGridCoordinatesOverlay.collectAsState()
    val defconLevel by viewModel.defconLevel.collectAsState()
    val navState by viewModel.activeNavigationState.collectAsState()
    val mapCenter by viewModel.mapCenter.collectAsState()

    // Host device real/simulated GPS coordinates
    val hostLat = if (navState.currentPosition.lat != 0.0) navState.currentPosition.lat else mapCenter.lat
    val hostLon = if (navState.currentPosition.lon != 0.0) navState.currentPosition.lon else mapCenter.lon

    // Filter threats based on selection
    val filteredThreats = remember(threats, filterMode) {
        when (filterMode) {
            HeatmapFilterMode.ALL -> threats
            HeatmapFilterMode.ROGUE_APS_ONLY -> threats.filter {
                it.threatType == GeospatialThreatType.ROGUE_AP ||
                        it.threatType == GeospatialThreatType.EVIL_TWIN ||
                        it.threatType == GeospatialThreatType.CAPTIVE_PORTAL
            }
            HeatmapFilterMode.BLE_SPOOFS_ONLY -> threats.filter {
                it.threatType == GeospatialThreatType.BLE_SPOOFER
            }
            HeatmapFilterMode.CELL_IMSI_ONLY -> threats.filter {
                it.threatType == GeospatialThreatType.IMSI_CATCHER
            }
            HeatmapFilterMode.CRITICAL_ONLY -> threats.filter {
                it.threatSeverity == ThreatSeverity.CRITICAL || it.threatScore >= 90
            }
        }
    }

    val criticalCount = threats.count { it.threatSeverity == ThreatSeverity.CRITICAL && !it.isQuarantined }
    val rogueApCount = threats.count { (it.threatType == GeospatialThreatType.ROGUE_AP || it.threatType == GeospatialThreatType.EVIL_TWIN) && !it.isQuarantined }
    val quarantinedCount = threats.count { it.isQuarantined }

    CyberCard(
        borderColor = if (criticalCount > 0) NeonCoral else NeonCyan,
        glowColor = if (criticalCount > 0) NeonCoral.copy(alpha = 0.12f) else NeonCyan.copy(alpha = 0.08f),
        modifier = modifier.testTag("geospatial_threat_heatmap_widget")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header: Title, Global Lat/Lon, and Rescan Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = if (criticalCount > 0) NeonCoral else NeonCyan,
                        modifier = Modifier.size(17.dp)
                    )
                    Column {
                        Text(
                            "GEOSPATIAL THREAT HEATMAP",
                            color = if (criticalCount > 0) NeonCoral else NeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            String.format(Locale.US, "LAT %.4f° N  •  LON %.4f° E  [GRID-SEC-9X]", hostLat, hostLon),
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeonBadge(
                        text = if (criticalCount > 0) "$criticalCount DEFCON 1" else "${threats.size} EMITTERS",
                        color = if (criticalCount > 0) NeonCoral else NeonEmerald
                    )
                    IconButton(
                        onClick = { viewModel.rescanGeospatialThreats() },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(CyberBlack)
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                            .testTag("btn_rescan_geospatial")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonCyan, strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Rescan", tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Quick Telemetry Summary Ribbon
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = CyberBlack,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ROGUE APs DETECTED", color = NeonCoral, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("$rogueApCount Rogue Access Points", color = if (rogueApCount > 0) NeonCoral else NeonEmerald, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("GRID ZOOM SCALE", color = NeonCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(zoomLevel.label, color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("QUARANTINED", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("$quarantinedCount Isolated", color = NeonEmerald, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Interactive Controls Row (Filter & Zoom Chips)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Zoom selector
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(MapGridZoomLevel.entries.toTypedArray()) { z ->
                        val isSelected = z == zoomLevel
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.setHeatmapGridZoom(z) }
                                .testTag("zoom_btn_${z.name}"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.18f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                        ) {
                            Text(
                                text = z.label,
                                color = if (isSelected) NeonCyan else CyberTextSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Threat Type Filters & Layer Toggles
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(HeatmapFilterMode.entries.toTypedArray()) { f ->
                        val isSelected = f == filterMode
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.setHeatmapFilterMode(f) }
                                .testTag("filter_btn_${f.name}"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) NeonAmber.copy(alpha = 0.18f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) NeonAmber else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(f.iconEmoji, fontSize = 9.sp)
                                Text(
                                    text = f.label,
                                    color = if (isSelected) NeonAmber else CyberTextSecondary,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Toggle Heatmap Glow Layer
                    item {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.toggleHeatmapDensityGlow() }
                                .testTag("toggle_density_glow"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (showDensityGlow) NeonPurple.copy(alpha = 0.18f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (showDensityGlow) NeonPurple else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BlurOn,
                                    contentDescription = null,
                                    tint = if (showDensityGlow) NeonPurple else CyberTextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (showDensityGlow) "Heatmap ON" else "Heatmap OFF",
                                    color = if (showDensityGlow) NeonPurple else CyberTextSecondary,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Toggle Grid Coordinates
                    item {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.toggleGridCoordinatesOverlay() }
                                .testTag("toggle_grid_coords"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (showGridCoords) NeonCyan.copy(alpha = 0.18f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (showGridCoords) NeonCyan else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = null,
                                    tint = if (showGridCoords) NeonCyan else CyberTextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (showGridCoords) "Grid ON" else "Grid OFF",
                                    color = if (showGridCoords) NeonCyan else CyberTextSecondary,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Heatmap Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactOverlayMode) 220.dp else 290.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberBlack)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp))
            ) {
                GeospatialThreatHeatmapCanvas(
                    threats = filteredThreats,
                    hostLat = hostLat,
                    hostLon = hostLon,
                    zoomLevel = zoomLevel,
                    selectedThreat = selectedThreat,
                    showDensityGlow = showDensityGlow,
                    showGridCoords = showGridCoords,
                    onSelectThreat = { threat ->
                        viewModel.selectGeospatialThreat(threat)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top Left Overlay HUD
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(CyberBlack.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        "GLOBAL COORD MATRIX",
                        color = NeonCyan,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "RADIUS: ${zoomLevel.radiusMeters.toInt()}m  |  DEFCON: ${defconLevel.name}",
                        color = CyberTextSecondary,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Top Right Mode Indicator
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = CyberBlack.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        "GPS SYNCED",
                        color = NeonEmerald,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            // Inspector Detail Card for Selected Threat
            AnimatedVisibility(
                visible = selectedThreat != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                selectedThreat?.let { threat ->
                    TacticalThreatInspectorCard(
                        threat = threat,
                        hostLat = hostLat,
                        hostLon = hostLon,
                        onQuarantineToggle = { viewModel.quarantineGeospatialThreat(threat.id) },
                        onNavigateToSector = {
                            viewModel.setMapCenter(GeoPoint(threat.latitude, threat.longitude))
                            viewModel.selectTab(2)
                            Toast.makeText(context, "Navigating to RF anomaly coordinates...", Toast.LENGTH_SHORT).show()
                        },
                        onCopyCoordinates = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val coordsStr = String.format(Locale.US, "%.6f, %.6f", threat.latitude, threat.longitude)
                            clipboard.setPrimaryClip(ClipData.newPlainText("Threat Coordinates", coordsStr))
                            Toast.makeText(context, "Copied coordinates: $coordsStr", Toast.LENGTH_SHORT).show()
                        },
                        onDeselect = { viewModel.selectGeospatialThreat(null) }
                    )
                }
            }

            // Quick Threat Nodes List
            if (!isCompactOverlayMode && selectedThreat == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "MAPPED RF THREAT NODES (${filteredThreats.size})",
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    filteredThreats.take(4).forEach { node ->
                        val nColor = when (node.threatSeverity) {
                            ThreatSeverity.CRITICAL -> NeonCoral
                            ThreatSeverity.HIGH -> NeonAmber
                            ThreatSeverity.MEDIUM -> NeonCyan
                            ThreatSeverity.LOW -> NeonEmerald
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.selectGeospatialThreat(node) }
                                .testTag("geo_node_card_${node.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, if (node.isQuarantined) NeonEmerald.copy(alpha = 0.5f) else nColor.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Text(node.threatType.iconEmoji, fontSize = 16.sp)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(node.name, color = CyberTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                            if (node.isQuarantined) {
                                                NeonBadge(text = "ISOLATED", color = NeonEmerald)
                                            }
                                        }
                                        Text(
                                            "${node.bssidOrMac}  •  ${node.signalPowerDbm} dBm  •  ${node.sectorGridCode}",
                                            color = CyberTextSecondary,
                                            fontSize = 8.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "${node.threatScore}/100",
                                        color = if (node.isQuarantined) NeonEmerald else nColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    IconButton(
                                        onClick = { viewModel.quarantineGeospatialThreat(node.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (node.isQuarantined) Icons.Default.LockOpen else Icons.Default.Shield,
                                            contentDescription = "Quarantine",
                                            tint = if (node.isQuarantined) NeonEmerald else NeonCoral,
                                            modifier = Modifier.size(16.dp)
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

/**
 * Custom Canvas rendering the Global Coordinate Grid, Distance Range Rings,
 * Multi-layer Gaussian Radial Heat Blooms, and interactive Threat Pin Markers.
 */
@Composable
fun GeospatialThreatHeatmapCanvas(
    threats: List<GeospatialThreatNode>,
    hostLat: Double,
    hostLon: Double,
    zoomLevel: MapGridZoomLevel,
    selectedThreat: GeospatialThreatNode?,
    showDensityGlow: Boolean,
    showGridCoords: Boolean,
    onSelectThreat: (GeospatialThreatNode?) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "geo_pulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )

    // Pan and Tap offset
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }

    val maxDegreeSpan = zoomLevel.gridStepDeg * 2.5

    Canvas(
        modifier = modifier
            .pointerInput(threats, zoomLevel) {
                detectTapGestures { tapOffset ->
                    val center = Offset(size.width / 2f + panOffsetX, size.height / 2f + panOffsetY)
                    val mapWidth = size.width
                    val mapHeight = size.height

                    // Check which threat was tapped
                    var clickedThreat: GeospatialThreatNode? = null
                    for (threat in threats) {
                        val dLat = threat.latitude - hostLat
                        val dLon = threat.longitude - hostLon
                        val pxX = center.x + (dLon / maxDegreeSpan).toFloat() * (mapWidth / 2f)
                        val pxY = center.y - (dLat / maxDegreeSpan).toFloat() * (mapHeight / 2f)

                        val distToTap = sqrt((tapOffset.x - pxX).pow(2) + (tapOffset.y - pxY).pow(2))
                        if (distToTap <= 32.dp.toPx()) {
                            clickedThreat = threat
                            break
                        }
                    }
                    onSelectThreat(clickedThreat)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, _, _ ->
                    panOffsetX = (panOffsetX + pan.x).coerceIn(-180f, 180f)
                    panOffsetY = (panOffsetY + pan.y).coerceIn(-180f, 180f)
                }
            }
    ) {
        val center = Offset(size.width / 2f + panOffsetX, size.height / 2f + panOffsetY)
        val mapWidth = size.width
        val mapHeight = size.height
        val maxRadius = min(mapWidth, mapHeight) * 0.46f

        // 1. Draw Global Coordinate Grid Lines (Meridians & Parallels)
        if (showGridCoords) {
            val gridStepPx = (mapWidth / 6f)
            // Vertical meridian lines
            for (i in -4..4) {
                val lineX = center.x + i * gridStepPx
                drawLine(
                    color = NeonCyan.copy(alpha = if (i == 0) 0.28f else 0.10f),
                    start = Offset(lineX, 0f),
                    end = Offset(lineX, mapHeight),
                    strokeWidth = if (i == 0) 1.5.dp.toPx() else 0.8.dp.toPx()
                )
            }
            // Horizontal parallel lines
            for (j in -4..4) {
                val lineY = center.y + j * gridStepPx
                drawLine(
                    color = NeonCyan.copy(alpha = if (j == 0) 0.28f else 0.10f),
                    start = Offset(0f, lineY),
                    end = Offset(mapWidth, lineY),
                    strokeWidth = if (j == 0) 1.5.dp.toPx() else 0.8.dp.toPx()
                )
            }
        }

        // 2. Polar Range Rings centered at host device
        val ringCount = 4
        for (i in 1..ringCount) {
            val ringRadius = maxRadius * (i / ringCount.toFloat())
            drawCircle(
                color = NeonCyan.copy(alpha = 0.14f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f))
            )
        }

        // Radar Azimuth Crosshairs
        drawLine(
            color = NeonCyan.copy(alpha = 0.18f),
            start = Offset(center.x - maxRadius, center.y),
            end = Offset(center.x + maxRadius, center.y),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = NeonCyan.copy(alpha = 0.18f),
            start = Offset(center.x, center.y - maxRadius),
            end = Offset(center.x, center.y + maxRadius),
            strokeWidth = 1.dp.toPx()
        )

        // 3. Radar Sweep Beam
        val sweepRad = Math.toRadians(sweepAngle.toDouble())
        val sweepEnd = Offset(
            (center.x + maxRadius * cos(sweepRad)).toFloat(),
            (center.y + maxRadius * sin(sweepRad)).toFloat()
        )
        drawLine(
            brush = Brush.linearGradient(
                listOf(NeonCyan.copy(alpha = 0.8f), NeonCyan.copy(alpha = 0.04f)),
                start = center,
                end = sweepEnd
            ),
            start = center,
            end = sweepEnd,
            strokeWidth = 2.dp.toPx()
        )

        // 4. Multi-Layer Kernel Density Heatmap Blobs (Gaussian Radial Blooms)
        if (showDensityGlow) {
            threats.forEach { node ->
                val dLat = node.latitude - hostLat
                val dLon = node.longitude - hostLon
                val nodeX = center.x + (dLon / maxDegreeSpan).toFloat() * (mapWidth / 2f)
                val nodeY = center.y - (dLat / maxDegreeSpan).toFloat() * (mapHeight / 2f)

                val heatColor = when (node.threatSeverity) {
                    ThreatSeverity.CRITICAL -> StealthRed
                    ThreatSeverity.HIGH -> NeonCoral
                    ThreatSeverity.MEDIUM -> NeonAmber
                    ThreatSeverity.LOW -> NeonCyan
                }

                val heatRadius = (node.radiusMeters / zoomLevel.radiusMeters) * maxRadius * 1.5f
                val clampedRadius = heatRadius.coerceIn(35.dp.toPx(), 110.dp.toPx())

                // Draw outer ambient heat glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            heatColor.copy(alpha = if (node.isQuarantined) 0.15f else 0.42f),
                            heatColor.copy(alpha = if (node.isQuarantined) 0.06f else 0.20f),
                            heatColor.copy(alpha = 0.0f)
                        ),
                        center = Offset(nodeX, nodeY),
                        radius = clampedRadius
                    ),
                    radius = clampedRadius,
                    center = Offset(nodeX, nodeY)
                )

                // Density contour ring
                drawCircle(
                    color = heatColor.copy(alpha = if (node.isQuarantined) 0.15f else 0.35f),
                    radius = clampedRadius * 0.55f,
                    center = Offset(nodeX, nodeY),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // 5. Threat Node Markers & Vector Connection Lines
        threats.forEach { node ->
            val dLat = node.latitude - hostLat
            val dLon = node.longitude - hostLon
            val nodeX = center.x + (dLon / maxDegreeSpan).toFloat() * (mapWidth / 2f)
            val nodeY = center.y - (dLat / maxDegreeSpan).toFloat() * (mapHeight / 2f)
            val nodePos = Offset(nodeX, nodeY)

            val nodeColor = when (node.threatSeverity) {
                ThreatSeverity.CRITICAL -> StealthRed
                ThreatSeverity.HIGH -> NeonCoral
                ThreatSeverity.MEDIUM -> NeonAmber
                ThreatSeverity.LOW -> NeonEmerald
            }

            val isSelected = selectedThreat?.id == node.id

            // Pulse wave ring around threat
            val pulseRadius = 12.dp.toPx() + (pulsePhase * 16.dp.toPx())
            drawCircle(
                color = nodeColor.copy(alpha = (1f - pulsePhase) * (if (node.isQuarantined) 0.2f else 0.6f)),
                radius = pulseRadius,
                center = nodePos,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Vector line connecting from host to node
            drawLine(
                color = nodeColor.copy(alpha = if (isSelected) 0.6f else 0.22f),
                start = center,
                end = nodePos,
                strokeWidth = if (isSelected) 2.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (node.isQuarantined) PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f) else null
            )

            // Outer node circle
            drawCircle(
                color = if (node.isQuarantined) NeonEmerald else nodeColor,
                radius = if (isSelected) 10.dp.toPx() else 7.dp.toPx(),
                center = nodePos
            )

            // Inner core dot
            drawCircle(
                color = CyberBlack,
                radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
                center = nodePos
            )

            // Selection Bracket Reticle
            if (isSelected) {
                val boxSize = 24.dp.toPx()
                val cornerLen = 6.dp.toPx()
                // Top-Left corner
                drawLine(color = NeonCyan, start = Offset(nodeX - boxSize, nodeY - boxSize), end = Offset(nodeX - boxSize + cornerLen, nodeY - boxSize), strokeWidth = 2.dp.toPx())
                drawLine(color = NeonCyan, start = Offset(nodeX - boxSize, nodeY - boxSize), end = Offset(nodeX - boxSize, nodeY - boxSize + cornerLen), strokeWidth = 2.dp.toPx())
                // Top-Right corner
                drawLine(color = NeonCyan, start = Offset(nodeX + boxSize, nodeY - boxSize), end = Offset(nodeX + boxSize - cornerLen, nodeY - boxSize), strokeWidth = 2.dp.toPx())
                drawLine(color = NeonCyan, start = Offset(nodeX + boxSize, nodeY - boxSize), end = Offset(nodeX + boxSize, nodeY - boxSize + cornerLen), strokeWidth = 2.dp.toPx())
                // Bottom-Left corner
                drawLine(color = NeonCyan, start = Offset(nodeX - boxSize, nodeY + boxSize), end = Offset(nodeX - boxSize + cornerLen, nodeY + boxSize), strokeWidth = 2.dp.toPx())
                drawLine(color = NeonCyan, start = Offset(nodeX - boxSize, nodeY + boxSize), end = Offset(nodeX - boxSize, nodeY + boxSize - cornerLen), strokeWidth = 2.dp.toPx())
                // Bottom-Right corner
                drawLine(color = NeonCyan, start = Offset(nodeX + boxSize, nodeY + boxSize), end = Offset(nodeX + boxSize - cornerLen, nodeY + boxSize), strokeWidth = 2.dp.toPx())
                drawLine(color = NeonCyan, start = Offset(nodeX + boxSize, nodeY + boxSize), end = Offset(nodeX + boxSize, nodeY + boxSize - cornerLen), strokeWidth = 2.dp.toPx())
            }
        }

        // 6. Center Host Defense Node (User Device Location)
        // Pulsing radar ripple
        drawCircle(
            color = NeonCyan.copy(alpha = (1f - pulsePhase) * 0.7f),
            radius = 8.dp.toPx() + (pulsePhase * 18.dp.toPx()),
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        // Outer host ring
        drawCircle(
            color = NeonCyan,
            radius = 8.dp.toPx(),
            center = center
        )
        // Inner host core
        drawCircle(
            color = CyberBlack,
            radius = 4.dp.toPx(),
            center = center
        )
    }
}

/**
 * Tactical Inspector Dialog / Card when a specific RF Threat or Rogue AP is tapped.
 */
@Composable
fun TacticalThreatInspectorCard(
    threat: GeospatialThreatNode,
    hostLat: Double,
    hostLon: Double,
    onQuarantineToggle: () -> Unit,
    onNavigateToSector: () -> Unit,
    onCopyCoordinates: () -> Unit,
    onDeselect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tColor = when (threat.threatSeverity) {
        ThreatSeverity.CRITICAL -> NeonCoral
        ThreatSeverity.HIGH -> NeonAmber
        ThreatSeverity.MEDIUM -> NeonCyan
        ThreatSeverity.LOW -> NeonEmerald
    }

    // Distance & bearing calculation
    val distKm = calculateGeoDistanceKm(hostLat, hostLon, threat.latitude, threat.longitude)
    val distMeters = (distKm * 1000).roundToInt()
    val bearingDeg = calculateBearingDeg(hostLat, hostLon, threat.latitude, threat.longitude).roundToInt()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, if (threat.isQuarantined) NeonEmerald else tColor, RoundedCornerShape(10.dp))
            .testTag("tactical_threat_inspector"),
        shape = RoundedCornerShape(10.dp),
        color = CyberDarkSurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row: Type Icon, Name, Severity Badge, Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Text(threat.threatType.iconEmoji, fontSize = 20.sp)
                    Column {
                        Text(threat.name, color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(threat.threatType.label, color = tColor, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeonBadge(
                        text = if (threat.isQuarantined) "ISOLATED" else "${threat.threatSeverity.name} (${threat.threatScore})",
                        color = if (threat.isQuarantined) NeonEmerald else tColor
                    )
                    IconButton(onClick = onDeselect, modifier = Modifier.size(24.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            HorizontalDivider(color = CyberCardBorder, thickness = 0.8.dp)

            // Geospatial Telemetry Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("GLOBAL COORDINATES", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        String.format(Locale.US, "%.5f° N, %.5f° E", threat.latitude, threat.longitude),
                        color = NeonCyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("RANGE & BEARING", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        "${distMeters}m @ ${bearingDeg}° AZ",
                        color = CyberTextPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // RF Signal & Hardware Specs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("BSSID / MAC / ID", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text(threat.bssidOrMac, color = CyberTextPrimary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("FREQUENCY", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text("${threat.frequencyMhz} MHz", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("SIGNAL POWER", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text("${threat.signalPowerDbm} dBm", color = tColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }

            // Anomaly Description & Countermeasures
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = CyberBlack,
                border = BorderStroke(0.8.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("HEURISTIC ASSESSMENT:", color = NeonAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(threat.description, color = CyberTextPrimary, fontSize = 9.sp, lineHeight = 12.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("DEFENSE MITIGATION:", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(threat.defenseRecommendation, color = CyberTextSecondary, fontSize = 8.5.sp, lineHeight = 11.5.sp)
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quarantine / Unquarantine
                Button(
                    onClick = onQuarantineToggle,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("btn_quarantine_threat"),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (threat.isQuarantined) NeonEmerald.copy(alpha = 0.2f) else NeonCoral.copy(alpha = 0.25f),
                        contentColor = if (threat.isQuarantined) NeonEmerald else NeonCoral
                    ),
                    border = BorderStroke(1.dp, if (threat.isQuarantined) NeonEmerald else NeonCoral)
                ) {
                    Icon(
                        imageVector = if (threat.isQuarantined) Icons.Default.LockOpen else Icons.Default.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (threat.isQuarantined) "RELEASE" else "QUARANTINE",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Copy Coordinates
                OutlinedButton(
                    onClick = onCopyCoordinates,
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("btn_copy_coords"),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("COORDS", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                }

                // Navigate to Sector
                OutlinedButton(
                    onClick = onNavigateToSector,
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("btn_nav_sector"),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.6f))
                ) {
                    Icon(imageVector = Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WAYPOINT", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

// Distance & Bearing calculations
private fun calculateGeoDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0 // Radius of Earth in km
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

private fun calculateBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLon = Math.toRadians(lon2 - lon1)
    val y = sin(dLon) * cos(Math.toRadians(lat2))
    val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
            sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLon)
    val brng = Math.toDegrees(atan2(y, x))
    return (brng + 360.0) % 360.0
}
