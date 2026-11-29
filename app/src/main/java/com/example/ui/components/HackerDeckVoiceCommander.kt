package com.example.ui.components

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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InshakeViewModel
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
import kotlin.math.sin

@Composable
fun HackerDeckVoiceCommanderBar(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val isListening by viewModel.isHackerVoiceListening.collectAsState()
    val lastCommand by viewModel.hackerVoiceLastCommand.collectAsState()
    val feedbackMessage by viewModel.hackerVoiceFeedback.collectAsState()
    val rmsLevel by viewModel.voiceManager.rmsAudioLevel.collectAsState()
    var showSensitivityPanel by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "voice_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    CyberCard(
        borderColor = if (isListening) NeonCoral else NeonCyan,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header Row: Title, Status, and Mic Trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isListening) NeonCoral.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.15f))
                            .border(BorderStroke(1.dp, if (isListening) NeonCoral else NeonCyan), CircleShape)
                            .clickable { viewModel.toggleHackerDeckVoiceListening() }
                            .testTag("hacker_voice_mic_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = "Hacker Voice Command",
                            tint = if (isListening) NeonCoral else NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "HACKER DECK VOICE LISTENER",
                                color = if (isListening) NeonCoral else NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.8.sp
                            )
                            if (isListening) {
                                NeonBadge("LISTENING", color = NeonCoral)
                            } else {
                                NeonBadge("STANDBY", color = NeonEmerald)
                            }
                        }
                        Text(
                            text = if (isListening) "Speak command: 'Engage Lockdown' or 'Analyze Signals'" else "Tap microphone or say voice commands below",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Audio Waveform & Sensitivity Settings Quick Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isListening) {
                        LiveAudioWaveformCanvas(
                            rmsLevel = rmsLevel,
                            modifier = Modifier
                                .width(46.dp)
                                .height(24.dp)
                        )
                    }
                    IconButton(
                        onClick = { showSensitivityPanel = !showSensitivityPanel },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (showSensitivityPanel) NeonAmber.copy(alpha = 0.2f) else Color.Transparent, RoundedCornerShape(6.dp))
                            .border(1.dp, if (showSensitivityPanel) NeonAmber else CyberCardBorder, RoundedCornerShape(6.dp))
                            .testTag("mic_sensitivity_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Mic Sensitivity & Noise Calibration",
                            tint = if (showSensitivityPanel) NeonAmber else CyberTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Expandable Microphone Sensitivity & Noise Profile UI Panel
            AnimatedVisibility(visible = showSensitivityPanel) {
                MicrophoneSensitivityControlPanel(
                    viewModel = viewModel,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Real-time Transcript & Feedback Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, if (isListening) NeonCoral.copy(alpha = 0.4f) else CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    if (lastCommand.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("TRANSCRIPT:", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "\"$lastCommand\"",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Text(
                        text = feedbackMessage,
                        color = if (feedbackMessage.contains("LOCKDOWN") || feedbackMessage.contains("⚡")) NeonCoral else NeonCyan,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Quick Voice Trigger Chips
            Text(
                text = "SUPPORTED VOICE COMMANDS (TAP TO EXECUTE):",
                color = CyberTextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val voiceShortcuts = listOf(
                    "🚨 Engage Lockdown" to "Engage Lockdown",
                    "📡 Analyze Signals" to "Analyze Signals",
                    "🛡️ Disarm Lockdown" to "Disarm Lockdown",
                    "🛰️ Proximity Radar" to "Proximity Radar",
                    "🔴 Defcon 1" to "Defcon 1",
                    "⚡ Auto Mitigate" to "Auto Mitigate",
                    "📁 Export JSON" to "Export JSON"
                )

                items(voiceShortcuts) { (label, command) ->
                    Surface(
                        onClick = {
                            viewModel.executeHackerVoiceCommand(command)
                            viewModel.phoneController.hapticTick()
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            command.contains("Lockdown") -> NeonCoral.copy(alpha = 0.15f)
                            command.contains("Analyze") || command.contains("Radar") -> NeonCyan.copy(alpha = 0.15f)
                            else -> CyberCardSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                command.contains("Lockdown") -> NeonCoral.copy(alpha = 0.5f)
                                command.contains("Analyze") || command.contains("Radar") -> NeonCyan.copy(alpha = 0.5f)
                                else -> CyberCardBorder
                            }
                        ),
                        modifier = Modifier.testTag("voice_cmd_chip_${command.replace(" ", "_").lowercase()}")
                    ) {
                        Text(
                            text = label,
                            color = when {
                                command.contains("Lockdown") -> NeonCoral
                                command.contains("Analyze") || command.contains("Radar") -> NeonCyan
                                else -> CyberTextSecondary
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveAudioWaveformCanvas(
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val barCount = 7
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val barWidth = size.width / (barCount * 1.6f)
        val spacing = (size.width - (barCount * barWidth)) / (barCount - 1)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val wave = (sin(phase + i * 0.9f) + 1f) / 2f
            val dynamicHeight = (size.height * (0.2f + 0.8f * (rmsLevel * 0.7f + wave * 0.3f))).coerceIn(4.dp.toPx(), size.height)
            val x = i * (barWidth + spacing) + barWidth / 2f

            drawLine(
                color = if (rmsLevel > 0.4f) NeonCoral else NeonCyan,
                start = Offset(x, centerY - dynamicHeight / 2f),
                end = Offset(x, centerY + dynamicHeight / 2f),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
