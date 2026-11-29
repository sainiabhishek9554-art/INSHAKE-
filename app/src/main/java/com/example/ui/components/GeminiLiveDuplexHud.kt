package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.system.live.DuplexConnectionState
import com.example.system.live.GeminiLiveDuplexEngine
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

/**
 * Gemini Live Duplex HUD: Full-duplex interactive multimodal streaming cockpit.
 * Real-time continuous voice, camera sight visual streaming, barge-in, and microsecond telemetry.
 */
@Composable
fun GeminiLiveDuplexHudDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val duplexEngine = remember { GeminiLiveDuplexEngine.getInstance(context) }

    val connectionState by duplexEngine.connectionState.collectAsState()
    val userEnergy by duplexEngine.userSpeechEnergy.collectAsState()
    val aiEnergy by duplexEngine.aiSpeechEnergy.collectAsState()
    val rttLatency by duplexEngine.rttLatencyMs.collectAsState()
    val tokensSent by duplexEngine.tokensSent.collectAsState()
    val tokensReceived by duplexEngine.tokensReceived.collectAsState()
    val aiTranscript by duplexEngine.lastAiTranscript.collectAsState()
    val isMicMuted by duplexEngine.isMicMuted.collectAsState()
    val isSightActive by duplexEngine.isCameraSightActive.collectAsState()
    val activeVoice by duplexEngine.activeVoice.collectAsState()
    val statusMsg by duplexEngine.statusMessage.collectAsState()

    val voices = listOf("Puck", "Charon", "Aoede", "Fenrir", "Kore")

    Dialog(
        onDismissRequest = {
            duplexEngine.stopLiveSession()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBlack.copy(alpha = 0.96f))
                .testTag("gemini_live_duplex_hud"),
            color = CyberBlack.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header & Telemetry Strip
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = when (connectionState) {
                                    DuplexConnectionState.LIVE_DUPLEX_ACTIVE -> NeonEmerald
                                    DuplexConnectionState.CONNECTING -> NeonAmber
                                    DuplexConnectionState.FALLBACK_EMULATION -> NeonPurple
                                    else -> NeonCoral
                                },
                                modifier = Modifier.size(10.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GEMINI MULTIMODAL LIVE DUPLEX",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                duplexEngine.stopLiveSession()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("close_live_duplex_btn")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close Live Duplex",
                                tint = CyberTextSecondary
                            )
                        }
                    }

                    // Telemetry Bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberDarkSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RTT: ${rttLatency}ms",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "UP: ${tokensSent}t",
                                color = CyberTextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "DOWN: ${tokensReceived}t",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (connectionState == DuplexConnectionState.LIVE_DUPLEX_ACTIVE) "BIDI PCM 24k" else "EDGE FALLBACK",
                                color = if (connectionState == DuplexConnectionState.LIVE_DUPLEX_ACTIVE) NeonCyan else NeonAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Central Visual Resonance Engine
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    DualNeuralOrbVisualizer(
                        userEnergy = userEnergy,
                        aiEnergy = aiEnergy,
                        isStreaming = connectionState == DuplexConnectionState.LIVE_DUPLEX_ACTIVE || connectionState == DuplexConnectionState.FALLBACK_EMULATION
                    )

                    // Sight Viewfinder overlay when camera is enabled
                    if (isSightActive) {
                        Box(
                            modifier = Modifier
                                .size(180.dp, 130.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberCardSurface.copy(alpha = 0.85f))
                                .border(1.dp, NeonCyan, RoundedCornerShape(12.dp))
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "LIVE SIGHT 1FPS",
                                        color = NeonCyan,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        Icons.Default.Visibility,
                                        contentDescription = "Sight Active",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(80.dp)
                                        .border(0.5.dp, NeonEmerald.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "RETICLE TRACKING: NOMINAL\nSPATIAL FOCUS: AUTO",
                                        color = CyberTextMuted,
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // Live AI Speech Transcript & Status Banner
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = statusMsg,
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = CyberDarkSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = if (aiTranscript.isNotEmpty()) aiTranscript else "Listening to continuous duplex audio... speak freely.",
                                color = if (aiTranscript.isNotEmpty()) CyberTextPrimary else CyberTextMuted,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.SansSerif,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Voice Persona Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VOICE PRESET:",
                        color = CyberTextMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(voices) { voice ->
                            val isSelected = voice == activeVoice
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) NeonCyan else CyberCardBorder
                                ),
                                modifier = Modifier
                                    .clickable { duplexEngine.setVoice(voice) }
                                    .testTag("voice_pill_$voice")
                            ) {
                                Text(
                                    text = voice,
                                    color = if (isSelected) NeonCyan else CyberTextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Cockpit Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mic Mute Toggle
                    IconButton(
                        onClick = { duplexEngine.toggleMicMute() },
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                if (isMicMuted) NeonCoral.copy(alpha = 0.2f) else CyberDarkSurface,
                                CircleShape
                            )
                            .border(
                                1.dp,
                                if (isMicMuted) NeonCoral else CyberCardBorder,
                                CircleShape
                            )
                            .testTag("duplex_mic_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Toggle Mic",
                            tint = if (isMicMuted) NeonCoral else NeonCyan
                        )
                    }

                    // Main Start/Connect or Barge-In Interruption Button
                    if (connectionState == DuplexConnectionState.LIVE_DUPLEX_ACTIVE ||
                        connectionState == DuplexConnectionState.FALLBACK_EMULATION
                    ) {
                        Button(
                            onClick = { duplexEngine.handleBargeIn() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCoral.copy(alpha = 0.25f),
                                contentColor = NeonCoral
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCoral),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("barge_in_btn")
                        ) {
                            Icon(Icons.Default.PauseCircle, contentDescription = "Interrupt", tint = NeonCoral)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "BARGE-IN",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        Button(
                            onClick = { duplexEngine.startLiveSession() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonEmerald.copy(alpha = 0.25f),
                                contentColor = NeonEmerald
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonEmerald),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("start_duplex_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Connect", tint = NeonEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "CONNECT LIVE",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Sight Camera Viewfinder Toggle
                    IconButton(
                        onClick = { duplexEngine.toggleCameraSight() },
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                if (isSightActive) NeonEmerald.copy(alpha = 0.2f) else CyberDarkSurface,
                                CircleShape
                            )
                            .border(
                                1.dp,
                                if (isSightActive) NeonEmerald else CyberCardBorder,
                                CircleShape
                            )
                            .testTag("duplex_sight_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isSightActive) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = "Toggle Sight",
                            tint = if (isSightActive) NeonEmerald else CyberTextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated Dual Neural Resonance Orbit Visualizer:
 * Visualizes user mic energy (Cyan waves) colliding with AI synthetic speech (Coral/Emerald waves).
 */
@Composable
fun DualNeuralOrbVisualizer(
    userEnergy: Float,
    aiEnergy: Float,
    isStreaming: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbit_pulse")
    val pulseRatio by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_anim"
    )

    Canvas(
        modifier = Modifier
            .size(240.dp)
            .testTag("neural_orbit_canvas")
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.width / 3.4f

        // Ambient cyber glow rings
        drawCircle(
            color = CyberCardBorder.copy(alpha = 0.25f),
            radius = baseRadius * 1.4f,
            center = center,
            style = Stroke(width = 1.5f)
        )

        // Outer AI speech energy wave (Emerald / Purple)
        val aiRadius = baseRadius * (1f + (aiEnergy * 0.9f)) * if (isStreaming) pulseRatio else 1f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonEmerald.copy(alpha = 0.35f * aiEnergy.coerceAtLeast(0.15f)), Color.Transparent),
                center = center,
                radius = aiRadius
            ),
            radius = aiRadius,
            center = center
        )
        drawCircle(
            color = NeonEmerald.copy(alpha = (aiEnergy * 0.8f).coerceIn(0.2f, 1f)),
            radius = aiRadius,
            center = center,
            style = Stroke(width = 2.5f)
        )

        // Inner User voice energy wave (Cyan)
        val userRadius = baseRadius * 0.75f * (1f + (userEnergy * 0.8f))
        drawCircle(
            color = NeonCyan.copy(alpha = (userEnergy * 0.9f).coerceIn(0.2f, 1f)),
            radius = userRadius,
            center = center,
            style = Stroke(width = 2.5f)
        )

        // Center Core Beacon
        val coreColor = if (aiEnergy > 0.1f) NeonEmerald else if (userEnergy > 0.1f) NeonCyan else NeonPurple
        drawCircle(
            color = coreColor,
            radius = 16f * (1f + (userEnergy + aiEnergy)),
            center = center
        )
    }
}
