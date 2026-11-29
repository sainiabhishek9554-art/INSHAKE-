package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.system.max.core.MaxEngine
import com.example.system.max.voice.MaxSpokenPersona
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * Phase 5: Voice Experience & Audio Architecture Control Center.
 * Configures Persona voices, TTS Prosody/Speed/Pitch, Hardware Acoustics (AEC/NS/AGC),
 * Instant Barge-In interruption, and Multi-Turn Continuous Conversation.
 */
@Composable
fun MaxVoiceExperienceDialog(
    maxEngine: MaxEngine,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val voiceCoordinator = maxEngine.voiceCoordinator
    val personaSettings = voiceCoordinator?.personaSettings
    val bargeController = voiceCoordinator?.bargeInController
    val continuousManager = voiceCoordinator?.continuousConversationManager

    val activePersona by personaSettings?.activePersona?.collectAsState() ?: remember { mutableStateOf(MaxSpokenPersona.EXECUTIVE) }
    val speechRate by personaSettings?.speechRate?.collectAsState() ?: remember { mutableStateOf(1.02f) }
    val pitch by personaSettings?.pitch?.collectAsState() ?: remember { mutableStateOf(1.0f) }
    val bargeInEnabled by personaSettings?.bargeInEnabled?.collectAsState() ?: remember { mutableStateOf(true) }
    val autoLangSwitch by personaSettings?.autoLanguageSwitch?.collectAsState() ?: remember { mutableStateOf(true) }

    val isAecSupported by bargeController?.isAecSupported?.collectAsState() ?: remember { mutableStateOf(false) }
    val isNsSupported by bargeController?.isNoiseSuppressorSupported?.collectAsState() ?: remember { mutableStateOf(false) }
    val isAgcSupported by bargeController?.isGainControlSupported?.collectAsState() ?: remember { mutableStateOf(false) }

    val isFollowUpActive by continuousManager?.isFollowUpActive?.collectAsState() ?: remember { mutableStateOf(false) }
    val followUpFraction by continuousManager?.timeRemainingFraction?.collectAsState() ?: remember { mutableStateOf(1.0f) }

    var customWakePhraseInput by remember { mutableStateOf(voiceCoordinator?.getCustomWakePhrase() ?: "Hey Max") }

    val infiniteTransition = rememberInfiniteTransition(label = "VoicePulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "VoicePulseAlpha"
    )

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CyberBlack,
            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.8f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(NeonEmerald.copy(alpha = pulseAlpha))
                        )
                        Column {
                            Text(
                                text = "PHASE 5: VOICE STUDIO",
                                color = NeonEmerald,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Natural Human TTS • AEC Barge-in • Personas",
                                color = CyberTextMuted,
                                fontSize = 9.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismissRequest, modifier = Modifier.size(24.dp)) {
                        Text("✕", color = CyberTextMuted, fontSize = 14.sp)
                    }
                }

                HorizontalDivider(color = CyberCardBorder)

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Spoken Voice Personas
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, CyberCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                    Text("SPOKEN VOICE PERSONA", color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }

                                MaxSpokenPersona.values().forEach { persona ->
                                    val isSelected = persona == activePersona
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) NeonCyan.copy(alpha = 0.12f) else CyberDarkSurface,
                                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            personaSettings?.setPersona(persona)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = persona.title,
                                                    color = if (isSelected) NeonCyan else CyberTextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = persona.description,
                                                    color = CyberTextSecondary,
                                                    fontSize = 9.sp
                                                )
                                            }
                                            if (isSelected) {
                                                Text("ACTIVE", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Prosody, Speed & Pitch Sliders
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, CyberCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(imageVector = Icons.Default.GraphicEq, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                        Text("SPEECH CADENCE & PROSODY", color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }
                                    Button(
                                        onClick = {
                                            val sample = if (activePersona == MaxSpokenPersona.EXECUTIVE) {
                                                "नमस्ते! मैं मैक्स हूँ। मैं आपके सभी कॉल्स, संदेश और ऑटोमेशन संभालने के लिए तैयार हूँ।"
                                            } else if (activePersona == MaxSpokenPersona.CASUAL) {
                                                "Haan bhai! Main MAX hoon. Batao aaj kya plan hai?"
                                            } else {
                                                "MAX Cyber Core online. Standing by for immediate voice directives."
                                            }
                                            voiceCoordinator?.speakAndManageTurn(sample)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(12.dp))
                                            Text("PREVIEW", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Rate Slider
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Speed Rate", color = CyberTextSecondary, fontSize = 10.sp)
                                        Text(String.format("%.2fx", speechRate), color = NeonEmerald, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = speechRate,
                                        onValueChange = { personaSettings?.setSpeechRate(it) },
                                        valueRange = 0.6f..1.6f,
                                        colors = SliderDefaults.colors(thumbColor = NeonEmerald, activeTrackColor = NeonEmerald)
                                    )
                                }

                                // Pitch Slider
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Voice Pitch", color = CyberTextSecondary, fontSize = 10.sp)
                                        Text(String.format("%.2fx", pitch), color = NeonCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = pitch,
                                        onValueChange = { personaSettings?.setPitch(it) },
                                        valueRange = 0.7f..1.4f,
                                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Hardware Acoustics & Barge-In Toggles
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, CyberCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                                    Text("HARDWARE ACOUSTICS & BARGE-IN", color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }

                                // Acoustic Echo Canceler Badge
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Acoustic Echo Cancellation (AEC)", color = CyberTextPrimary, fontSize = 10.5.sp)
                                        Text("Hardware full-duplex speaker filtering", color = CyberTextMuted, fontSize = 8.5.sp)
                                    }
                                    Text(
                                        text = if (isAecSupported) "🟢 HW SUPPORTED" else "🟡 EMULATED",
                                        color = if (isAecSupported) NeonEmerald else NeonAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                // Noise Suppressor Badge
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Noise Suppressor (NS)", color = CyberTextPrimary, fontSize = 10.5.sp)
                                        Text("Background ambient room noise removal", color = CyberTextMuted, fontSize = 8.5.sp)
                                    }
                                    Text(
                                        text = if (isNsSupported) "🟢 HW SUPPORTED" else "🟡 DSP FILTER",
                                        color = if (isNsSupported) NeonEmerald else NeonAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                // Instant Barge-in Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Instant Voice Barge-In", color = CyberTextPrimary, fontSize = 10.5.sp)
                                        Text("Interrupt MAX speech immediately when you speak", color = CyberTextMuted, fontSize = 8.5.sp)
                                    }
                                    Switch(
                                        checked = bargeInEnabled,
                                        onCheckedChange = {
                                            personaSettings?.setBargeInEnabled(it)
                                            bargeController?.setBargeInEnabled(it)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NeonEmerald,
                                            checkedTrackColor = NeonEmerald.copy(alpha = 0.3f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 4. Custom Wake Phrase & Continuous Conversation
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, CyberCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.Mic, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                                    Text("CUSTOM WAKE PHRASE", color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }

                                OutlinedTextField(
                                    value = customWakePhraseInput,
                                    onValueChange = { customWakePhraseInput = it },
                                    label = { Text("Spoken Trigger Phrase", color = CyberTextMuted, fontSize = 10.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonAmber,
                                        unfocusedBorderColor = CyberCardBorder,
                                        focusedTextColor = CyberTextPrimary,
                                        unfocusedTextColor = CyberTextPrimary,
                                        focusedContainerColor = CyberDarkSurface,
                                        unfocusedContainerColor = CyberDarkSurface
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    trailingIcon = {
                                        Button(
                                            onClick = {
                                                voiceCoordinator?.setCustomWakePhrase(customWakePhraseInput)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                                            shape = RoundedCornerShape(4.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier.height(26.dp)
                                        ) {
                                            Text("SET", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Footer Done Button
                Button(
                    onClick = onDismissRequest,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(38.dp)
                ) {
                    Text("DONE", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
