package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProximityDeviceType
import com.example.data.model.ProximityRadarFilter
import com.example.data.model.ProximitySignalDevice
import com.example.data.model.ThreatSeverity
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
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
import com.example.ui.theme.NeonPurple
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun ProximitySignalRadarWidget(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val devices by viewModel.proximitySignalDevices.collectAsState()
    val filter by viewModel.proximityFilter.collectAsState()
    val isCompassLocked by viewModel.isProximityCompassLocked.collectAsState()
    val selectedDevice by viewModel.selectedProximityDevice.collectAsState()
    val isSweeping by viewModel.isProximitySweeping.collectAsState()

    // Sensor Telemetry
    val hwTelemetry by viewModel.telemetryManager.hardwareTelemetry.collectAsState()
    val (ax, ay, az) = hwTelemetry.accelerometer
    val (mx, my, mz) = hwTelemetry.magneticField

    // Calculate dynamic compass heading from live magnetic field & accelerometer sensor fusion
    val calculatedAzimuthDeg = remember(mx, my) {
        val rad = atan2(-mx.toDouble(), my.toDouble())
        var deg = Math.toDegrees(rad).toFloat()
        if (deg < 0) deg += 360f
        deg
    }

    // Effective heading angle applied to radar rotation
    val radarHeadingDeg = if (isCompassLocked) calculatedAzimuthDeg else 0f

    // Filter devices
    val filteredDevices = remember(devices, filter) {
        when (filter) {
            ProximityRadarFilter.ALL -> devices
            ProximityRadarFilter.THREATS_ONLY -> devices.filter { it.isThreat || it.isSpoofed }
            ProximityRadarFilter.BLE_ONLY -> devices.filter {
                it.deviceType == ProximityDeviceType.BLE_TRACKER ||
                it.deviceType == ProximityDeviceType.BLE_SPAMMER ||
                it.deviceType == ProximityDeviceType.BLE_SENSOR
            }
            ProximityRadarFilter.WIFI_ONLY -> devices.filter {
                it.deviceType == ProximityDeviceType.WIFI_ROGUE ||
                it.deviceType == ProximityDeviceType.WIFI_LEGIT
            }
            ProximityRadarFilter.IOT_ONLY -> devices.filter {
                it.deviceType == ProximityDeviceType.IOT_MESH ||
                it.deviceType == ProximityDeviceType.SUB_GHZ_RF
            }
        }
    }

    val threatCount = devices.count { it.isThreat }
    val closestDevice = devices.minByOrNull { it.baseDistanceMeters }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Radar Header & Sensor Telemetry Bar
        CyberCard(borderColor = if (threatCount > 0) NeonCoral else NeonCyan) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Radar Icon",
                            tint = if (threatCount > 0) NeonCoral else NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "REAL-TIME PROXIMITY RADAR",
                                color = if (threatCount > 0) NeonCoral else NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "Sensor-Fused Spatial RSSI & Emitter Tracking",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { viewModel.toggleProximityCompassLocked() },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isCompassLocked) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isCompassLocked) NeonCyan else CyberCardBorder),
                            modifier = Modifier.testTag("radar_compass_lock_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCompassLocked) Icons.Default.Explore else Icons.Default.CompassCalibration,
                                    contentDescription = null,
                                    tint = if (isCompassLocked) NeonCyan else CyberTextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isCompassLocked) "COMPASS LOCKED" else "NORTH FIXED",
                                    color = if (isCompassLocked) NeonCyan else CyberTextMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.sweepProximitySignals() },
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(NeonCyan.copy(alpha = 0.15f))
                                .testTag("radar_resweep_btn")
                        ) {
                            if (isSweeping) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = NeonCyan
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Re-sweep",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Sensor Readout Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(CyberDarkSurface)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val headingLabel = getCompassDirectionLabel(calculatedAzimuthDeg)
                    Text(
                        text = "🧭 AZM: ${calculatedAzimuthDeg.toInt()}° $headingLabel",
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "🧲 MAG: ${String.format(Locale.US, "%.1f", sqrt((mx*mx + my*my + mz*mz).toDouble()))} µT",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "📍 TRACKING: ${filteredDevices.size} EMITTERS",
                        color = if (threatCount > 0) NeonCoral else CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Category Filter Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(ProximityRadarFilter.values()) { itemFilter ->
                val isSelected = filter == itemFilter
                val badgeCount = when (itemFilter) {
                    ProximityRadarFilter.ALL -> devices.size
                    ProximityRadarFilter.THREATS_ONLY -> threatCount
                    ProximityRadarFilter.BLE_ONLY -> devices.count { it.deviceType.name.startsWith("BLE") }
                    ProximityRadarFilter.WIFI_ONLY -> devices.count { it.deviceType.name.startsWith("WIFI") }
                    ProximityRadarFilter.IOT_ONLY -> devices.count { it.deviceType == ProximityDeviceType.IOT_MESH || it.deviceType == ProximityDeviceType.SUB_GHZ_RF }
                }

                Surface(
                    onClick = { viewModel.setProximityFilter(itemFilter) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                    modifier = Modifier.testTag("radar_filter_${itemFilter.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = itemFilter.label,
                            color = if (isSelected) NeonCyan else CyberTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) NeonCyan else CyberDarkSurface)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "$badgeCount",
                                color = if (isSelected) CyberBlack else CyberTextMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Radar Canvas Display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.05f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF030A0E))
                .border(BorderStroke(1.dp, if (threatCount > 0) NeonCoral.copy(alpha = 0.6f) else NeonCyan.copy(alpha = 0.4f)), RoundedCornerShape(12.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "radar_anim")
            val sweepAngle by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "sweep_angle"
            )

            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 0.6f,
                targetValue = 1.4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "blip_pulse"
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        // Click on canvas background deselects
                        viewModel.selectProximityDevice(null)
                    }
                    .testTag("proximity_radar_canvas")
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = ((size.minDimension / 2f) - 20.dp.toPx()).coerceAtLeast(0f)
                if (maxRadius <= 1f) return@Canvas

                // 1. Draw Range Rings & Polar Grid
                drawRadarGrid(
                    center = center,
                    maxRadius = maxRadius,
                    headingDeg = radarHeadingDeg
                )

                // 2. Draw Rotating Phosphor Radar Sweep Beam
                rotate(sweepAngle, pivot = center) {
                    val sweepPath = Path().apply {
                        moveTo(center.x, center.y)
                        val rad1 = Math.toRadians(-35.0)
                        lineTo(
                            center.x + (maxRadius * cos(rad1)).toFloat(),
                            center.y + (maxRadius * sin(rad1)).toFloat()
                        )
                        arcTo(
                            rect = androidx.compose.ui.geometry.Rect(
                                center.x - maxRadius,
                                center.y - maxRadius,
                                center.x + maxRadius,
                                center.y + maxRadius
                            ),
                            startAngleDegrees = -35f,
                            sweepAngleDegrees = 35f,
                            forceMoveTo = false
                        )
                        close()
                    }

                    drawPath(
                        path = sweepPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = 0.35f),
                                NeonCyan.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxRadius
                        )
                    )

                    drawLine(
                        color = NeonCyan.copy(alpha = 0.8f),
                        start = center,
                        end = Offset(center.x + maxRadius, center.y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 3. Draw Device Blips
                filteredDevices.forEach { device ->
                    drawDeviceBlip(
                        center = center,
                        maxRadius = maxRadius,
                        device = device,
                        radarHeadingDeg = radarHeadingDeg,
                        isSelected = selectedDevice?.id == device.id,
                        pulseScale = pulseScale
                    )
                }

                // 4. Center Device Node (Phone Position & Heading)
                drawCenterPhoneNode(center = center, headingDeg = radarHeadingDeg)
            }

            // Overlay HUD Reticle Data Labels in corners
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RANGE: 10 METERS\nBAND: 2.4G/5G/SUB-G",
                        color = NeonCyan.copy(alpha = 0.7f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "RSSI: -30 TO -95 dBm\nMODE: ${if (isCompassLocked) "SENSOR LIVE" else "FIXED"}",
                        color = NeonCyan.copy(alpha = 0.7f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "CLOSEST: ${closestDevice?.name?.take(16) ?: "NONE"} (${closestDevice?.baseDistanceMeters ?: 0f}m)",
                        color = if (closestDevice?.isThreat == true) NeonCoral else NeonEmerald,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "STATUS: SCANNING",
                        color = NeonEmerald,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Selected Device Detail Panel (if any is selected)
        AnimatedVisibility(
            visible = selectedDevice != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            selectedDevice?.let { dev ->
                SelectedDeviceDetailCard(
                    device = dev,
                    onDeselect = { viewModel.selectProximityDevice(null) },
                    onQuarantine = {
                        if (dev.deviceType == ProximityDeviceType.WIFI_ROGUE) {
                            viewModel.quarantineRogueAp(dev.macOrBssid)
                        } else {
                            viewModel.sweepProximitySignals()
                        }
                    }
                )
            }
        }

        // Proximity Device List
        if (!isCompact) {
            Text(
                text = "DETECTED RF EMITTERS & PROXIMITY BEACONS (${filteredDevices.size})",
                color = NeonCyan,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 4.dp)
            )

            filteredDevices.sortedBy { it.baseDistanceMeters }.forEach { device ->
                ProximityDeviceListItem(
                    device = device,
                    isSelected = selectedDevice?.id == device.id,
                    onClick = {
                        viewModel.selectProximityDevice(if (selectedDevice?.id == device.id) null else device)
                    }
                )
            }
        }
    }
}

private fun DrawScope.drawRadarGrid(
    center: Offset,
    maxRadius: Float,
    headingDeg: Float
) {
    val ringCount = 4
    val ringLabels = listOf("2.5m (-45dBm)", "5.0m (-60dBm)", "7.5m (-75dBm)", "10.0m (-90dBm)")

    for (i in 1..ringCount) {
        val r = maxRadius * (i.toFloat() / ringCount)
        drawCircle(
            color = NeonCyan.copy(alpha = 0.18f),
            radius = r,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }

    // Crosshairs
    drawLine(
        color = NeonCyan.copy(alpha = 0.22f),
        start = Offset(center.x - maxRadius, center.y),
        end = Offset(center.x + maxRadius, center.y),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = NeonCyan.copy(alpha = 0.22f),
        start = Offset(center.x, center.y - maxRadius),
        end = Offset(center.x, center.y + maxRadius),
        strokeWidth = 1.dp.toPx()
    )

    // 45-degree diagonals
    val diag = maxRadius * 0.7071f
    drawLine(
        color = NeonCyan.copy(alpha = 0.12f),
        start = Offset(center.x - diag, center.y - diag),
        end = Offset(center.x + diag, center.y + diag),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = NeonCyan.copy(alpha = 0.12f),
        start = Offset(center.x - diag, center.y + diag),
        end = Offset(center.x + diag, center.y - diag),
        strokeWidth = 1.dp.toPx()
    )

    // Compass Cardinal Indicators (N, E, S, W) rotated by heading
    rotate(-headingDeg, pivot = center) {
        val cardinals = listOf("N", "E", "S", "W")
        val angles = listOf(270.0, 0.0, 90.0, 180.0)
        for (idx in cardinals.indices) {
            val rad = Math.toRadians(angles[idx])
            val markerR = maxRadius + 10.dp.toPx()
            val mx = center.x + (markerR * cos(rad)).toFloat()
            val my = center.y + (markerR * sin(rad)).toFloat()
            drawCircle(
                color = if (idx == 0) NeonCoral else NeonCyan.copy(alpha = 0.6f),
                radius = if (idx == 0) 3.5.dp.toPx() else 2.5.dp.toPx(),
                center = Offset(mx, my)
            )
        }
    }
}

private fun DrawScope.drawDeviceBlip(
    center: Offset,
    maxRadius: Float,
    device: ProximitySignalDevice,
    radarHeadingDeg: Float,
    isSelected: Boolean,
    pulseScale: Float
) {
    // Map distance (0.5m - 10m) to radius (0 - maxRadius)
    val normDistance = (device.baseDistanceMeters / 10f).coerceIn(0.12f, 0.95f)
    val blipRadius = maxRadius * normDistance

    // Bearing corrected for compass heading
    val adjustedBearingDeg = (device.relativeBearingDeg - radarHeadingDeg - 90f + 360f) % 360f
    val bearingRad = Math.toRadians(adjustedBearingDeg.toDouble())

    val bx = center.x + (blipRadius * cos(bearingRad)).toFloat()
    val by = center.y + (blipRadius * sin(bearingRad)).toFloat()
    val blipOffset = Offset(bx, by)

    val blipColor = when {
        device.isThreat || device.threatSeverity == ThreatSeverity.CRITICAL -> NeonCoral
        device.isSpoofed || device.threatSeverity == ThreatSeverity.HIGH -> NeonAmber
        device.deviceType == ProximityDeviceType.WIFI_LEGIT -> NeonCyan
        device.deviceType == ProximityDeviceType.IOT_MESH -> Color(0xFF38BDF8)
        device.deviceType == ProximityDeviceType.SUB_GHZ_RF -> NeonPurple
        else -> NeonEmerald
    }

    // Outer Pulsing Glow Halo
    drawCircle(
        color = blipColor.copy(alpha = 0.25f),
        radius = (8.dp.toPx() * pulseScale),
        center = blipOffset
    )

    // Solid Inner Core
    drawCircle(
        color = blipColor,
        radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
        center = blipOffset
    )

    // Selection Targeting Reticle
    if (isSelected) {
        // Line to center
        drawLine(
            color = blipColor.copy(alpha = 0.5f),
            start = center,
            end = blipOffset,
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Targeting box
        val boxHalf = 12.dp.toPx()
        drawRect(
            color = blipColor,
            topLeft = Offset(bx - boxHalf, by - boxHalf),
            size = androidx.compose.ui.geometry.Size(boxHalf * 2, boxHalf * 2),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

private fun DrawScope.drawCenterPhoneNode(
    center: Offset,
    headingDeg: Float
) {
    // Center pulse ring
    drawCircle(
        color = NeonCyan.copy(alpha = 0.2f),
        radius = 12.dp.toPx(),
        center = center
    )

    drawCircle(
        color = NeonCyan,
        radius = 4.dp.toPx(),
        center = center
    )

    // Heading arrow pointing forward (relative to phone screen top)
    val arrowPath = Path().apply {
        moveTo(center.x, center.y - 14.dp.toPx())
        lineTo(center.x - 4.dp.toPx(), center.y - 8.dp.toPx())
        lineTo(center.x + 4.dp.toPx(), center.y - 8.dp.toPx())
        close()
    }
    drawPath(path = arrowPath, color = NeonEmerald)
}

@Composable
private fun SelectedDeviceDetailCard(
    device: ProximitySignalDevice,
    onDeselect: () -> Unit,
    onQuarantine: () -> Unit
) {
    val badgeColor = when {
        device.isThreat -> NeonCoral
        device.isSpoofed -> NeonAmber
        else -> NeonEmerald
    }

    CyberCard(borderColor = badgeColor) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(device.deviceType.iconEmoji, fontSize = 16.sp)
                    Column {
                        Text(
                            text = device.name,
                            color = CyberTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "MAC/BSSID: ${device.macOrBssid} • ${device.protocol}",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                IconButton(
                    onClick = onDeselect,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = CyberTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Signal Metrics Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(CyberDarkSurface)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("MEASURED RSSI", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text("${device.rssiDbm} dBm", color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Column {
                    Text("EST. DISTANCE", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text("${device.baseDistanceMeters}m", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Column {
                    Text("BEARING", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text("${device.relativeBearingDeg.toInt()}°", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Column {
                    Text("FREQUENCY", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text("${device.frequencyMhz.toInt()} MHz", color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }

            // RSSI Visual Progress Meter
            val rssiProgress = ((device.rssiDbm + 100) / 70f).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("SIGNAL INTENSITY", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        text = if (device.rssiDbm > -55) "STRONG / PROXIMATE" else if (device.rssiDbm > -75) "MODERATE" else "FAINT / FAR",
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                LinearProgressIndicator(
                    progress = { rssiProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = badgeColor,
                    trackColor = CyberDarkSurface
                )
            }

            // Threat / Spoof Description
            if (device.isThreat || device.isSpoofed) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeonCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = NeonCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = device.threatDescription,
                            color = NeonCoral,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuarantine,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (device.isThreat) NeonCoral else NeonCyan
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (device.isThreat) Icons.Default.Block else Icons.Default.Shield,
                        contentDescription = null,
                        tint = CyberBlack,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (device.isThreat) "QUARANTINE / DROP" else "ISOLATE PROTOCOL",
                        color = CyberBlack,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun ProximityDeviceListItem(
    device: ProximitySignalDevice,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val badgeColor = when {
        device.isThreat -> NeonCoral
        device.isSpoofed -> NeonAmber
        device.deviceType == ProximityDeviceType.WIFI_LEGIT -> NeonCyan
        device.deviceType == ProximityDeviceType.IOT_MESH -> Color(0xFF38BDF8)
        device.deviceType == ProximityDeviceType.SUB_GHZ_RF -> NeonPurple
        else -> NeonEmerald
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) badgeColor.copy(alpha = 0.15f) else CyberCardSurface,
        border = BorderStroke(1.dp, if (isSelected) badgeColor else CyberCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("proximity_device_item_${device.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.15f))
                        .border(BorderStroke(1.dp, badgeColor), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(device.deviceType.iconEmoji, fontSize = 16.sp)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = device.name,
                            color = CyberTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        if (device.isThreat) {
                            NeonBadge("THREAT", color = NeonCoral)
                        } else if (device.isSpoofed) {
                            NeonBadge("SPOOF", color = NeonAmber)
                        }
                    }

                    Text(
                        text = "${device.macOrBssid} • ${device.protocol}",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${device.rssiDbm} dBm",
                    color = badgeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "~${device.baseDistanceMeters}m (${device.relativeBearingDeg.toInt()}°)",
                    color = CyberTextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

private fun getCompassDirectionLabel(deg: Float): String {
    val normalized = (deg % 360f + 360f) % 360f
    return when {
        normalized >= 337.5 || normalized < 22.5 -> "N"
        normalized >= 22.5 && normalized < 67.5 -> "NE"
        normalized >= 67.5 && normalized < 112.5 -> "E"
        normalized >= 112.5 && normalized < 157.5 -> "SE"
        normalized >= 157.5 && normalized < 202.5 -> "S"
        normalized >= 202.5 && normalized < 247.5 -> "SW"
        normalized >= 247.5 && normalized < 292.5 -> "W"
        else -> "NW"
    }
}
