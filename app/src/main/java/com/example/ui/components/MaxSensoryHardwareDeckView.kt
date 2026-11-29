package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.max.hardware.MaxImuKinematicGestureEngine
import com.example.system.max.hardware.MaxKernelTelemetryEngine
import com.example.system.max.sensory.MaxHapticSynthesisEngine
import com.example.system.max.sensory.MaxSpatializedHrtfAudioEngine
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
import java.util.Locale

@Composable
fun MaxSensoryHardwareDeckView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hrtfEngine = remember { MaxSpatializedHrtfAudioEngine.getInstance(context) }
    val hapticEngine = remember { MaxHapticSynthesisEngine.getInstance(context) }
    val imuEngine = remember { MaxImuKinematicGestureEngine.getInstance(context) }
    val kernelEngine = remember { MaxKernelTelemetryEngine.getInstance(context) }

    val audioProfile by hrtfEngine.currentProfile.collectAsState()
    val isSpatialActive by hrtfEngine.isSpatialAudioActive.collectAsState()
    val isHapticActive by hapticEngine.isHapticsEnabled.collectAsState()
    val imuTelemetry by imuEngine.telemetry.collectAsState()
    val kernelMetrics by kernelEngine.metrics.collectAsState()

    DisposableEffect(Unit) {
        imuEngine.startListening()
        onDispose {
            imuEngine.stopListening()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("max_sensory_hardware_deck"),
        shape = RoundedCornerShape(14.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PHASE 1 & 2: SENSORY & KERNEL REALISM",
                            color = NeonCyan,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "HRTF 3D Audio • Waveform Haptics • IMU Gestures • Linux Kernel",
                            color = CyberTextSecondary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 1: Phase 1 (Sensory Realism)
            Text(
                text = "PHASE 1: SPATIAL AUDIO & HAPTIC SYNTHESIS",
                color = NeonPurple,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Spatial Audio Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BINAURAL HRTF", color = NeonPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isSpatialActive) NeonEmerald else CyberTextMuted)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pan: ${(audioProfile.azimuthDegrees).toInt()}° | L: ${String.format(Locale.US, "%.1f", audioProfile.leftGain)} R: ${String.format(Locale.US, "%.1f", audioProfile.rightGain)}",
                            color = CyberTextPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                hrtfEngine.speakSpatialized("Spatialized HRTF audio confirmed on left azimuth.", "AURA", -60f, 1.2f)
                                Toast.makeText(context, "Testing 3D Spatial Audio (Left Azimuth)", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().height(30.dp)
                        ) {
                            Text("TEST 3D AUDIO", color = NeonPurple, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Haptic Waveform Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("WAVEFORM HAPTICS", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isHapticActive) NeonEmerald else CyberTextMuted)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Snap • Resonance • Alert",
                            color = CyberTextPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                hapticEngine.triggerPattern(MaxHapticSynthesisEngine.HapticPattern.QUANTUM_CIPHER_SNAP)
                                Toast.makeText(context, "Triggered Quantum Cipher Snap Haptic", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().height(30.dp)
                        ) {
                            Text("PULSE HAPTIC", color = NeonCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 2: Phase 2 (Hardware Integration & Realism)
            Text(
                text = "PHASE 2: PHYSICAL IMU KINEMATICS & LINUX KERNEL",
                color = NeonEmerald,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // IMU Gesture Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("PHYSICAL IMU GESTURES", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "G-Force: ${String.format(Locale.US, "%.2f", imuTelemetry.gForce)}G",
                            color = CyberTextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Gesture: ${imuTelemetry.lastRecognizedGesture}",
                            color = NeonAmber,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Pitch: ${imuTelemetry.pitchDeg.toInt()}° | Roll: ${imuTelemetry.rollDeg.toInt()}°",
                            color = CyberTextSecondary,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Linux Kernel Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("LINUX KERNEL TELEMETRY", color = NeonAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "RAM: ${kernelMetrics.availableMemMb}MB / ${kernelMetrics.totalMemMb}MB",
                            color = CyberTextPrimary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Thermal: ${kernelMetrics.batteryTempCelsius}°C (${kernelMetrics.thermalThrottleState})",
                            color = if (kernelMetrics.batteryTempCelsius > 40f) NeonAmber else NeonEmerald,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Gov: ${kernelMetrics.governor} • Up: ${kernelMetrics.uptimeSeconds}s",
                            color = CyberTextSecondary,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
