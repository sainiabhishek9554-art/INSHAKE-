package com.example.ui.components

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.InshakeAgslGlowShader
import com.example.system.InshakeAmbientHardwareAdapter
import com.example.system.InshakeSiriGlowOverlayManager
import com.example.system.SiriGlowConfig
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

@Composable
fun SiriGlowSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isGlowEnabled by InshakeSiriGlowOverlayManager.isGlowEnabled.collectAsState()
    val config by InshakeSiriGlowOverlayManager.currentConfig.collectAsState()
    val isPreviewActive by InshakeSiriGlowOverlayManager.isPreviewActive.collectAsState()
    val hasPermission = InshakeSiriGlowOverlayManager.hasOverlayPermission(context)
    val ambientLux by InshakeAmbientHardwareAdapter.getInstance(context).ambientLux.collectAsState()

    var previewMode by remember { mutableStateOf(OrbVisualState.LISTENING) }
    var isExpandedConfig by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(NeonCyan, NeonPurple, NeonCoral))
                ),
                RoundedCornerShape(16.dp)
            ),
        color = CyberDarkSurface.copy(alpha = 0.95f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Ribbon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.2f))
                            .border(1.dp, NeonCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ADVANCED SIRI GLOW ENGINE",
                            color = NeonCyan,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "AGSL Shaders • Punch-Hole Aura • OLED Care",
                            color = CyberTextSecondary,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Switch(
                    checked = isGlowEnabled,
                    onCheckedChange = { enabled ->
                        InshakeSiriGlowOverlayManager.setGlowEnabled(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyberBlack,
                        checkedTrackColor = NeonCyan,
                        uncheckedThumbColor = CyberTextMuted,
                        uncheckedTrackColor = CyberCardBorder
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Permission Status Alert if not granted
            if (!hasPermission) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "OVERLAY PERMISSION REQUIRED",
                                    color = NeonCoral,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Grant 'Display over other apps' to illuminate on lock screen and over apps.",
                                    color = CyberTextSecondary,
                                    fontSize = 8.5.sp,
                                    lineHeight = 11.sp
                                )
                            }
                        }
                        Button(
                            onClick = { InshakeSiriGlowOverlayManager.openOverlayPermissionSettings(context) },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCoral),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("GRANT", color = CyberBlack, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(13.dp))
                    Text(
                        text = "System Overlay Permission Active (Lock Screen & Apps Ready)",
                        color = NeonEmerald,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Real-Time Mini Screen Preview Box with Camera Cutout
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberBlack,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(135.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Siri Glow Border rendered inside preview container
                    InshakeSiriGlowBorder(
                        visualState = previewMode,
                        config = config.copy(
                            cornerRadiusDp = 14.dp,
                            strokeWidthDp = 4.dp,
                            glowBlurRadiusDp = 10.dp,
                            punchHoleTopOffsetDp = 16.dp,
                            punchHoleRadiusDp = 6.dp
                        ),
                        audioRmsLevel = 5.0f
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (previewMode) {
                                OrbVisualState.LISTENING -> "🎙️ LISTENING GLOW (6-Shade Pure Orange)"
                                OrbVisualState.PROCESSING -> "⚡ THINKING GLOW (Amber & Golden Orange)"
                                OrbVisualState.SPEAKING -> "🔊 SPEAKING GLOW (Luminous Orange Core)"
                                else -> "IDLE"
                            },
                            color = CyberTextPrimary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (config.isAgslShaderEnabled && InshakeAgslGlowShader.isSupported())
                                "AGSL GPU Shader Active • Ambient Lux: ${ambientLux.toInt()} lx"
                            else "Multi-Pass GPU Canvas • Ambient Lux: ${ambientLux.toInt()} lx",
                            color = CyberTextMuted,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Interactive Test Mode Selector
            Text(
                text = "INTERACTIVE MODE PREVIEWS:",
                color = NeonCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { previewMode = OrbVisualState.LISTENING },
                    shape = RoundedCornerShape(8.dp),
                    color = if (previewMode == OrbVisualState.LISTENING) NeonCyan.copy(alpha = 0.25f) else CyberBlack,
                    border = BorderStroke(1.dp, if (previewMode == OrbVisualState.LISTENING) NeonCyan else CyberCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("LISTENING", color = NeonCyan, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Surface(
                    onClick = { previewMode = OrbVisualState.PROCESSING },
                    shape = RoundedCornerShape(8.dp),
                    color = if (previewMode == OrbVisualState.PROCESSING) NeonPurple.copy(alpha = 0.25f) else CyberBlack,
                    border = BorderStroke(1.dp, if (previewMode == OrbVisualState.PROCESSING) NeonPurple else CyberCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("THINKING", color = NeonPurple, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Surface(
                    onClick = { previewMode = OrbVisualState.SPEAKING },
                    shape = RoundedCornerShape(8.dp),
                    color = if (previewMode == OrbVisualState.SPEAKING) NeonCoral.copy(alpha = 0.25f) else CyberBlack,
                    border = BorderStroke(1.dp, if (previewMode == OrbVisualState.SPEAKING) NeonCoral else CyberCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("SPEAKING", color = NeonCoral, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Trigger System-Wide Fullscreen Overlay Test Button
            Button(
                onClick = {
                    if (hasPermission) {
                        InshakeSiriGlowOverlayManager.triggerDebugPreview(context, durationMs = 6000L, previewState = previewMode)
                        Toast.makeText(context, "Full screen Siri glow triggered (6s preview)", Toast.LENGTH_SHORT).show()
                    } else {
                        InshakeSiriGlowOverlayManager.openOverlayPermissionSettings(context)
                        Toast.makeText(context, "Please enable 'Display over other apps' first", Toast.LENGTH_LONG).show()
                    }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPreviewActive) NeonEmerald else NeonCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    tint = CyberBlack,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPreviewActive) "OVERLAY ACTIVE ON SCREEN (6s)..." else "TEST FULL SCREEN / LOCK SCREEN OVERLAY",
                    color = CyberBlack,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Expandable Advanced Tech Controls
            Surface(
                onClick = { isExpandedConfig = !isExpandedConfig },
                shape = RoundedCornerShape(6.dp),
                color = CyberBlack,
                border = BorderStroke(1.dp, if (isExpandedConfig) NeonPurple else CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExpandedConfig) "▼ HIDE ADVANCED TECH CONTROLS" else "⚙️ ADVANCED GPU SHADER & HARDWARE TUNING",
                        color = if (isExpandedConfig) NeonPurple else CyberTextSecondary,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Icon(Icons.Default.Settings, contentDescription = null, tint = if (isExpandedConfig) NeonPurple else CyberTextSecondary, modifier = Modifier.size(12.dp))
                }
            }

            if (isExpandedConfig) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberBlack, RoundedCornerShape(8.dp))
                        .border(1.dp, NeonPurple.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Feature Toggles Row 1: AGSL GPU Shader
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AGSL GPU RuntimeShader (Android 13+)", color = NeonCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("Real-time GPU SDF distance math & chromatic dispersion", color = CyberTextMuted, fontSize = 7.5.sp)
                        }
                        Switch(
                            checked = config.isAgslShaderEnabled,
                            onCheckedChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(isAgslShaderEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonCyan)
                        )
                    }

                    // Feature Toggles Row 2: Camera Punch-Hole Flare
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Camera Punch-Hole Aura Flare", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("Pulsing radiant energy corona around front camera lens", color = CyberTextMuted, fontSize = 7.5.sp)
                        }
                        Switch(
                            checked = config.isPunchHoleFlareEnabled,
                            onCheckedChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(isPunchHoleFlareEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonEmerald)
                        )
                    }

                    // Feature Toggles Row 3: Ambient Lux Sensor Adaptation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ambient Lux Sensor Auto-Luminance", color = NeonAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("Auto-dims in dark rooms; boosts HDR vibrancy in daylight", color = CyberTextMuted, fontSize = 7.5.sp)
                        }
                        Switch(
                            checked = config.isAmbientLuxAdaptive,
                            onCheckedChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(isAmbientLuxAdaptive = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonAmber)
                        )
                    }

                    // Feature Toggles Row 4: OLED Anti-Burn-In Sub-Pixel Jitter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OLED Anti-Burn-In Protection", color = NeonPurple, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("Oscillates beam position by ±1.5px to protect OLED phosphors", color = CyberTextMuted, fontSize = 7.5.sp)
                        }
                        Switch(
                            checked = config.isOledAntiBurnInEnabled,
                            onCheckedChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(isOledAntiBurnInEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonPurple)
                        )
                    }

                    // Feature Toggles Row 5: Dual-Beam AI Council Wave Mode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dual-Beam AI Council Orbit Mode", color = NeonCoral, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("Dual counter-orbiting waveforms for multi-agent debates", color = CyberTextMuted, fontSize = 7.5.sp)
                        }
                        Switch(
                            checked = config.isDualBeamCouncilMode,
                            onCheckedChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(isDualBeamCouncilMode = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonCoral)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sliders
                    Text(
                        text = "CORE BEAM THICKNESS: ${config.strokeWidthDp.value.toInt()} dp",
                        color = NeonCyan,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Slider(
                        value = config.strokeWidthDp.value,
                        onValueChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(strokeWidthDp = it.dp)) },
                        valueRange = 3f..14f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )

                    Text(
                        text = "TRAVEL SPEED (LOOP DURATION): ${config.loopDurationMs} ms",
                        color = NeonEmerald,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Slider(
                        value = config.loopDurationMs.toFloat(),
                        onValueChange = { InshakeSiriGlowOverlayManager.updateConfig(config.copy(loopDurationMs = it.toInt())) },
                        valueRange = 1400f..4500f,
                        colors = SliderDefaults.colors(thumbColor = NeonEmerald, activeTrackColor = NeonEmerald)
                    )

                    // Reset button
                    Button(
                        onClick = { InshakeSiriGlowOverlayManager.updateConfig(SiriGlowConfig.DEFAULT) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                        modifier = Modifier.fillMaxWidth().height(30.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = CyberTextPrimary, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESET TO DEFAULT INSHAKE PRESET", color = CyberTextPrimary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
