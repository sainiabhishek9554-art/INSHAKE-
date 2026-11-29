package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlin.math.cos
import kotlin.math.sin

/**
 * Phase 3: Interactive 3D Gyro Physics Holographic Orb with Particle Resonance.
 */
@Composable
fun JarvisHologram3dPhysicsOrb(
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    pitchTilt: Float = 0f,
    rollTilt: Float = 0f,
    resonanceLevel: Float = 0.5f,
    isActive: Boolean = true,
    primaryColor: Color = NeonCyan,
    secondaryColor: Color = NeonPurple
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_rotation")

    val baseRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "base_rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(-60f, 60f)
                        dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-60f, 60f)
                    },
                    onDragEnd = {
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(
                x = size.toPx() / 2f + dragOffsetX + (rollTilt * 0.8f).coerceIn(-30f, 30f),
                y = size.toPx() / 2f + dragOffsetY + (pitchTilt * 0.8f).coerceIn(-30f, 30f)
            )
            val radius = (size.toPx() / 2.6f) * pulseScale

            // Background Radial Glow Aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.45f),
                        secondaryColor.copy(alpha = 0.2f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.5f
                ),
                radius = radius * 1.5f,
                center = center
            )

            // Outer Orbit Ring 1 (Rotates Clockwise)
            rotate(baseRotation, pivot = center) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.85f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.5f)
                )

                // Orbit Nodes / Satellites
                for (i in 0 until 4) {
                    val angle = Math.toRadians((i * 90.0))
                    val nodeX = center.x + radius * cos(angle).toFloat()
                    val nodeY = center.y + radius * sin(angle).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) primaryColor else secondaryColor,
                        radius = 4.5f,
                        center = Offset(nodeX, nodeY)
                    )
                }
            }

            // Inner Quantum Orbit Ring 2 (Rotates Counter-Clockwise)
            rotate(-baseRotation * 1.4f, pivot = center) {
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.75f),
                    radius = radius * 0.72f,
                    center = center,
                    style = Stroke(width = 2f)
                )

                for (i in 0 until 6) {
                    val angle = Math.toRadians((i * 60.0))
                    val nodeX = center.x + (radius * 0.72f) * cos(angle).toFloat()
                    val nodeY = center.y + (radius * 0.72f) * sin(angle).toFloat()
                    drawCircle(
                        color = NeonAmber,
                        radius = 3f,
                        center = Offset(nodeX, nodeY)
                    )
                }
            }

            // Central Core Resonance Orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        primaryColor,
                        secondaryColor
                    ),
                    center = center,
                    radius = radius * 0.45f
                ),
                radius = radius * 0.45f,
                center = center
            )

            // Equatorial Horizon Ring (Tilted 3D Ellipse simulation)
            rotate(baseRotation * 0.6f + pitchTilt, pivot = center) {
                drawOval(
                    color = primaryColor.copy(alpha = 0.6f),
                    topLeft = Offset(center.x - radius * 1.15f, center.y - (radius * 0.35f)),
                    size = androidx.compose.ui.geometry.Size(radius * 2.3f, radius * 0.7f),
                    style = Stroke(width = 1.8f)
                )
            }
        }
    }
}
