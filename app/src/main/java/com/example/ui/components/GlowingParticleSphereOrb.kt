package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Visual operational states for INSHAKE's floating particle sphere orb.
 */
enum class OrbVisualState {
    IDLE,        // Slow, soft breathing pulse
    LISTENING,   // Responsive acoustic pulse with cyan/emerald highlights
    PROCESSING,  // Faster ripple frequency, rapid rotation, violet/blue shift
    LOOKING,     // Fast camera shutter pulse, optical aperture iris animation
    SPEAKING,    // Warm fiery orange/amber pulses dynamically synced with speech audio
    CLOSING      // Brief fade-and-shrink animation, then gone
}

/**
 * GlowingParticleSphereOrb:
 * High-fidelity 3D particle sphere visualizer representing the INSHAKE assistant.
 * Modeled after undulating ribbons of luminous dots and particles.
 * Blends high-resolution photorealistic particle orb artwork with procedural
 * harmonic Canvas particle ribbons and real-time audio reactivity.
 */
@Composable
fun GlowingParticleSphereOrb(
    state: OrbVisualState,
    audioLevel: Float = 0f,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    showStateBadge: Boolean = false,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "particle_orb_anim")

    // Rotation cycle speed: fast when processing (2s), moderate when speaking (5s), gentle when idle (9s), ultra-fast shutter on looking (600ms)
    val rotationDuration = when (state) {
        OrbVisualState.LOOKING -> 600
        OrbVisualState.PROCESSING -> 1800
        OrbVisualState.SPEAKING -> 4200
        OrbVisualState.LISTENING -> 6000
        OrbVisualState.CLOSING -> 3500
        OrbVisualState.IDLE -> 9000
    }

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = rotationDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation_angle"
    )

    val counterRotationAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (rotationDuration * 1.35f).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_rotation_angle"
    )

    // Breathing pulse cycle
    val pulseDuration = when (state) {
        OrbVisualState.LOOKING -> 350
        OrbVisualState.PROCESSING -> 700
        OrbVisualState.SPEAKING -> 500
        OrbVisualState.LISTENING -> 1400
        OrbVisualState.CLOSING -> 800
        OrbVisualState.IDLE -> 2400
    }

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = if (state == OrbVisualState.LOOKING) 0.90f else 0.94f,
        targetValue = if (state == OrbVisualState.LOOKING) 1.14f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    // Wave ripple phase for procedural particles
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbVisualState.LOOKING -> 500
                    OrbVisualState.PROCESSING -> 900
                    else -> 2400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Clamped and smoothed audio reactivity
    val normalizedAudio = (audioLevel.coerceIn(0f, 10f) / 10f)

    // Composite dynamic scale
    val effectiveScale = when (state) {
        OrbVisualState.LOOKING -> pulseScale
        OrbVisualState.SPEAKING -> (1.0f + (normalizedAudio * 0.32f)) * (0.97f + (pulseScale - 0.94f) * 0.5f)
        OrbVisualState.LISTENING -> pulseScale + (normalizedAudio * 0.18f)
        OrbVisualState.PROCESSING -> pulseScale
        OrbVisualState.CLOSING -> pulseScale
        OrbVisualState.IDLE -> pulseScale
    }

    // Dynamic color assignment matching the user's specification:
    // - Idle/listening: slow, soft pulse (warm amber to subtle cyan/emerald)
    // - Processing: violet / electric blue shift
    // - Looking: luminous aperture white / neon electric cyan shutter
    // - Speaking: warm orange / amber pulse synced to speech
    // - Closing: brief fade-and-shrink animation, then gone
    val fieryOrange = Color(0xFFFF5722)
    val warmAmber = NeonAmber
    val electricViolet = Color(0xFF9D4EDD)
    val electricCyan = NeonCyan
    val opticalWhite = Color(0xFFE0F7FA)
    val magentaCore = Color(0xFFE040FB)

    val primaryGlowColor = when (state) {
        OrbVisualState.LOOKING -> opticalWhite
        OrbVisualState.SPEAKING -> fieryOrange
        OrbVisualState.PROCESSING -> electricViolet
        OrbVisualState.LISTENING -> electricCyan
        OrbVisualState.CLOSING -> warmAmber
        OrbVisualState.IDLE -> warmAmber
    }

    val secondaryGlowColor = when (state) {
        OrbVisualState.LOOKING -> electricCyan
        OrbVisualState.SPEAKING -> warmAmber
        OrbVisualState.PROCESSING -> electricCyan
        OrbVisualState.LISTENING -> NeonEmerald
        OrbVisualState.CLOSING -> fieryOrange
        OrbVisualState.IDLE -> magentaCore
    }

    // Alpha for violet vs amber texture crossfade
    val violetAlphaTarget = if (state == OrbVisualState.PROCESSING) 1.0f else 0.0f
    val animatedVioletAlpha by animateFloatAsState(
        targetValue = violetAlphaTarget,
        animationSpec = tween(400),
        label = "violet_texture_alpha"
    )

    // Closing animation: brief fade and shrink then gone
    val closingProgress by animateFloatAsState(
        targetValue = if (state == OrbVisualState.CLOSING) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "closing_progress"
    )
    val closingScale = (1f - closingProgress).coerceIn(0f, 1f)
    val closingAlpha = (1f - closingProgress).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = effectiveScale * closingScale
                    scaleY = effectiveScale * closingScale
                    alpha = closingAlpha
                }
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            // 1. Ambient Outer Luminescent Bloom (Breathing Glow Behind the Sphere)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.25f + (if (state == OrbVisualState.SPEAKING) normalizedAudio * 0.35f else 0.08f)
                        scaleY = scaleX
                        alpha = when (state) {
                            OrbVisualState.LOOKING -> 0.50f
                            OrbVisualState.SPEAKING -> 0.45f + (normalizedAudio * 0.35f)
                            OrbVisualState.PROCESSING -> 0.40f
                            OrbVisualState.LISTENING -> 0.35f + (normalizedAudio * 0.2f)
                            OrbVisualState.CLOSING -> 0.20f
                            OrbVisualState.IDLE -> 0.25f
                        }
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                primaryGlowColor,
                                secondaryGlowColor.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // 2. High-Resolution 3D Particle Mesh Texture Layer (Amber / Fiery Orange)
            Image(
                painter = painterResource(id = R.drawable.img_particle_orb_amber),
                contentDescription = "INSHAKE Particle Sphere",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .clip(CircleShape)
                    .graphicsLayer {
                        rotationZ = rotationAngle * 0.35f
                        alpha = 1.0f - animatedVioletAlpha
                    }
            )

            // 3. High-Resolution 3D Particle Mesh Texture Layer (Electric Violet / Blue for Processing)
            if (animatedVioletAlpha > 0.01f) {
                Image(
                    painter = painterResource(id = R.drawable.img_particle_orb_violet),
                    contentDescription = "INSHAKE Processing Sphere",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize(0.92f)
                        .clip(CircleShape)
                        .graphicsLayer {
                            rotationZ = -rotationAngle * 0.5f
                            alpha = animatedVioletAlpha
                        }
                )
            }

            // 4. Procedural Canvas: Dynamic Particle Ribbons, Undulating Waves, and Harmonic Sparks
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = counterRotationAngle * 0.25f
                    }
            ) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseRadius = (this.size.minDimension / 2f) * 0.85f

                // Outer Harmonic Particle Ribbon (42 undulating luminous dots)
                val pointCount = 42
                val particlePoints = ArrayList<Offset>(pointCount)
                val waveFrequency = if (state == OrbVisualState.PROCESSING) 5 else 4
                val waveAmplitude = (baseRadius * 0.09f) * (1.0f + (if (state == OrbVisualState.SPEAKING) normalizedAudio * 1.5f else 0f))

                for (i in 0 until pointCount) {
                    val angle = (2 * PI * i / pointCount).toFloat()
                    val rippleOffset = sin(angle * waveFrequency + wavePhase) * waveAmplitude
                    val r = baseRadius + rippleOffset
                    val x = center.x + r * cos(angle)
                    val y = center.y + r * sin(angle)
                    particlePoints.add(Offset(x, y))
                }

                // Draw outer particle ribbon points with glowing caps
                val strokeWidthBase = when (state) {
                    OrbVisualState.SPEAKING -> 4.5.dp.toPx() + (normalizedAudio * 4.dp.toPx())
                    OrbVisualState.PROCESSING -> 4.0.dp.toPx()
                    else -> 3.0.dp.toPx()
                }

                drawPoints(
                    points = particlePoints,
                    pointMode = PointMode.Points,
                    color = primaryGlowColor.copy(
                        alpha = if (state == OrbVisualState.SPEAKING) 0.95f else 0.80f
                    ),
                    strokeWidth = strokeWidthBase,
                    cap = StrokeCap.Round
                )

                // Secondary Inner Counter-Undulating Ribbon (28 points)
                val innerPointCount = 28
                val innerPoints = ArrayList<Offset>(innerPointCount)
                val innerBaseRadius = baseRadius * 0.62f
                val innerWaveAmp = (innerBaseRadius * 0.12f)

                for (i in 0 until innerPointCount) {
                    val angle = (2 * PI * i / innerPointCount).toFloat()
                    val ripple = cos(angle * 3 - wavePhase * 1.4f) * innerWaveAmp
                    val r = innerBaseRadius + ripple
                    val x = center.x + r * cos(angle)
                    val y = center.y + r * sin(angle)
                    innerPoints.add(Offset(x, y))
                }

                drawPoints(
                    points = innerPoints,
                    pointMode = PointMode.Points,
                    color = secondaryGlowColor.copy(alpha = 0.85f),
                    strokeWidth = (strokeWidthBase * 0.75f).coerceAtLeast(2.dp.toPx()),
                    cap = StrokeCap.Round
                )

                // Outer Sci-Fi Orbital Holographic Ring with subtle dashes
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            primaryGlowColor.copy(alpha = 0.0f),
                            primaryGlowColor.copy(alpha = 0.65f),
                            secondaryGlowColor.copy(alpha = 0.8f),
                            primaryGlowColor.copy(alpha = 0.0f)
                        ),
                        center = center
                    ),
                    radius = baseRadius * 1.05f,
                    style = Stroke(
                        width = 1.5.dp.toPx()
                    )
                )
            }

            // 5. High-contrast center core highlight (subtle radial glint)
            Box(
                modifier = Modifier
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(
                                    alpha = when (state) {
                                        OrbVisualState.SPEAKING -> 0.45f + (normalizedAudio * 0.35f)
                                        OrbVisualState.PROCESSING -> 0.35f
                                        else -> 0.22f
                                    }
                                ),
                                primaryGlowColor.copy(alpha = 0.15f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Optional Status Badge Pill beneath the Orb
        if (showStateBadge) {
            Spacer(modifier = Modifier.height(8.dp))
            val badgeText = when (state) {
                OrbVisualState.LOOKING -> "LOOKING"
                OrbVisualState.SPEAKING -> "SPEAKING"
                OrbVisualState.PROCESSING -> "PROCESSING"
                OrbVisualState.LISTENING -> "LISTENING"
                OrbVisualState.CLOSING -> "CLOSING"
                OrbVisualState.IDLE -> "READY"
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .shadow(4.dp, RoundedCornerShape(10.dp)),
                color = CyberDarkSurface.copy(alpha = 0.88f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    primaryGlowColor.copy(alpha = 0.7f)
                )
            ) {
                Text(
                    text = badgeText,
                    color = primaryGlowColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}
