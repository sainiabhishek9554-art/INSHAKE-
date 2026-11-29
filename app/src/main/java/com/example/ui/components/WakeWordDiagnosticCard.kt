package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.system.FloatModeManager
import com.example.system.WakeWordDetector
import com.example.system.WakeWordService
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
import com.example.ui.theme.NeonCoral

/**
 * WakeWordDiagnosticCard:
 * A comprehensive real-time diagnostic component for the Porcupine and Acoustic Wake Word engine.
 * Displays live listening status, permission checks, RMS meters, hardware source, and instant test triggers.
 */
@Composable
fun WakeWordDiagnosticCard(
    modifier: Modifier = Modifier,
    onTestWakeTrigger: (() -> Unit)? = null,
    onRestartEngine: (() -> Unit)? = null,
    onTogglePause: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val diagnostics by WakeWordDetector.latestDiagnostics.collectAsState()
    val isServiceActive by WakeWordService.isServiceActive.collectAsState()
    val isPausedForBattery by WakeWordService.isPausedForBattery.collectAsState()
    val floatState by FloatModeManager.currentState.collectAsState()

    var isDetailsExpanded by remember { mutableStateOf(false) }

    // Live Permission Check
    var hasRecordAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasRecordAudioPermission = isGranted
        if (isGranted) {
            WakeWordService.resumeService(context)
        }
    }

    val isListening = diagnostics.isListening || (isServiceActive && !isPausedForBattery && hasRecordAudioPermission)
    val hasPermissionError = !hasRecordAudioPermission

    val pulseTransition = rememberInfiniteTransition(label = "diagnostic_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val statusColor = when {
        hasPermissionError -> NeonCoral
        isPausedForBattery -> NeonAmber
        isListening -> NeonEmerald
        else -> NeonCyan
    }

    val statusText = when {
        hasPermissionError -> "PERMISSION REQUIRED (RECORD_AUDIO)"
        isPausedForBattery -> "PAUSED (BATTERY SAVER)"
        floatState == FloatModeManager.FloatState.CAPTURING_COMMAND -> "CAPTURING COMMAND (MIC ACTIVE)"
        floatState == FloatModeManager.FloatState.PROCESSING_AI -> "AI REASONING IN FLIGHT"
        floatState == FloatModeManager.FloatState.SPEAKING_REPLY -> "SPEAKING VOCAL RESPONSE"
        isListening -> "ACTIVELY LISTENING (SILENT STANDBY)"
        else -> "STANDBY (READY TO ARM)"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wake_word_diagnostic_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, if (hasPermissionError) NeonCoral else CyberCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title, Engine Type & Live Pulse Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isListening) statusColor.copy(alpha = pulseAlpha) else statusColor)
                    )
                    Column {
                        Text(
                            text = "PORCUPINE / WAKE ENGINE DIAGNOSTICS",
                            color = CyberTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (diagnostics.isPorcupineActive) "Picovoice Porcupine Hotword Engine"
                            else "Built-In Low-Power Acoustic Cadence Engine",
                            color = if (diagnostics.isPorcupineActive) NeonPurple else NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isListening) "LISTENING" else if (hasPermissionError) "ERR: PERM" else "IDLE",
                        color = statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Divider(color = CyberCardBorder.copy(alpha = 0.5f), thickness = 1.dp)

            // Primary Status Indicator Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (hasPermissionError) Icons.Default.Warning
                        else if (isListening) Icons.Default.Mic
                        else if (isPausedForBattery) Icons.Default.Pause
                        else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = if (hasPermissionError) "Grant microphone permission to enable silent wake-word listening"
                            else "Zero system chimes • Clean mic handoff • Cadence: \"Hey INSHAKE\" / \"Hii Inu\"",
                            color = CyberTextMuted,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            // Permission Warning & Quick Grant Button (If Missing)
            if (hasPermissionError) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = NeonCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MICROPHONE PERMISSION MISSING",
                                color = NeonCoral,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "android.permission.RECORD_AUDIO is denied. Wake-word detector cannot capture audio frames.",
                                color = CyberTextPrimary.copy(alpha = 0.85f),
                                fontSize = 9.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCoral),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("grant_mic_permission_button")
                        ) {
                            Text("GRANT MIC", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Real-Time Audio RMS Meter & Cadence Activity
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE AUDIO RMS METER",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${(diagnostics.rmsLevel * 100).toInt()}% • Detections: ${diagnostics.detectionCount}",
                        color = if (diagnostics.rmsLevel > 0.08f) NeonEmerald else CyberTextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                LinearProgressIndicator(
                    progress = { diagnostics.rmsLevel.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (diagnostics.rmsLevel > 0.15f) NeonEmerald else NeonCyan,
                    trackColor = CyberDarkSurface
                )
            }

            // Grid of Engine Specs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Key Spec 1: Permission
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("PERMISSION", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = if (hasRecordAudioPermission) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (hasRecordAudioPermission) NeonEmerald else NeonCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (hasRecordAudioPermission) "GRANTED" else "DENIED",
                                color = if (hasRecordAudioPermission) NeonEmerald else NeonCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Key Spec 2: Audio Source
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("AUDIO SOURCE", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                        Text(
                            text = diagnostics.audioSource,
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }

                // Key Spec 3: Wake Word
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("HOTWORD", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                        Text(
                            text = "\"Hey INSHAKE\"",
                            color = NeonPurple,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }

            // Quick Diagnostic Action Buttons: TEST WAKE, RESTART ENGINE, EXPAND DETAILS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Test Wake Trigger Button
                Button(
                    onClick = {
                        if (onTestWakeTrigger != null) {
                            onTestWakeTrigger()
                        } else {
                            FloatModeManager.onWakeWordDetected("Hey INSHAKE")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("diag_test_wake_trigger_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(14.dp))
                        Text("TEST", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                // Voice-Lock Setup Button
                Button(
                    onClick = {
                        val intent = android.content.Intent(context, com.example.system.WakeWordEnrollmentActivity::class.java).apply {
                            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(40.dp)
                        .testTag("diag_voice_lock_setup_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("VOICE LOCK", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                // Restart Listener Button
                OutlinedButton(
                    onClick = {
                        if (onRestartEngine != null) {
                            onRestartEngine()
                        } else {
                            WakeWordService.stopServiceSafely(context)
                            WakeWordService.startServiceSafely(context)
                            FloatModeManager.returnToWakeWordListening(context)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("diag_restart_listener_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberTextPrimary),
                    border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = CyberTextPrimary, modifier = Modifier.size(12.dp))
                        Text("RESET", color = CyberTextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                // Details Toggle
                IconButton(
                    onClick = { isDetailsExpanded = !isDetailsExpanded },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("diag_toggle_details_button")
                ) {
                    Icon(
                        imageVector = if (isDetailsExpanded) Icons.Default.Tune else Icons.Default.BugReport,
                        contentDescription = "Toggle Technical Details",
                        tint = if (isDetailsExpanded) NeonCyan else CyberTextMuted
                    )
                }
            }

            // Expandable Technical Specs & Diagnostic Telemetry
            AnimatedVisibility(
                visible = isDetailsExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ENGINE SPECIFICATIONS & TELEMETRY",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "• Sample Rate: 16,000 Hz (16kHz PCM 16-Bit Mono)",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "• Buffer Frame Size: 512 samples (~32ms per processing frame)",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "• Porcupine Access Key: ${if (diagnostics.isPorcupineConfigured) "Configured in Settings" else "Not set (Running zero-dependency offline engine)"}",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "• Mic Handoff Protocol: Atomic AudioRecord stop before SpeechRecognizer acquisition",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "• Background Service: WakeWordService (Microphone Foreground Service)",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "• Supported Wake Keywords: \"Hey INSHAKE\", \"INSHAKE\", \"Hii Inu\", \"Hi Inu\"",
                            color = CyberTextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
