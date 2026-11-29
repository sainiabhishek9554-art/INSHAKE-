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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.space.BodyType
import com.example.system.space.LivePlanetaryPosition
import com.example.system.space.SolarSystemBody
import com.example.system.space.SolarSystemEphemerisEngine
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class OrreryZoomMode(val label: String, val maxAu: Double) {
    INNER_SYSTEM("Inner (Mercury-Mars)", 1.8),
    JUPITER_SATURN("Middle (to Saturn)", 10.5),
    FULL_SYSTEM("Full (to Pluto)", 42.0)
}

@Composable
fun LiveSolarSystemOrreryView(
    onHapticFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentTime = remember { System.currentTimeMillis() }
    var targetTimestamp by remember { mutableLongStateOf(currentTime) }
    var isSimulating by remember { mutableStateOf(false) }
    var simulationSpeedDaysPerSec by remember { mutableStateOf(5) }
    var zoomMode by remember { mutableStateOf(OrreryZoomMode.INNER_SYSTEM) }
    var selectedPlanetId by remember { mutableStateOf("mars") }

    // Run simulation loop when active
    LaunchedEffect(isSimulating, simulationSpeedDaysPerSec) {
        if (isSimulating) {
            while (true) {
                delay(50L) // 20 fps update
                val daysToAdd = (simulationSpeedDaysPerSec * 0.05).toLong()
                targetTimestamp += (daysToAdd * 86_400_000L).coerceAtLeast(86_400_000L / 10)
            }
        }
    }

    // Ephemeris calculated on targetTimestamp change
    val planetaryPositions = remember(targetTimestamp) {
        SolarSystemEphemerisEngine.calculateEphemeris(targetTimestamp)
    }

    val selectedPosition = remember(selectedPlanetId, planetaryPositions) {
        planetaryPositions.firstOrNull { it.body.id == selectedPlanetId } ?: planetaryPositions.first()
    }

    val earthPosition = remember(planetaryPositions) {
        planetaryPositions.firstOrNull { it.body.id == "earth" }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "orrery_glow")
    val sunPulse by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_pulse"
    )

    val reticleAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reticle_rotate"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 2.dp)
            .testTag("live_solar_system_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. DATE & TIME-SCRUBBING CONTROLS
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "SOLAR SYSTEM ORRERY EPOCH",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = SolarSystemEphemerisEngine.formatDate(targetTimestamp),
                                    color = CyberTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Live now button
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (targetTimestamp == currentTime) NeonEmerald.copy(alpha = 0.2f) else Color(0xFF1B2332),
                            border = BorderStroke(1.dp, if (targetTimestamp == currentTime) NeonEmerald else CyberCardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    targetTimestamp = System.currentTimeMillis()
                                    isSimulating = false
                                    onHapticFeedback()
                                }
                                .testTag("orrery_live_now_btn")
                        ) {
                            Text(
                                text = "LIVE NOW",
                                color = if (targetTimestamp == currentTime) NeonEmerald else CyberTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Step & Play controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // -30 Days
                        IconButton(
                            onClick = {
                                targetTimestamp -= 30L * 86_400_000L
                                onHapticFeedback()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Text(text = "-30d", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }

                        // -7 Days
                        IconButton(
                            onClick = {
                                targetTimestamp -= 7L * 86_400_000L
                                onHapticFeedback()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Text(text = "-7d", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }

                        // Play/Pause simulation
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSimulating) NeonAmber.copy(alpha = 0.25f) else NeonCyan.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (isSimulating) NeonAmber else NeonCyan),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    isSimulating = !isSimulating
                                    onHapticFeedback()
                                }
                                .testTag("orrery_play_pause_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSimulating) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Simulate",
                                    tint = if (isSimulating) NeonAmber else NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isSimulating) "ORBITING" else "SIMULATE",
                                    color = if (isSimulating) NeonAmber else NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // +7 Days
                        IconButton(
                            onClick = {
                                targetTimestamp += 7L * 86_400_000L
                                onHapticFeedback()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Text(text = "+7d", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }

                        // +30 Days
                        IconButton(
                            onClick = {
                                targetTimestamp += 30L * 86_400_000L
                                onHapticFeedback()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Text(text = "+30d", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }

                        // +1 Year
                        IconButton(
                            onClick = {
                                targetTimestamp += 365L * 86_400_000L
                                onHapticFeedback()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Text(text = "+1y", color = NeonPurple, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    // Zoom Mode Selector
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrreryZoomMode.values().forEach { mode ->
                            val isSelected = zoomMode == mode
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else Color(0xFF141A28),
                                border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        zoomMode = mode
                                        onHapticFeedback()
                                    }
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (isSelected) Color.White else CyberTextSecondary,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. INTERACTIVE ORRERY CANVAS
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF070913),
                border = BorderStroke(1.2.dp, Color(0xFF1F2E4A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .testTag("orrery_canvas_card")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Coordinates canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(planetaryPositions, zoomMode) {
                                detectTapGestures { tapOffset ->
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val maxRadius = minOf(centerX, centerY) * 0.90f
                                    val scale = maxRadius / zoomMode.maxAu.toFloat()

                                    // Find clicked planet
                                    var closestPlanet: LivePlanetaryPosition? = null
                                    var minDistance = Float.MAX_VALUE

                                    for (pos in planetaryPositions) {
                                        val px = centerX + (pos.heliocentricXAu.toFloat() * scale)
                                        val py = centerY - (pos.heliocentricYAu.toFloat() * scale)
                                        val d = sqrt((tapOffset.x - px) * (tapOffset.x - px) + (tapOffset.y - py) * (tapOffset.y - py))
                                        if (d < 35f && d < minDistance) {
                                            minDistance = d
                                            closestPlanet = pos
                                        }
                                    }

                                    if (closestPlanet != null) {
                                        selectedPlanetId = closestPlanet.body.id
                                        onHapticFeedback()
                                    }
                                }
                            }
                    ) {
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val maxRadius = minOf(centerX, centerY) * 0.90f
                        val scale = maxRadius / zoomMode.maxAu.toFloat()

                        // Background space grid lines
                        drawCircle(
                            color = Color(0xFF0E1A2B),
                            radius = maxRadius,
                            center = Offset(centerX, centerY),
                            style = Stroke(width = 1f)
                        )
                        drawLine(
                            color = Color(0xFF111E30),
                            start = Offset(centerX - maxRadius, centerY),
                            end = Offset(centerX + maxRadius, centerY),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = Color(0xFF111E30),
                            start = Offset(centerX, centerY - maxRadius),
                            end = Offset(centerX, centerY + maxRadius),
                            strokeWidth = 1f
                        )

                        // 1. Draw Orbits
                        for (pos in planetaryPositions) {
                            val orbitRadius = (pos.body.semiMajorAxisAu.toFloat() * scale)
                            if (orbitRadius <= maxRadius * 1.25f) {
                                drawCircle(
                                    color = if (pos.body.id == selectedPlanetId) pos.body.displayColor.copy(alpha = 0.55f) else Color(0xFF1D283A),
                                    radius = orbitRadius,
                                    center = Offset(centerX, centerY),
                                    style = Stroke(
                                        width = if (pos.body.id == selectedPlanetId) 1.5f else 0.8f,
                                        pathEffect = if (pos.body.type == BodyType.DWARF_PLANET) PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) else null
                                    )
                                )
                            }
                        }

                        // 2. Draw Sun in Center
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFEE58), Color(0xFFFF9800), Color(0x00FF9800)),
                                center = Offset(centerX, centerY),
                                radius = 22f * sunPulse
                            ),
                            radius = 22f * sunPulse,
                            center = Offset(centerX, centerY)
                        )
                        drawCircle(
                            color = Color(0xFFFFF9C4),
                            radius = 6.5f,
                            center = Offset(centerX, centerY)
                        )

                        // 3. Draw Earth-to-Planet vector if another planet is selected
                        if (selectedPlanetId != "earth" && earthPosition != null) {
                            val ex = centerX + (earthPosition.heliocentricXAu.toFloat() * scale)
                            val ey = centerY - (earthPosition.heliocentricYAu.toFloat() * scale)
                            val px = centerX + (selectedPosition.heliocentricXAu.toFloat() * scale)
                            val py = centerY - (selectedPosition.heliocentricYAu.toFloat() * scale)

                            drawLine(
                                color = NeonCyan.copy(alpha = 0.6f),
                                start = Offset(ex, ey),
                                end = Offset(px, py),
                                strokeWidth = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }

                        // 4. Draw Planets
                        for (pos in planetaryPositions) {
                            val px = centerX + (pos.heliocentricXAu.toFloat() * scale)
                            val py = centerY - (pos.heliocentricYAu.toFloat() * scale)

                            val isSelected = pos.body.id == selectedPlanetId

                            // Skip if outside canvas
                            if (px < -20f || px > size.width + 20f || py < -20f || py > size.height + 20f) {
                                continue
                            }

                            // Selected Target Reticle
                            if (isSelected) {
                                drawCircle(
                                    color = NeonCyan.copy(alpha = 0.4f),
                                    radius = 16f,
                                    center = Offset(px, py),
                                    style = Stroke(width = 1.5f)
                                )
                                // Crosshairs
                                drawLine(
                                    color = NeonCyan,
                                    start = Offset(px - 18f, py),
                                    end = Offset(px - 10f, py),
                                    strokeWidth = 1.5f
                                )
                                drawLine(
                                    color = NeonCyan,
                                    start = Offset(px + 10f, py),
                                    end = Offset(px + 18f, py),
                                    strokeWidth = 1.5f
                                )
                                drawLine(
                                    color = NeonCyan,
                                    start = Offset(px, py - 18f),
                                    end = Offset(px, py - 10f),
                                    strokeWidth = 1.5f
                                )
                                drawLine(
                                    color = NeonCyan,
                                    start = Offset(px, py + 10f),
                                    end = Offset(px, py + 18f),
                                    strokeWidth = 1.5f
                                )
                            }

                            // Planet Sphere
                            val planetRadius = when (pos.body.type) {
                                BodyType.GAS_GIANT -> 7.5f
                                BodyType.ICE_GIANT -> 6f
                                BodyType.TERRESTRIAL_PLANET -> if (pos.body.id == "earth" || pos.body.id == "venus") 4.5f else 3.5f
                                BodyType.DWARF_PLANET -> 2.5f
                                else -> 4f
                            }

                            // Saturn ring rendering
                            if (pos.body.id == "saturn") {
                                drawOval(
                                    color = Color(0xFFD7CCC8).copy(alpha = 0.65f),
                                    topLeft = Offset(px - 14f, py - 4f),
                                    size = Size(28f, 8f),
                                    style = Stroke(width = 2f)
                                )
                            }

                            drawCircle(
                                color = pos.body.displayColor,
                                radius = planetRadius,
                                center = Offset(px, py)
                            )

                            // Subtle glow on Earth & selected
                            if (pos.body.id == "earth" || isSelected) {
                                drawCircle(
                                    color = pos.body.displayColor.copy(alpha = 0.3f),
                                    radius = planetRadius + 3f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }

                    // Top Left HUD Label
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = CyberBlack.copy(alpha = 0.85f),
                        border = BorderStroke(0.6.dp, NeonCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Text(
                                text = "SCALE: ${zoomMode.label.uppercase()}",
                                color = NeonCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Tap planet or chips to target",
                                color = CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Earth Vector telemetry badge in top right
                    if (selectedPlanetId != "earth") {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CyberBlack.copy(alpha = 0.85f),
                            border = BorderStroke(0.6.dp, NeonAmber.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "EARTH ⟷ ${selectedPosition.body.name.uppercase()}",
                                    color = NeonAmber,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", selectedPosition.distanceFromEarthAu)} AU (${(selectedPosition.distanceFromEarthAu * 149.6).toInt()}M km)",
                                    color = CyberTextPrimary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "⚡ Light delay: ${String.format(Locale.US, "%.1f", selectedPosition.lightTravelTimeMinutes)} min",
                                    color = NeonCyan,
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. PLANET SELECTOR QUICK-CHIPS
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(planetaryPositions) { pos ->
                    val isSelected = pos.body.id == selectedPlanetId
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) pos.body.displayColor.copy(alpha = 0.25f) else Color(0xFF141926),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) pos.body.displayColor else CyberCardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                selectedPlanetId = pos.body.id
                                onHapticFeedback()
                            }
                            .testTag("planet_chip_${pos.body.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(pos.body.displayColor, CircleShape)
                            )
                            Text(
                                text = "${pos.body.symbol} ${pos.body.name}",
                                color = if (isSelected) Color.White else CyberTextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // 4. DETAILED PLANETARY DOSSIER CARD
        item {
            val body = selectedPosition.body
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.2.dp, body.displayColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("planet_dossier_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(body.displayColor.copy(alpha = 0.2f), CircleShape)
                                    .border(1.2.dp, body.displayColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = body.symbol,
                                    color = body.displayColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column {
                                Text(
                                    text = body.name.uppercase(),
                                    color = CyberTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${body.type.name.replace("_", " ")} • In ${selectedPosition.constellation}",
                                    color = body.displayColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Apparent Magnitude
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF141D2B),
                            border = BorderStroke(0.6.dp, NeonAmber)
                        ) {
                            Text(
                                text = "MAG ${String.format(Locale.US, "%+.1f", selectedPosition.apparentMagnitude)}",
                                color = NeonAmber,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Live Orbital Telemetry Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "DISTANCE FROM SUN", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(Locale.US, "%.2f", selectedPosition.heliocentricDistanceAu)} AU",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column {
                            Text(text = "DISTANCE FROM EARTH", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = if (body.id == "earth") "0 AU (Home)" else "${String.format(Locale.US, "%.2f", selectedPosition.distanceFromEarthAu)} AU",
                                color = CyberTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column {
                            Text(text = "ORBITAL SPEED", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(Locale.US, "%.1f", selectedPosition.orbitalVelocityKmS)} km/s",
                                color = NeonEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Sky Visibility Status Banner
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF0F1826),
                        border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "NIGHT SKY VISIBILITY: ${selectedPosition.skyVisibilityStatus}",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Physical & Planetary Stats Grid
                    Text(
                        text = "PLANETARY METRICS & SCIENTIFIC CHARACTERISTICS",
                        color = CyberTextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "DIAMETER", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${String.format(Locale.US, "%,.0f", body.diameterKm)} km", color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "SURFACE GRAVITY", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${body.gravityG} g", color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }

                        Column {
                            Text(text = "DAY LENGTH", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            val dayStr = if (kotlin.math.abs(body.rotationPeriodHours) > 100) "${(body.rotationPeriodHours / 24).toInt()}d" else "${body.rotationPeriodHours}h"
                            Text(text = dayStr, color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "YEAR (ORBIT)", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            val yearStr = if (body.orbitalPeriodDays > 700) "${String.format(Locale.US, "%.1f", body.orbitalPeriodDays / 365.25)} yrs" else "${body.orbitalPeriodDays.toInt()} days"
                            Text(text = yearStr, color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }

                        Column {
                            Text(text = "TEMP RANGE", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${body.minTempC.toInt()}° to ${body.maxTempC.toInt()}°C", color = NeonAmber, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "KNOWN MOONS", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${body.moonsCount} moons", color = NeonPurple, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Atmosphere Composition breakdown
                    Text(
                        text = "ATMOSPHERIC CONSTITUENTS",
                        color = CyberTextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    body.atmosphere.forEach { gas ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = gas.gasName,
                                color = CyberTextPrimary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${gas.percentage}%",
                                color = NeonCyan,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (gas.percentage / 100f).coerceIn(0.01f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = body.displayColor,
                            trackColor = Color(0xFF1E2838),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Active Space Missions
                    Text(
                        text = "EXPLORATION MISSIONS & ROBOTIC SPACECRAFT",
                        color = CyberTextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(body.activeMissions) { mission ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF1A1F2C),
                                border = BorderStroke(0.6.dp, NeonEmerald)
                            ) {
                                Text(
                                    text = "🚀 $mission",
                                    color = NeonEmerald,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Fun fact callout
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF131A26),
                        border = BorderStroke(0.6.dp, body.displayColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "💡", fontSize = 14.sp)
                            Text(
                                text = body.funFact,
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // 5. PUBLIC SCIENTIFIC SOURCES & HOW TO EXPLORE MORE
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0D1420),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = NeonPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "HOW TO EXPLORE MORE ABOUT THE LIVE SOLAR SYSTEM",
                            color = NeonPurple,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "1. NASA Eyes on the Solar System (eyes.nasa.gov): An interactive 3D web simulation powered by real trajectory data from JPL navigators. You can fly alongside Juno at Jupiter, ride with Perseverance on Mars, or ride with Voyager into interstellar space.",
                        color = CyberTextPrimary,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "2. NASA JPL Horizons API (ssd.jpl.nasa.gov): An open scientific ephemeris computation system providing high-accuracy orbital solutions for 1,300,000+ solar system bodies, comets, and spacecraft from 9999 BC to 9999 AD.",
                        color = CyberTextPrimary,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "3. Real-World Stargazing: Use the 'NIGHT SKY VISIBILITY' status above to look outside tonight! Naked-eye planets (Venus, Jupiter, Mars, Saturn) appear as non-twinkling bright beacons compared to twinkling distant stars.",
                        color = NeonCyan,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
