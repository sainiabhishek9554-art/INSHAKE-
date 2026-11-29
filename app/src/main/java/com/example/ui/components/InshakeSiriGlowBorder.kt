package com.example.ui.components

import android.graphics.PathMeasure
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.system.InshakeAgslGlowShader
import com.example.system.InshakeAmbientHardwareAdapter
import com.example.system.SiriGlowConfig

/**
 * Advanced INSHAKE Siri-Style Animated Screen Glow Border.
 *
 * True Rectangular Perimeter Flow:
 * - The glowing light moves along the rectangular border of the phone screen (Top -> Right -> Bottom -> Left).
 * - No circular/radial rotation or spinning light; follows the exact phone screen rounded-rectangle path.
 * - Multi-tier AGSL GPU RuntimeShader (Android 13+) with analytical signed distance fields (SDF).
 * - Multi-pass PathMeasure Canvas fallback for silky-smooth rectangular traveling comet streams.
 */
@Composable
fun InshakeSiriGlowBorder(
    visualState: OrbVisualState = OrbVisualState.LISTENING,
    config: SiriGlowConfig = SiriGlowConfig.DEFAULT,
    audioRmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    if (visualState == OrbVisualState.IDLE) return

    val colors = config.getColorsForState(visualState)
    if (colors.isEmpty() || colors.all { it == Color.Transparent }) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val hardwareAdapter = remember { InshakeAmbientHardwareAdapter.getInstance(context) }
    val ambientLuminanceScale by hardwareAdapter.adaptiveLuminanceScale.collectAsState()

    val cornerRadiusPx = with(density) { config.cornerRadiusDp.toPx() }
    val edgeInsetPx = with(density) { config.edgeInsetDp.toPx() }
    val strokeWidthPx = with(density) { config.strokeWidthDp.toPx() }
    val glowBlurRadiusPx = with(density) { config.glowBlurRadiusDp.toPx() }
    val punchHoleTopPx = with(density) { config.punchHoleTopOffsetDp.toPx() }
    val punchHoleRadiusPx = with(density) { config.punchHoleRadiusDp.toPx() }

    // Linear progress traveling along the rectangular perimeter (0.0 to 1.0)
    val infiniteTransition = rememberInfiniteTransition(label = "siri_glow_travel")
    val travelProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = config.loopDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "perimeter_travel_progress"
    )

    // Secondary subtle breathing pulse
    val breathingAlpha by infiniteTransition.animateFloat(
        initialValue = config.pulseMinAlpha,
        targetValue = config.pulseMaxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = config.pulseDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_pulse"
    )

    // Dynamic RMS Audio Reactivity
    val normalizedAudio = (audioRmsLevel / 10f).coerceIn(0f, 1f)
    val audioBoost = if (config.isRmsAudioReactive && visualState == OrbVisualState.SPEAKING) {
        normalizedAudio * 0.28f
    } else if (config.isRmsAudioReactive && visualState == OrbVisualState.LISTENING) {
        normalizedAudio * 0.16f
    } else 0f

    // Dynamic Lux Sensor Adaptive Brightness
    val effectiveLuxScale = if (config.isAmbientLuxAdaptive) ambientLuminanceScale else 1.0f
    val effectiveAlpha = ((breathingAlpha + audioBoost) * config.baseAlpha * effectiveLuxScale).coerceIn(0.1f, 1.0f)

    // AGSL RuntimeShader Instance (API 33+)
    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && InshakeAgslGlowShader.isSupported()) {
            InshakeAgslGlowShader.createRuntimeShader()
        } else null
    }

    // High-performance zero-allocation perimeter path cache (prevents GC pauses and frame drops)
    val pathCache = remember { PerimeterPathCache() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = effectiveAlpha
            }
    ) {
        val width = size.width
        val height = size.height
        if (width <= 0 || height <= 0) return@Canvas

        // OLED Anti-Burn-In Sub-Pixel Micro-Shift
        val oledShift = if (config.isOledAntiBurnInEnabled) {
            hardwareAdapter.getOledSubPixelShift()
        } else Offset.Zero

        // Path A: Use AGSL GPU Runtime Shader on Android 13+ if available and enabled
        if (config.isAgslShaderEnabled && runtimeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val timeSec = (SystemClock.uptimeMillis() % 1000000L) / 1000.0f
                InshakeAgslGlowShader.updateShaderUniforms(
                    shader = runtimeShader,
                    width = width,
                    height = height,
                    timeSeconds = timeSec,
                    travelProgress = travelProgress,
                    strokeWidthPx = strokeWidthPx,
                    glowRadiusPx = glowBlurRadiusPx,
                    cornerRadiusPx = cornerRadiusPx,
                    edgeInsetPx = edgeInsetPx,
                    alpha = effectiveAlpha,
                    audioBoost = audioBoost,
                    chromaticAberration = config.chromaticAberrationIntensity,
                    colors = colors,
                    isDualBeam = config.isDualBeamCouncilMode
                )

                drawRect(brush = ShaderBrush(runtimeShader))
            } catch (_: Exception) {
                // Fallback to Canvas multi-pass drawing
                drawCanvasRectangularPerimeterGlow(
                    cache = pathCache,
                    width = width,
                    height = height,
                    oledShift = oledShift,
                    edgeInsetPx = edgeInsetPx,
                    strokeWidthPx = strokeWidthPx,
                    glowBlurRadiusPx = glowBlurRadiusPx,
                    cornerRadiusPx = cornerRadiusPx,
                    travelProgress = travelProgress,
                    colors = colors,
                    audioBoost = audioBoost,
                    isDualBeam = config.isDualBeamCouncilMode
                )
            }
        } else {
            // Path B: Canvas Rectangular Perimeter Multi-Pass Drawing
            drawCanvasRectangularPerimeterGlow(
                cache = pathCache,
                width = width,
                height = height,
                oledShift = oledShift,
                edgeInsetPx = edgeInsetPx,
                strokeWidthPx = strokeWidthPx,
                glowBlurRadiusPx = glowBlurRadiusPx,
                cornerRadiusPx = cornerRadiusPx,
                travelProgress = travelProgress,
                colors = colors,
                audioBoost = audioBoost,
                isDualBeam = config.isDualBeamCouncilMode
            )
        }

        // Camera Punch-Hole Aura Flare Corona
        if (config.isPunchHoleFlareEnabled) {
            drawPunchHoleAuraFlare(
                width = width,
                punchHoleTopPx = punchHoleTopPx,
                punchHoleRadiusPx = punchHoleRadiusPx,
                travelProgress = travelProgress,
                colors = colors,
                audioBoost = audioBoost
            )
        }
    }
}

/**
 * Reusable zero-allocation cache for perimeter path measurement.
 * Avoids creating Android Path, Compose Path, PathMeasure, and FloatArray objects on every frame.
 */
private class PerimeterPathCache {
    var lastWidth = -1f
    var lastHeight = -1f
    var lastInsetX = -1f
    var lastInsetY = -1f
    var lastCornerRadius = -1f
    var totalLength = 0f
    val androidPath = android.graphics.Path()
    var pathMeasure: PathMeasure? = null

    // Pre-allocated segment paths & zero-allocation Compose wrappers
    val segmentPath1 = android.graphics.Path()
    val segmentPath2 = android.graphics.Path()
    val segmentPath3 = android.graphics.Path()
    val composeSegment1: Path = segmentPath1.asComposePath()
    val composeSegment2: Path = segmentPath2.asComposePath()
    val composeSegment3: Path = segmentPath3.asComposePath()

    val posBuffer = FloatArray(2)
    val tanBuffer = FloatArray(2)

    fun updateIfNeeded(width: Float, height: Float, insetX: Float, insetY: Float, cornerRadius: Float) {
        if (width == lastWidth && height == lastHeight && insetX == lastInsetX && insetY == lastInsetY && cornerRadius == lastCornerRadius) {
            return
        }
        val rectWidth = width - (insetX * 2f)
        val rectHeight = height - (insetY * 2f)
        if (rectWidth <= 0f || rectHeight <= 0f) return

        lastWidth = width
        lastHeight = height
        lastInsetX = insetX
        lastInsetY = insetY
        lastCornerRadius = cornerRadius

        androidPath.reset()
        androidPath.addRoundRect(
            insetX, insetY, width - insetX, height - insetY,
            cornerRadius, cornerRadius,
            android.graphics.Path.Direction.CW
        )
        val pm = PathMeasure(androidPath, false)
        pathMeasure = pm
        totalLength = pm.length
    }
}

/**
 * Multi-Pass Canvas GPU drawing where light travels strictly along the rectangular border path.
 * Zero-allocation in draw loops for maximum frame rate (60fps/120fps smooth).
 */
private fun DrawScope.drawCanvasRectangularPerimeterGlow(
    cache: PerimeterPathCache,
    width: Float,
    height: Float,
    oledShift: Offset,
    edgeInsetPx: Float,
    strokeWidthPx: Float,
    glowBlurRadiusPx: Float,
    cornerRadiusPx: Float,
    travelProgress: Float,
    colors: List<Color>,
    audioBoost: Float,
    isDualBeam: Boolean
) {
    val insetX = edgeInsetPx + strokeWidthPx / 2f + oledShift.x
    val insetY = edgeInsetPx + strokeWidthPx / 2f + oledShift.y
    val rectWidth = width - (insetX * 2f)
    val rectHeight = height - (insetY * 2f)
    if (rectWidth <= 0 || rectHeight <= 0) return

    cache.updateIfNeeded(width, height, insetX, insetY, cornerRadiusPx)
    val pm = cache.pathMeasure ?: return
    val totalLength = cache.totalLength
    if (totalLength <= 0f) return

    val leadColor = colors.firstOrNull() ?: Color(0xFFFF6D00)
    val secondaryColor = colors.getOrNull(1) ?: Color(0xFFFF9E40)
    val accentColor = colors.getOrNull(2) ?: Color(0xFFFFD199)

    // 1. Soft Ambient Baseline along the entire rectangular border
    drawRoundRect(
        color = leadColor.copy(alpha = 0.22f),
        topLeft = Offset(insetX, insetY),
        size = Size(rectWidth, rectHeight),
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        style = Stroke(width = glowBlurRadiusPx * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.Screen
    )

    drawRoundRect(
        color = secondaryColor.copy(alpha = 0.35f),
        topLeft = Offset(insetX, insetY),
        size = Size(rectWidth, rectHeight),
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        style = Stroke(width = strokeWidthPx + 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 2. Primary Traveling Rectangular Streamer Beam (tail covers 35% of perimeter)
    val tailLength = totalLength * 0.35f
    val headDistance1 = (travelProgress * totalLength) % totalLength
    drawRectangularStreamerSegment(
        pathMeasure = pm,
        targetSegmentPath = cache.segmentPath1,
        targetComposeSegment = cache.composeSegment1,
        totalLength = totalLength,
        headDistance = headDistance1,
        tailLength = tailLength,
        strokeWidthPx = strokeWidthPx + (audioBoost * 6.dp.toPx()),
        glowBlurRadiusPx = glowBlurRadiusPx,
        streamerColor = leadColor
    )

    // 3. Secondary Traveling Beam (Offset by 50% along perimeter)
    val headDistance2 = ((travelProgress + 0.5f) * totalLength) % totalLength
    drawRectangularStreamerSegment(
        pathMeasure = pm,
        targetSegmentPath = cache.segmentPath2,
        targetComposeSegment = cache.composeSegment2,
        totalLength = totalLength,
        headDistance = headDistance2,
        tailLength = tailLength * 0.85f,
        strokeWidthPx = strokeWidthPx * 0.9f,
        glowBlurRadiusPx = glowBlurRadiusPx * 0.85f,
        streamerColor = accentColor
    )

    // 4. Dual-Beam Council Mode (Counter-Traveling Beam)
    if (isDualBeam) {
        val counterHeadDistance = ((1f - travelProgress) * totalLength) % totalLength
        drawRectangularStreamerSegment(
            pathMeasure = pm,
            targetSegmentPath = cache.segmentPath3,
            targetComposeSegment = cache.composeSegment3,
            totalLength = totalLength,
            headDistance = counterHeadDistance,
            tailLength = tailLength * 0.80f,
            strokeWidthPx = strokeWidthPx * 0.85f,
            glowBlurRadiusPx = glowBlurRadiusPx * 0.85f,
            streamerColor = colors.lastOrNull() ?: Color(0xFFFF6D00)
        )
    }

    // 5. Traveling Comet Head Glow (Positioned directly on the rectangular border)
    drawCometHead(pm, headDistance1, leadColor, glowBlurRadiusPx, cache.posBuffer, cache.tanBuffer)
    drawCometHead(pm, headDistance2, accentColor, glowBlurRadiusPx * 0.8f, cache.posBuffer, cache.tanBuffer)
}

/**
 * Draws a glowing streamer tail along the rectangular path without allocating new paths.
 */
private fun DrawScope.drawRectangularStreamerSegment(
    pathMeasure: PathMeasure,
    targetSegmentPath: android.graphics.Path,
    targetComposeSegment: Path,
    totalLength: Float,
    headDistance: Float,
    tailLength: Float,
    strokeWidthPx: Float,
    glowBlurRadiusPx: Float,
    streamerColor: Color
) {
    val startDistance = (headDistance - tailLength + totalLength) % totalLength

    targetSegmentPath.reset()
    if (startDistance <= headDistance) {
        pathMeasure.getSegment(startDistance, headDistance, targetSegmentPath, true)
    } else {
        // Crosses the start/end boundary: extract two segments
        pathMeasure.getSegment(startDistance, totalLength, targetSegmentPath, true)
        pathMeasure.getSegment(0f, headDistance, targetSegmentPath, true)
    }

    // Pass 1: Outer soft bloom
    drawPath(
        path = targetComposeSegment,
        color = streamerColor.copy(alpha = 0.35f),
        style = Stroke(width = glowBlurRadiusPx * 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.Screen
    )

    // Pass 2: Mid glowing aura
    drawPath(
        path = targetComposeSegment,
        color = streamerColor.copy(alpha = 0.70f),
        style = Stroke(width = glowBlurRadiusPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.SrcOver
    )

    // Pass 3: Core high-energy beam
    drawPath(
        path = targetComposeSegment,
        color = streamerColor.copy(alpha = 0.98f),
        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Draws a luminous radial comet head using pre-allocated pos/tan float buffers.
 */
private fun DrawScope.drawCometHead(
    pathMeasure: PathMeasure,
    headDistance: Float,
    headColor: Color,
    glowRadiusPx: Float,
    pos: FloatArray,
    tan: FloatArray
) {
    if (pathMeasure.getPosTan(headDistance, pos, tan)) {
        val cometCenter = Offset(pos[0], pos[1])
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    headColor.copy(alpha = 0.75f),
                    headColor.copy(alpha = 0.0f)
                ),
                center = cometCenter,
                radius = glowRadiusPx * 1.5f
            ),
            radius = glowRadiusPx * 1.5f,
            center = cometCenter,
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Dynamic Camera Punch-Hole / Notch Orbital Energy Flare.
 */
private fun DrawScope.drawPunchHoleAuraFlare(
    width: Float,
    punchHoleTopPx: Float,
    punchHoleRadiusPx: Float,
    travelProgress: Float,
    colors: List<Color>,
    audioBoost: Float
) {
    val holeCenter = Offset(width / 2f, punchHoleTopPx)
    val flareRadius = (punchHoleRadiusPx * 1.4f) + (audioBoost * 6.dp.toPx())
    val leadColor = colors.firstOrNull() ?: Color(0xFFFF6D00)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.80f),
                leadColor.copy(alpha = 0.45f),
                Color.Transparent
            ),
            center = holeCenter,
            radius = flareRadius * 1.6f
        ),
        radius = flareRadius * 1.6f,
        center = holeCenter,
        blendMode = BlendMode.Screen
    )
}
