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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.space.Body3DState
import com.example.system.space.SolarSystem3DDataService
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * High-performance hardware-accelerated 3D Solar System Orrery in Jetpack Compose Canvas.
 * Computes true 3D Keplerian ephemeris for the Sun, 9 planets, and 13 significant satellites
 * (Moon, ISS, Hubble, JWST, Phobos, Deimos, Galilean Moons, Titan, Triton).
 * Features real 3D perspective projection, pitch/yaw rotation, pinch-zoom, and object selection.
 */
@Composable
fun Native3DSolarSystemCanvas(
    onHapticFeedback: () -> Unit = {},
    isFullscreen: Boolean = false,
    onToggleFullscreen: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var simTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var timeWarpFactor by remember { mutableDoubleStateOf(1.0) }
    var isPaused by remember { mutableStateOf(false) }
    var selectedBodyId by remember { mutableStateOf("earth") }
    var focusBodyId by remember { mutableStateOf<String?>(null) }
    var filterType by remember { mutableStateOf("ALL") } // ALL, PLANETS, MOONS, CRAFT

    // 3D Camera coordinates
    var pitch by remember { mutableFloatStateOf(0.45f) } // Rotation around X (elevation)
    var yaw by remember { mutableFloatStateOf(0.25f) }   // Rotation around Y (azimuth)
    var zoom by remember { mutableFloatStateOf(140f) }   // Pixels per AU
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    // Live ephemeris calculation
    var bodies by remember {
        mutableStateOf(SolarSystem3DDataService.calculateLive3DSystem(simTimestamp))
    }

    // Simulation loop
    LaunchedEffect(isPaused, timeWarpFactor) {
        while (true) {
            delay(50L) // 20 updates/sec for ultra-smooth planetary motion
            if (!isPaused) {
                val stepMillis = (50L * timeWarpFactor).toLong()
                simTimestamp += stepMillis
                bodies = SolarSystem3DDataService.calculateLive3DSystem(simTimestamp)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "canvas_3d_pulse")
    val sunCoronaPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_pulse"
    )
    val reticleSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reticle_spin"
    )

    val textMeasurer = rememberTextMeasurer()
    val selectedBody = bodies.find { it.id == selectedBodyId } ?: bodies.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF04060A))
            .then(if (!isFullscreen) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    ) {
        // TOP TELEMETRY & CONTROL BANNER
        Surface(
            color = Color(0xFF0A0F1D),
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF00E5FF), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "3D GL ORBIT ENGINE",
                                color = Color(0xFF00E5FF),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF00E5FF).copy(alpha = 0.15f),
                                border = BorderStroke(0.6.dp, Color(0xFF00E5FF).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = if (isPaused) "PAUSED" else "${timeWarpFactor.toInt()}x WARP",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).format(Date(simTimestamp)),
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Simulation & Reset Action Icons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onHapticFeedback()
                                isPaused = !isPaused
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Play/Pause",
                                tint = if (isPaused) Color(0xFF00E5FF) else Color(0xFFFFB74D),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Warp speed cycler
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF1E293B),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    onHapticFeedback()
                                    timeWarpFactor = when (timeWarpFactor) {
                                        1.0 -> 10.0
                                        10.0 -> 100.0
                                        100.0 -> 1000.0
                                        1000.0 -> 10000.0
                                        else -> 1.0
                                    }
                                }
                        ) {
                            Text(
                                text = "${timeWarpFactor.toInt()}x",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }

                        // Reset Camera
                        IconButton(
                            onClick = {
                                onHapticFeedback()
                                pitch = 0.45f
                                yaw = 0.25f
                                zoom = 140f
                                panX = 0f
                                panY = 0f
                                focusBodyId = null
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = "Reset Camera",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Reset Date to Now
                        IconButton(
                            onClick = {
                                onHapticFeedback()
                                simTimestamp = System.currentTimeMillis()
                                timeWarpFactor = 1.0
                                isPaused = false
                                bodies = SolarSystem3DDataService.calculateLive3DSystem(simTimestamp)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync Now",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Fullscreen / Minimize Toggle Button
                        if (onToggleFullscreen != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isFullscreen) Color(0xFFFFB74D).copy(alpha = 0.25f) else Color(0xFF00E5FF).copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (isFullscreen) Color(0xFFFFB74D) else Color(0xFF00E5FF)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        onHapticFeedback()
                                        onToggleFullscreen.invoke(!isFullscreen)
                                    }
                                    .testTag(if (isFullscreen) "btn_minimize_solar_system" else "btn_fullscreen_solar_system")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = if (isFullscreen) "Minimize" else "Fullscreen",
                                        tint = if (isFullscreen) Color(0xFFFFB74D) else Color(0xFF00E5FF),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isFullscreen) "MINIMIZE" else "FULLSCREEN",
                                        color = if (isFullscreen) Color(0xFFFFB74D) else Color(0xFF00E5FF),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Target Body Fast-Scroll Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val keyTargets = listOf(
                        "sun" to "☀️ Sun",
                        "earth" to "🌍 Earth",
                        "moon" to "🌕 Moon",
                        "iss" to "🛰️ ISS",
                        "jwst" to "✨ JWST",
                        "mars" to "🔴 Mars",
                        "jupiter" to "♃ Jupiter",
                        "europa" to "🌊 Europa",
                        "saturn" to "🪐 Saturn",
                        "titan" to "🌫️ Titan",
                        "neptune" to "♆ Neptune",
                        "pluto" to "♇ Pluto"
                    )

                    for ((id, label) in keyTargets) {
                        val isSelected = selectedBodyId == id
                        val isFocused = focusBodyId == id

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.25f) else Color(0xFF131C2E),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Color(0xFF00E5FF) else Color(0xFF1E293B)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onHapticFeedback()
                                    selectedBodyId = id
                                    if (id == "earth" || id == "mars" || id == "jupiter" || id == "saturn") {
                                        focusBodyId = if (focusBodyId == id) null else id
                                        zoom = if (focusBodyId != null) 650f else 140f
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color(0xFF00E5FF) else Color(0xFFCBD5E1),
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isFocused) {
                                    Text(
                                        text = "• FOCUS",
                                        color = Color(0xFFFFD54F),
                                        fontSize = 8.5.sp,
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

        // MAIN 3D HARDWARE-ACCELERATED CANVAS
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
            }
        ) {
            // Interactive 3D Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("native_3d_canvas")
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoomFactor, _ ->
                            // 1-finger or 2-finger drag rotates pitch and yaw
                            yaw += pan.x * 0.007f
                            pitch = max(-1.4f, min(1.4f, pitch + pan.y * 0.007f))

                            // Pinch gesture adjusts zoom
                            if (zoomFactor != 1.0f) {
                                zoom = max(18f, min(4500f, zoom * zoomFactor))
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            // Find clicked body
                            val width = size.width
                            val height = size.height
                            val cx = width / 2f + panX
                            val cy = height / 2f + panY

                            var closestBody: Body3DState? = null
                            var minDistance = 45f // 45px tap radius

                            val focusBody = focusBodyId?.let { fid -> bodies.find { it.id == fid } }
                            val ox = focusBody?.xAu ?: 0.0
                            val oy = focusBody?.yAu ?: 0.0
                            val oz = focusBody?.zAu ?: 0.0

                            for (body in bodies) {
                                val relX = (body.xAu - ox).toFloat()
                                val relY = (body.yAu - oy).toFloat()
                                val relZ = (body.zAu - oz).toFloat()

                                val x1 = relX * cos(yaw) - relZ * sin(yaw)
                                val z1 = relX * sin(yaw) + relZ * cos(yaw)

                                val y2 = relY * cos(pitch) - z1 * sin(pitch)
                                val z2 = relY * sin(pitch) + z1 * cos(pitch)

                                val focal = 1200f
                                val dist = focal + z2 * (zoom / 40f)
                                val pers = if (dist > 10f) focal / dist else 1f

                                val sx = cx + x1 * zoom * pers
                                val sy = cy - y2 * zoom * pers

                                val d = hypot(tapOffset.x - sx, tapOffset.y - sy)
                                if (d < minDistance) {
                                    minDistance = d
                                    closestBody = body
                                }
                            }

                            if (closestBody != null) {
                                onHapticFeedback()
                                selectedBodyId = closestBody.id
                            }
                        }
                    }
            ) {
                val width = size.width
                val height = size.height
                val cx = width / 2f + panX
                val cy = height / 2f + panY

                // 1. Draw Deep Space Starfield
                drawRect(color = Color(0xFF04060A))
                val starCount = 90
                val randomSeed = 42L
                for (i in 0 until starCount) {
                    val starX = (Math.abs(Math.sin((i * 127 + randomSeed).toDouble())) * width).toFloat()
                    val starY = (Math.abs(Math.cos((i * 311 + randomSeed).toDouble())) * height).toFloat()
                    val starSize = if (i % 7 == 0) 2.2f else if (i % 3 == 0) 1.5f else 1.0f
                    val starAlpha = if (i % 5 == 0) 0.85f else 0.45f
                    drawCircle(
                        color = Color.White.copy(alpha = starAlpha),
                        radius = starSize,
                        center = Offset(starX, starY)
                    )
                }

                // Reference focus coordinates
                val focusBody = focusBodyId?.let { fid -> bodies.find { it.id == fid } }
                val ox = focusBody?.xAu ?: 0.0
                val oy = focusBody?.yAu ?: 0.0
                val oz = focusBody?.zAu ?: 0.0

                // 2. Draw 3D Orbit Rings for Planets (when not focused on sub-system)
                if (focusBodyId == null) {
                    val planets = bodies.filter { it.type == "PLANET" }
                    for (planet in planets) {
                        val orbitRadiusAu = hypot(planet.xAu, planet.yAu).toFloat()
                        val orbitPath = Path()
                        val steps = 60
                        var first = true

                        for (step in 0..steps) {
                            val theta = (step.toFloat() / steps) * 2f * PI.toFloat()
                            val orbX = orbitRadiusAu * cos(theta)
                            val orbY = orbitRadiusAu * sin(theta)
                            val orbZ = 0f

                            // Rotate around Y (yaw)
                            val x1 = orbX * cos(yaw) - orbZ * sin(yaw)
                            val z1 = orbX * sin(yaw) + orbZ * cos(yaw)

                            // Rotate around X (pitch)
                            val y2 = orbY * cos(pitch) - z1 * sin(pitch)
                            val z2 = orbY * sin(pitch) + z1 * cos(pitch)

                            val focal = 1200f
                            val dist = focal + z2 * (zoom / 40f)
                            val pers = if (dist > 10f) focal / dist else 1f

                            val px = cx + x1 * zoom * pers
                            val py = cy - y2 * zoom * pers

                            if (first) {
                                orbitPath.moveTo(px, py)
                                first = false
                            } else {
                                orbitPath.lineTo(px, py)
                            }
                        }

                        val orbitColor = try {
                            Color(android.graphics.Color.parseColor(planet.colorHex)).copy(alpha = 0.22f)
                        } catch (_: Exception) {
                            Color(0xFF38BDF8).copy(alpha = 0.22f)
                        }

                        drawPath(
                            path = orbitPath,
                            color = orbitColor,
                            style = Stroke(
                                width = if (planet.id == selectedBodyId) 1.8f else 1.0f,
                                pathEffect = if (planet.id == selectedBodyId) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        )
                    }
                }

                // 3. Project all celestial bodies with 3D math & depth sorting
                data class ProjectedBody(
                    val body: Body3DState,
                    val sx: Float,
                    val sy: Float,
                    val sz: Float,
                    val pers: Float
                )

                val projectedList = bodies
                    .filter { body ->
                        when (filterType) {
                            "PLANETS" -> body.type == "PLANET" || body.type == "STAR"
                            "MOONS" -> body.type == "SATELLITE" && !listOf("iss", "hubble", "jwst").contains(body.id)
                            "CRAFT" -> listOf("iss", "hubble", "jwst").contains(body.id)
                            else -> true
                        }
                    }
                    .map { body ->
                        val relX = (body.xAu - ox).toFloat()
                        val relY = (body.yAu - oy).toFloat()
                        val relZ = (body.zAu - oz).toFloat()

                        // Yaw rotation around Y axis
                        val x1 = relX * cos(yaw) - relZ * sin(yaw)
                        val z1 = relX * sin(yaw) + relZ * cos(yaw)

                        // Pitch rotation around X axis
                        val y2 = relY * cos(pitch) - z1 * sin(pitch)
                        val z2 = relY * sin(pitch) + z1 * cos(pitch)

                        val focal = 1200f
                        val dist = focal + z2 * (zoom / 40f)
                        val pers = if (dist > 10f) focal / dist else 1f

                        val sx = cx + x1 * zoom * pers
                        val sy = cy - y2 * zoom * pers

                        ProjectedBody(body, sx, sy, z2, pers)
                    }
                    .sortedBy { it.sz } // Draw distant objects first (Painter's algorithm)

                val earthProj = projectedList.find { it.body.id == "earth" }

                // 4. Draw Projected Bodies
                for (p in projectedList) {
                    val b = p.body
                    val px = p.sx
                    val py = p.sy

                    // Base rendering radius in screen pixels
                    val baseRadius = when (b.type) {
                        "STAR" -> 16f * sunCoronaPulse
                        "PLANET" -> when (b.id) {
                            "jupiter" -> 10.5f
                            "saturn" -> 9.0f
                            "uranus", "neptune" -> 7.0f
                            "earth", "venus" -> 6.0f
                            "mars", "mercury" -> 5.0f
                            else -> 4.5f
                        }
                        "SATELLITE" -> if (b.id == "moon" || b.id == "titan" || b.id == "ganymede") 3.8f else 2.8f
                        else -> 3.0f
                    } * p.pers.coerceIn(0.4f, 2.5f)

                    val bodyColor = try {
                        Color(android.graphics.Color.parseColor(b.colorHex))
                    } catch (_: Exception) {
                        Color(0xFF00E5FF)
                    }

                    // Sun corona glow
                    if (b.type == "STAR") {
                        val sunCoronaRadius = (baseRadius * 3.5f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFD54F).copy(alpha = 0.8f), Color(0xFFFF6F00).copy(alpha = 0.2f), Color.Transparent),
                                center = Offset(px, py),
                                radius = sunCoronaRadius
                            ),
                            radius = sunCoronaRadius,
                            center = Offset(px, py)
                        )
                    }

                    // Saturn 3D inclined Rings
                    if (b.id == "saturn") {
                        val ringMajor = baseRadius * 2.8f
                        val ringMinor = baseRadius * 1.1f * cos(pitch).coerceAtLeast(0.2f)
                        drawOval(
                            color = Color(0xFFFFE082).copy(alpha = 0.6f),
                            topLeft = Offset(px - ringMajor, py - ringMinor),
                            size = Size(ringMajor * 2f, ringMinor * 2f),
                            style = Stroke(width = 3.2f)
                        )
                    }

                    // Main celestial sphere
                    drawCircle(
                        color = bodyColor,
                        radius = baseRadius,
                        center = Offset(px, py)
                    )

                    // Atmospheric halo for Earth
                    if (b.id == "earth") {
                        drawCircle(
                            color = Color(0xFF00E5FF).copy(alpha = 0.35f),
                            radius = baseRadius * 1.6f,
                            center = Offset(px, py),
                            style = Stroke(width = 1.5f)
                        )
                    }

                    // Selected Body Reticle & Sightline to Earth
                    if (b.id == selectedBodyId) {
                        drawCircle(
                            color = Color(0xFF00E5FF),
                            radius = baseRadius + 8f,
                            center = Offset(px, py),
                            style = Stroke(width = 1.8f)
                        )

                        // 4 corner ticks
                        val tickLen = 5f
                        val r = baseRadius + 8f
                        val reticleRad = Math.toRadians(reticleSpin.toDouble()).toFloat()
                        for (a in 0..3) {
                            val angle = reticleRad + a * (PI.toFloat() / 2f)
                            val tx1 = px + r * cos(angle)
                            val ty1 = py + r * sin(angle)
                            val tx2 = px + (r + tickLen) * cos(angle)
                            val ty2 = py + (r + tickLen) * sin(angle)
                            drawLine(
                                color = Color(0xFF00E5FF),
                                start = Offset(tx1, ty1),
                                end = Offset(tx2, ty2),
                                strokeWidth = 2f
                            )
                        }

                        // Sightline to Earth (Telemetry Link)
                        if (b.id != "earth" && earthProj != null) {
                            drawLine(
                                color = Color(0xFF00E5FF).copy(alpha = 0.45f),
                                start = Offset(earthProj.sx, earthProj.sy),
                                end = Offset(px, py),
                                strokeWidth = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        }
                    }

                    // Object label
                    val showLabel = zoom > 55f || b.type == "STAR" || b.id == selectedBodyId || b.id == "earth" || b.id == "mars" || b.id == "jupiter"
                    if (showLabel) {
                        val isSel = b.id == selectedBodyId
                        val textResult = textMeasurer.measure(
                            text = "${b.symbol} ${b.name}",
                            style = TextStyle(
                                color = if (isSel) Color(0xFF00E5FF) else Color(0xFF94A3B8),
                                fontSize = if (isSel) 10.5.sp else 9.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        drawText(
                            textLayoutResult = textResult,
                            topLeft = Offset(px + baseRadius + 5f, py - textResult.size.height / 2f)
                        )
                    }
                }
            }

            // HUD QUICK CONTROLS (Zoom +, Zoom -, Filter Chips)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF090D16).copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            onHapticFeedback()
                            zoom = min(4500f, zoom * 1.4f)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom In",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF090D16).copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            onHapticFeedback()
                            zoom = max(18f, zoom * 0.7f)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Zoom Out",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // HUD Filter chips (Top left overlay)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("ALL", "PLANETS", "MOONS", "CRAFT").forEach { cat ->
                    val isActive = filterType == cat
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isActive) Color(0xFF00E5FF).copy(alpha = 0.25f) else Color(0xFF090D16).copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, if (isActive) Color(0xFF00E5FF) else Color(0xFF1E293B)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onHapticFeedback()
                                filterType = cat
                            }
                    ) {
                        Text(
                            text = cat,
                            color = if (isActive) Color(0xFF00E5FF) else Color(0xFF94A3B8),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // BOTTOM REAL-TIME TELEMETRY PANEL FOR SELECTED CELESTIAL OBJECT
        if (selectedBody != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("selected_body_telemetry_card"),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090E1A)),
                border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = selectedBody.symbol, fontSize = 18.sp)
                            Column {
                                Text(
                                    text = selectedBody.name.uppercase(),
                                    color = Color(0xFF00E5FF),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${selectedBody.type}${if (selectedBody.parentId != null) " • Orbiting ${selectedBody.parentId.uppercase()}" else ""}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Focus Button
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (focusBodyId == selectedBody.id) Color(0xFFFFD54F).copy(alpha = 0.2f) else Color(0xFF1E293B),
                            border = BorderStroke(0.8.dp, if (focusBodyId == selectedBody.id) Color(0xFFFFD54F) else Color(0xFF334155)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onHapticFeedback()
                                    focusBodyId = if (focusBodyId == selectedBody.id) null else selectedBody.id
                                    zoom = if (focusBodyId != null) 650f else 140f
                                }
                        ) {
                            Text(
                                text = if (focusBodyId == selectedBody.id) "UNFOCUS" else "3D FOCUS",
                                color = if (focusBodyId == selectedBody.id) Color(0xFFFFD54F) else Color(0xFFE2E8F0),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Telemetry Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "DIST FROM EARTH", color = Color(0xFF64748B), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(Locale.US, "%.3f", selectedBody.distanceEarthAu)} AU",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${(selectedBody.distanceEarthAu * 149.6).toInt()}M km",
                                color = Color(0xFF00E5FF),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text(text = "DIST FROM SUN", color = Color(0xFF64748B), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(Locale.US, "%.3f", selectedBody.distanceSunAu)} AU",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", selectedBody.orbitalSpeedKmS)} km/s",
                                color = Color(0xFF4ADE80),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text(text = "LIGHT DELAY", color = Color(0xFF64748B), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = if (selectedBody.lightTravelDelaySeconds < 60.0) {
                                    "${selectedBody.lightTravelDelaySeconds.toInt()} sec"
                                } else {
                                    "${String.format(Locale.US, "%.1f", selectedBody.lightTravelDelaySeconds / 60.0)} min"
                                },
                                color = Color(0xFFFFB74D),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (selectedBody.orbitalPeriodDays > 365) {
                                    "${String.format(Locale.US, "%.1f", selectedBody.orbitalPeriodDays / 365.25)} yrs"
                                } else {
                                    "${selectedBody.orbitalPeriodDays.toInt()} days"
                                },
                                color = Color(0xFFA855F7),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = selectedBody.description,
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        }

        if (!isFullscreen) {
            // Camera Presets
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0B101D),
                border = BorderStroke(0.8.dp, Color(0xFF1E293B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CAMERA PERSPECTIVES",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple("🔭 3D", 0.45f, 0.25f),
                            Triple("🪐 Top (90°)", 1.40f, 0.00f),
                            Triple("📐 Side (0°)", 0.00f, 0.00f)
                        ).forEach { (label, p, y) ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF162035),
                                border = BorderStroke(0.6.dp, Color(0xFF334155)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        onHapticFeedback()
                                        pitch = p
                                        yaw = y
                                        zoom = 140f
                                    }
                            ) {
                                Text(
                                    text = label,
                                    color = Color(0xFF00E5FF),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Ephemeris Summary
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090E1A)),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SOLAR SYSTEM LIVE EPHEMERIS",
                            color = Color(0xFF00E5FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${bodies.size} OBJECTS TRACKED",
                            color = Color(0xFF64748B),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    // Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF131C2E), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "BODY", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.2f))
                        Text(text = "EARTH DIST", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        Text(text = "SUN DIST", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        Text(text = "VELOCITY", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        bodies.take(12).forEach { body ->
                            val isSel = body.id == selectedBodyId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSel) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable {
                                        onHapticFeedback()
                                        selectedBodyId = body.id
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = body.symbol, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = body.name,
                                        color = if (isSel) Color(0xFF00E5FF) else Color(0xFFE2E8F0),
                                        fontSize = 10.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", body.distanceEarthAu)} AU",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", body.distanceSunAu)} AU",
                                    color = Color(0xFFFFB74D),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", body.orbitalSpeedKmS)} km/s",
                                    color = Color(0xFF4ADE80),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }
            }

            // Keplerian Dynamics Guide Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF070B14)),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "KEPLERIAN ORBITAL DYNAMICS & SCALE",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• 1 Astronomical Unit (AU) = 149,597,870.7 km (mean Earth-Sun distance)\n" +
                                "• Speed of Light (c) = 299,792.458 km/s (Earth light-time: ~499s / 8.3 min)\n" +
                                "• Kepler's 3rd Law: T² ∝ a³ (Orbital period squared proportional to distance cubed)\n" +
                                "• Orbital velocity: v ≈ √(G · M☉ / r). Fast inner planets, slow outer giants.",
                        color = Color(0xFF64748B),
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
