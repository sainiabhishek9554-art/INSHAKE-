package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HologramOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate_angle"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_angle"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val effectiveScale = when {
        isSpeaking -> 1.0f + (audioLevel * 0.25f)
        isListening -> pulseScale + (audioLevel * 0.3f)
        isThinking -> pulseScale
        else -> 1.0f
    }

    val primaryColor = when {
        isListening -> NeonEmerald
        isSpeaking -> NeonCyan
        isThinking -> NeonPurple
        else -> NeonCyan
    }

    val glowColor = primaryColor.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .size(size)
            .scale(effectiveScale)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // Outer glow rings canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            if (minDim <= 0f) return@Canvas
            val rawRadius = minDim / 2 - 8.dp.toPx()
            if (rawRadius <= 1f) return@Canvas
            val radius = rawRadius
            val center = Offset(this.size.width / 2, this.size.height / 2)
            val glowRadius = (radius * 1.35f).coerceAtLeast(1f)

            // Ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.28f), primaryColor.copy(alpha = 0.05f), Color.Transparent),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )

            // Orbital Ring 1
            drawCircle(
                color = primaryColor.copy(alpha = 0.4f),
                radius = (radius * 0.95f).coerceAtLeast(1f),
                center = center,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), rotation)
                )
            )

            // Orbital Ring 2 (Dashed)
            drawCircle(
                color = NeonEmerald.copy(alpha = 0.5f),
                radius = (radius * 0.78f).coerceAtLeast(1f),
                center = center,
                style = Stroke(
                    width = 1.5f.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(25f, 20f), counterRotation)
                )
            )

            // Core Energy Sphere
            val coreRadius = (radius * 0.6f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.9f),
                        primaryColor,
                        CyberDarkSurface
                    ),
                    center = center - Offset(radius * 0.2f, radius * 0.2f),
                    radius = coreRadius
                ),
                radius = (radius * 0.58f).coerceAtLeast(1f),
                center = center
            )
        }
    }
}

@Composable
fun AudioWaveformVisualizer(
    isListening: Boolean,
    isSpeaking: Boolean,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 16
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave_bars")
    val waveOffsets = List(barCount) { index ->
        val duration = 400 + (index * 60)
        infiniteTransition.animateFloat(
            initialValue = 0.15f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar_$index"
        )
    }

    Row(
        modifier = modifier
            .height(36.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val active = isListening || isSpeaking
        val color = if (isListening) NeonEmerald else NeonCyan

        waveOffsets.forEachIndexed { index, animVal ->
            val dynamicHeight = if (active) {
                val base = animVal.value
                val responsive = (base + audioLevel).coerceIn(0.12f, 1f)
                (36 * responsive).dp
            } else {
                4.dp
            }

            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(dynamicHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                color,
                                color.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyberCardBorder,
    glowColor: Color = NeonCyan.copy(alpha = 0.08f),
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glowColor,
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun NeonBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = NeonCyan,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    color: Color = NeonCyan
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (active) color.copy(alpha = 0.25f) else CyberDarkSurface,
        border = BorderStroke(1.dp, if (active) color else CyberCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) color else CyberTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (active) CyberTextPrimary else CyberTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Infinite scan-line overlay animation for Holographic Float HUD using a Canvas component
 * that draws a semi-transparent horizontal gradient moving vertically across the screen.
 */
@Composable
fun HolographicScanLineOverlay(
    modifier: Modifier = Modifier,
    scanLineColor: Color = NeonCyan,
    durationMillis: Int = 3200,
    lineHeight: Dp = 64.dp,
    alpha: Float = 0.35f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "holographic_scanline_transition")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "holographic_scanline_progress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val scanY = height * scanProgress
        val bandHeightPx = lineHeight.toPx()

        // 1. Semi-transparent horizontal gradient moving vertically across the screen
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    scanLineColor.copy(alpha = alpha * 0.25f),
                    scanLineColor.copy(alpha = alpha * 0.75f),
                    scanLineColor.copy(alpha = alpha),
                    scanLineColor.copy(alpha = alpha * 0.6f),
                    scanLineColor.copy(alpha = alpha * 0.15f),
                    Color.Transparent
                ),
                startY = scanY - bandHeightPx / 2,
                endY = scanY + bandHeightPx / 2
            ),
            topLeft = Offset(0f, (scanY - bandHeightPx / 2).coerceAtLeast(0f)),
            size = androidx.compose.ui.geometry.Size(width, bandHeightPx)
        )

        // 2. High-intensity center laser beam with horizontal glow
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    scanLineColor.copy(alpha = alpha * 0.6f),
                    Color.White.copy(alpha = alpha * 0.95f),
                    scanLineColor.copy(alpha = alpha * 0.6f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, scanY),
            end = Offset(width, scanY),
            strokeWidth = 2.dp.toPx()
        )

        // 3. Fine holographic CRT scan-lines overlay across the viewport
        val gridStep = 5.dp.toPx()
        var currentY = 0f
        while (currentY < height) {
            drawLine(
                color = Color.Black.copy(alpha = 0.09f),
                start = Offset(0f, currentY),
                end = Offset(width, currentY),
                strokeWidth = 1.dp.toPx()
            )
            currentY += gridStep
        }
    }
}
