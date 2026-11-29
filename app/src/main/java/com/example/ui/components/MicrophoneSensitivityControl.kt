package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MicNoiseProfile
import com.example.ui.InshakeViewModel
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

@Composable
fun MicrophoneSensitivityControlPanel(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val thresholdDb by viewModel.micSensitivityThresholdDb.collectAsState()
    val activeProfile by viewModel.selectedMicProfile.collectAsState()
    val isNsEnabled by viewModel.isNoiseSuppressionEnabled.collectAsState()
    val isAecEnabled by viewModel.isAecEnabled.collectAsState()
    val noiseFloorDb by viewModel.calibratedNoiseFloorDb.collectAsState()
    val isCalibrating by viewModel.isCalibratingNoiseFloor.collectAsState()
    val calibrationProgress by viewModel.calibrationProgress.collectAsState()
    val rmsLevel by viewModel.rmsAudioLevel.collectAsState()
    val peakHoldRms by viewModel.peakHoldRms.collectAsState()
    val isTriggerActive by viewModel.isTriggerAboveGate.collectAsState()
    val voiceStatus by viewModel.lastVoiceTriggerStatus.collectAsState()
    val isListening by viewModel.voiceManager.isListening.collectAsState()

    val animatedRms by animateFloatAsState(
        targetValue = rmsLevel,
        animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing),
        label = "rms_meter"
    )

    val animatedPeak by animateFloatAsState(
        targetValue = peakHoldRms,
        animationSpec = tween(durationMillis = 100),
        label = "peak_meter"
    )

    CyberCard(borderColor = NeonCyan, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isTriggerActive) NeonEmerald.copy(alpha = 0.25f) else NeonCyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (isTriggerActive) NeonEmerald else NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "MICROPHONE TRIGGER SENSITIVITY",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Noise gate & acoustic filter settings for voice commands",
                            color = CyberTextMuted,
                            fontSize = 10.5.sp
                        )
                    }
                }

                NeonBadge(
                    text = if (isTriggerActive) "TRIGGER PASSED" else "NOISE GATE CLOSED",
                    color = if (isTriggerActive) NeonEmerald else NeonAmber
                )
            }

            // 📊 Live Audio VU Meter & Gate Indicator
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, if (isTriggerActive) NeonEmerald.copy(alpha = 0.6f) else CyberCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE AUDIO RMS METER",
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Signal: ${"%.1f".format(rmsLevel * 10f)} dB • Gate: ${"%.1f".format(thresholdDb)} dB",
                            color = if (isTriggerActive) NeonEmerald else CyberTextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Dual Bar Meter: Signal + Gate
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyberBlack)
                            .border(1.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                    ) {
                        // Incoming Signal Fill
                        val barColor by animateColorAsState(
                            targetValue = if (isTriggerActive) NeonEmerald else NeonCyan.copy(alpha = 0.7f),
                            label = "bar_color"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedRms.coerceIn(0f, 1f))
                                .height(20.dp)
                                .background(barColor)
                        )

                        // Peak Hold Marker
                        if (animatedPeak > 0.05f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedPeak.coerceIn(0f, 1f))
                                    .height(20.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(2.dp)
                                        .height(20.dp)
                                        .background(NeonAmber)
                                )
                            }
                        }

                        // Sensitivity Threshold Gate Vertical Line
                        val gateFraction = (thresholdDb / 10f).coerceIn(0.05f, 0.95f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(gateFraction)
                                .height(20.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(3.dp)
                                    .height(20.dp)
                                    .background(Color.White)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0 dB (Whisper)", color = CyberTextMuted, fontSize = 9.5.sp)
                        Text("Gate Marker", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        Text("10 dB (Loud)", color = CyberTextMuted, fontSize = 9.5.sp)
                    }
                }
            }

            // 🎛️ Noise Environment Preset Profile Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "NOISE ENVIRONMENT PRESETS:",
                    color = CyberTextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MicNoiseProfile.values()) { profile ->
                        val isSelected = activeProfile == profile
                        val badgeColor = if (isSelected) NeonCyan else CyberCardBorder

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setMicNoiseProfile(profile) }
                                .testTag("mic_preset_${profile.name.lowercase()}"),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.18f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, badgeColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(profile.icon, fontSize = 12.sp)
                                Column {
                                    Text(
                                        text = profile.title,
                                        color = if (isSelected) NeonCyan else CyberTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${"%.1f".format(profile.thresholdDb)} dB Gate",
                                        color = CyberTextMuted,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = activeProfile.description,
                    color = CyberTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // 🎚️ Trigger Sensitivity Threshold Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MANUAL TRIGGER THRESHOLD GATE",
                        color = CyberTextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${"%.1f".format(thresholdDb)} dB RMS",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Slider(
                    value = thresholdDb,
                    onValueChange = { viewModel.setMicSensitivityThreshold(it) },
                    valueRange = 0.5f..9.5f,
                    steps = 18,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = CyberDarkSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mic_sensitivity_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Low Gate (High Sensitivity)", color = CyberTextMuted, fontSize = 10.sp)
                    Text("High Gate (Rejects Noise)", color = CyberTextMuted, fontSize = 10.sp)
                }
            }

            // 🎯 Ambient Noise Floor Auto-Calibration Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Text(
                                text = "AMBIENT NOISE AUTO-CALIBRATION",
                                color = NeonPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Text(
                            text = "Floor: ${"%.1f".format(noiseFloorDb)} dB",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Text(
                        text = "Samples 3 seconds of background room audio to automatically calibrate the optimal noise gate threshold for your environment.",
                        color = CyberTextSecondary,
                        fontSize = 11.sp
                    )

                    if (isCalibrating) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { calibrationProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = NeonPurple,
                                trackColor = CyberBlack
                            )
                            Text(
                                text = "🎙️ Listening to room noise floor... Please do not speak (${(calibrationProgress * 100).toInt()}%)",
                                color = NeonPurple,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.startAmbientNoiseCalibration() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("calibrate_noise_button"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Icon(Icons.Default.NoiseAware, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CALIBRATE ROOM NOISE FLOOR (3S)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 🛠️ Hardware & Acoustic Filters (NS & AEC)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ACOUSTIC SIGNAL PROCESSING FILTERS:",
                    color = CyberTextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Noise Suppression (NS)", color = CyberTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text("Attenuate background AC, fan, and ambient hums", color = CyberTextMuted, fontSize = 10.5.sp)
                    }
                    Switch(
                        checked = isNsEnabled,
                        onCheckedChange = { viewModel.toggleNoiseSuppression() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberBlack,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = CyberTextMuted,
                            uncheckedTrackColor = CyberDarkSurface
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Acoustic Echo Cancellation (AEC)", color = CyberTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text("Prevent TTS speaker audio from re-triggering microphone", color = CyberTextMuted, fontSize = 10.5.sp)
                    }
                    Switch(
                        checked = isAecEnabled,
                        onCheckedChange = { viewModel.toggleAec() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberBlack,
                            checkedTrackColor = NeonEmerald,
                            uncheckedThumbColor = CyberTextMuted,
                            uncheckedTrackColor = CyberDarkSurface
                        )
                    )
                }
            }

            // 🎙️ Live Voice Command Test & Listener Toggle Button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = voiceStatus,
                            color = if (isListening) NeonEmerald else CyberTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (isListening) {
                                viewModel.voiceManager.stopListening()
                            } else {
                                viewModel.voiceManager.startListening()
                            }
                        },
                        modifier = Modifier.height(32.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, if (isListening) NeonEmerald else NeonCyan)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (isListening) NeonEmerald else NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isListening) "STOP TEST" else "TEST MIC",
                            color = if (isListening) NeonEmerald else NeonCyan,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
