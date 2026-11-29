package com.example.ui.screens

import com.example.system.WakeWordService
import com.example.ui.components.WakeWordDiagnosticCard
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.system.FloatModeManager
import com.example.system.InshakeAccessibilityService
import com.example.system.FloatingOverlayController
import com.example.system.FloatModePhoneController
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.InshakeViewModel
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.GlowingParticleSphereOrb
import com.example.ui.components.HologramOrb
import com.example.ui.components.OrbVisualState
import com.example.ui.components.HolographicScanLineOverlay
import com.example.ui.components.NeonBadge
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material.icons.automirrored.filled.Send

@Composable
fun FloatModeHud(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val isListening by viewModel.voiceManager.isListening.collectAsState()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val audioLevel by viewModel.voiceManager.rmsAudioLevel.collectAsState()
    val transcript by viewModel.voiceManager.recognizedText.collectAsState()
    val isFlowMode by viewModel.isFlowModeActive.collectAsState()
    val isFloatingServiceRunning by viewModel.isFloatingServiceRunning.collectAsState()
    val phoneStatus by viewModel.phoneStatus.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val isWakeWordPaused by viewModel.isWakeWordPaused.collectAsState()
    val floatState by viewModel.floatManagerState.collectAsState()
    val context = LocalContext.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    var totalHudDragY by remember { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { totalHudDragY = 0f },
                    onDragEnd = {
                        if (totalHudDragY > 160f) {
                            viewModel.setFloatMode(false)
                        }
                        totalHudDragY = 0f
                    },
                    onDragCancel = { totalHudDragY = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalHudDragY += dragAmount.y
                    }
                )
            }
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x55030914),
                        Color(0x35061424),
                        Color(0x5502060C)
                    )
                )
            )
    ) {
        // Procedural Cyber Brain Neural Matrix with synaptic nodes, axon firings and rotating cortex rings
        CyberBrainNeuralMatrix(modifier = Modifier.fillMaxSize())

        // Infinite scan-line overlay animation for Holographic Float HUD using a Canvas component
        HolographicScanLineOverlay(
            scanLineColor = NeonCyan,
            durationMillis = 3500,
            lineHeight = 72.dp,
            alpha = 0.18f
        )

        // HUD Content Container
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Glassmorphism Swipe-to-Dismiss Handle Pill
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NeonCyan.copy(alpha = 0.45f))
            )

            // Top HUD Bar: Master Sovereign Identity & Status in Frosted Capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0x400A192A),
                                    Color(0x20061220)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    NeonCyan.copy(alpha = 0.55f),
                                    NeonPurple.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            ),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NeonEmerald)
                            )
                            Text(
                                text = "CYBER BRAIN // FLOAT HUD",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp
                            )
                        }
                        Text(
                            text = "Master: Abhishek Saini (Voice Locked)",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                // Close / Cancel Float Mode Button with frosted rim
                IconButton(
                    onClick = { viewModel.setFloatMode(false) },
                    modifier = Modifier
                        .testTag("float_mode_close_button")
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x352A0A18))
                        .border(1.dp, NeonCoral.copy(alpha = 0.7f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Float Mode",
                        tint = NeonCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Central Hologram Sphere and Live Transcription
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                // Interactive Glowing Particle Sphere Orb (User's visual style)
                val orbVisualState = when {
                    isThinking -> OrbVisualState.PROCESSING
                    isSpeaking -> OrbVisualState.SPEAKING
                    isListening -> OrbVisualState.LISTENING
                    else -> OrbVisualState.IDLE
                }

                GlowingParticleSphereOrb(
                    state = orbVisualState,
                    audioLevel = audioLevel,
                    size = 140.dp,
                    showStateBadge = false,
                    onClick = { viewModel.triggerMic() }
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Audio Waveform
                AudioWaveformVisualizer(
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    audioLevel = audioLevel,
                    barCount = 20
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Live Status Badge
                NeonBadge(
                    text = when {
                        isThinking -> "NEURAL CORE PROCESSING..."
                        isListening -> "LISTENING TO MASTER..."
                        isSpeaking -> "INSHAKE SPEAKING..."
                        isFlowMode -> "FLOW MODE ACTIVE (CONTINUOUS)"
                        else -> "TAP ORB OR SPEAK"
                    },
                    color = when {
                        isListening -> NeonEmerald
                        isSpeaking -> NeonCyan
                        isThinking -> NeonPurple
                        else -> NeonAmber
                    },
                    icon = when {
                        isListening -> Icons.Default.Mic
                        isSpeaking -> Icons.Default.GraphicEq
                        else -> Icons.Default.Bolt
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Live Transcript Box (Glassmorphic)
                CyberGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("float_hud_transcript_card"),
                    borderColor = NeonCyan.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (transcript.isNotBlank()) "\"$transcript\"" else "Speak any command: 'turn on torch', 'open camera', 'call', 'kya haal hai', or learn any dialect.",
                            color = if (transcript.isNotBlank()) CyberTextPrimary else CyberTextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Active Dialect: ${selectedLang.name} • Synaptic Core Online",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // ⚡ PHONE CONTROL & ACCESSIBILITY CO-PILOT (Control Instagram, WhatsApp, YouTube & Any App via Float Mode)
            val isAccessibilityActive by InshakeAccessibilityService.isServiceActive.collectAsState()
            val isAccessibilityEnabled = InshakeAccessibilityService.isAccessibilityEnabled(context)
            val hasOverlayPermission = FloatingOverlayController.isOverlayPermissionGranted(context)
            val coroutineScope = rememberCoroutineScope()
            var testActionFeedback by remember { mutableStateOf<String?>(null) }

            CyberGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("float_hud_accessibility_copilot_card"),
                borderColor = if (isAccessibilityActive || isAccessibilityEnabled) NeonEmerald.copy(alpha = 0.7f) else NeonAmber.copy(alpha = 0.8f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isAccessibilityActive || isAccessibilityEnabled) NeonEmerald else NeonAmber)
                            )
                            Text(
                                text = "📱 PHONE CONTROL // ACCESSIBILITY CO-PILOT",
                                color = if (isAccessibilityActive || isAccessibilityEnabled) NeonEmerald else NeonAmber,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        NeonBadge(
                            text = if (isAccessibilityActive || isAccessibilityEnabled) "ACTIVE" else "PERMISSION NEEDED",
                            color = if (isAccessibilityActive || isAccessibilityEnabled) NeonEmerald else NeonAmber
                        )
                    }

                    if (isAccessibilityActive || isAccessibilityEnabled) {
                        Text(
                            text = "⚡ Full Phone Control Active: When Float Mode is open, you can like posts, write comments, type & send messages, and click buttons hands-free across all apps (Instagram, WhatsApp, YouTube, Twitter/X, Chrome, etc.)!",
                            color = CyberTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )

                        // Quick action tester chips
                        Text(
                            text = "QUICK CONTROL COMMANDS // VOICE & ONE-TAP:",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        val res = FloatModePhoneController.getInstance(context).likeCurrentPost()
                                        testActionFeedback = res.feedbackText
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x30FF5252),
                                border = BorderStroke(1.dp, NeonCoral)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Favorite, contentDescription = "Like", tint = NeonCoral, modifier = Modifier.size(13.dp))
                                    Text("❤️ LIKE POST", color = NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        val res = FloatModePhoneController.getInstance(context).postComment("Awesome post! 🔥")
                                        testActionFeedback = res.feedbackText
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x3000E5FF),
                                border = BorderStroke(1.dp, NeonCyan)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ChatBubble, contentDescription = "Comment", tint = NeonCyan, modifier = Modifier.size(13.dp))
                                    Text("💬 COMMENT", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        val res = FloatModePhoneController.getInstance(context).typeAndSendMessage("Hello from INSHAKE!")
                                        testActionFeedback = res.feedbackText
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x3000E676),
                                border = BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.TouchApp, contentDescription = "Message", tint = NeonEmerald, modifier = Modifier.size(13.dp))
                                    Text("✉️ MESSAGE", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        val res = FloatModePhoneController.getInstance(context).scrollScreen("down")
                                        testActionFeedback = res.feedbackText
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x309D4EDD),
                                border = BorderStroke(1.dp, NeonPurple)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Scroll", tint = NeonPurple, modifier = Modifier.size(14.dp))
                                    Text("⬇️ SCROLL", color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (testActionFeedback != null) {
                            Text(
                                text = "Result: $testActionFeedback",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        Text(
                            text = "To allow Float Mode to control other apps (like posts, post comments, type messages, click buttons, and scroll feeds), grant Accessibility Permission for INSHAKE in Android Settings.",
                            color = CyberTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )

                        Button(
                            onClick = { InshakeAccessibilityService.openAccessibilitySettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = "Enable", tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ENABLE ACCESSIBILITY PERMISSION",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Display Over Other Apps (Overlay) Permission check
                    if (!hasOverlayPermission) {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { FloatingOverlayController.openOverlaySettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = "Overlay", tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ENABLE 'DISPLAY OVER OTHER APPS' PERMISSION",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // 🏆 DEFAULT DIGITAL ASSISTANT (REPLACES GOOGLE IN PHONE)
            val isDefaultAssistant = com.example.system.DefaultAssistantManager.isDefaultAssistant(context)

            CyberGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("float_hud_default_assistant_card"),
                borderColor = if (isDefaultAssistant) NeonEmerald.copy(alpha = 0.7f) else NeonCyan.copy(alpha = 0.7f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = if (isDefaultAssistant) NeonEmerald else NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "🏆 DEFAULT DIGITAL ASSISTANT",
                                color = if (isDefaultAssistant) NeonEmerald else NeonCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        NeonBadge(
                            text = if (isDefaultAssistant) "DEFAULT (ACTIVE)" else "REPLACE GOOGLE",
                            color = if (isDefaultAssistant) NeonEmerald else NeonAmber
                        )
                    }

                    Text(
                        text = if (isDefaultAssistant)
                            "⚡ INSHAKE is set as your default assistant! Long-pressing the Home button or corner gesture brings up this Float Mode HUD instantly anywhere on your phone."
                        else
                            "Replace Google Assistant with INSHAKE to control your phone, send messages, comment, like posts, and run voice commands with long-press or swipe gestures!",
                        color = CyberTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                com.example.system.DefaultAssistantManager.requestSetAsDefaultAssistant(context)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDefaultAssistant) NeonEmerald else NeonCyan
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isDefaultAssistant) "VERIFY DEFAULT" else "SET AS DEFAULT (REPLACE GOOGLE)",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                com.example.system.DefaultAssistantManager.openAssistantSettings(context)
                            },
                            modifier = Modifier.weight(0.6f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Text(
                                text = "SETTINGS",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // 🔌 ARDUINO SERIAL STREAM MONITOR HUD WINDOW
            val arduinoSerialLogs by com.example.system.arduino.ArduinoUsbHardwareBridge.serialLogs.collectAsState()
            val isArduinoUsbConnected by com.example.system.arduino.ArduinoUsbHardwareBridge.isUsbConnected.collectAsState()
            val arduinoBaudRate by com.example.system.arduino.ArduinoUsbHardwareBridge.selectedBaudRate.collectAsState()
            val arduinoActiveSketch by com.example.system.arduino.ArduinoUsbHardwareBridge.activeSketch.collectAsState()
            var serialCmdInput by remember { mutableStateOf("") }
            val serialListState = rememberLazyListState()
            var graphViewActive by remember { mutableStateOf(false) }
            val waveformData by com.example.system.arduino.ArduinoUsbHardwareBridge.scopeWaveformCh1.collectAsState()

            // Scroll to bottom when new logs arrive safely
            LaunchedEffect(arduinoSerialLogs.size, graphViewActive) {
                if (!graphViewActive && arduinoSerialLogs.isNotEmpty()) {
                    try {
                        serialListState.animateScrollToItem(arduinoSerialLogs.size - 1)
                    } catch (e: Exception) {
                        // Avoid crash if list is not laid out or disposed
                    }
                }
            }

            CyberGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("float_hud_arduino_card"),
                borderColor = if (isArduinoUsbConnected) NeonEmerald.copy(alpha = 0.7f) else NeonCyan.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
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
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isArduinoUsbConnected) NeonEmerald else Color.Gray)
                            )
                            Text(
                                text = "🔌 ARDUINO SERIAL MONITOR",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        NeonBadge(
                            text = "${arduinoBaudRate.rate} BAUD",
                            color = NeonAmber
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active: ${arduinoActiveSketch.title}",
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f)
                        )

                        // Mode Selector Buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = { graphViewActive = false },
                                shape = RoundedCornerShape(4.dp),
                                color = if (!graphViewActive) NeonCyan.copy(alpha = 0.25f) else Color(0x350A192A),
                                border = BorderStroke(1.dp, if (!graphViewActive) NeonCyan else CyberCardBorder.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "📜 LOGS",
                                    color = if (!graphViewActive) NeonCyan else CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Surface(
                                onClick = { graphViewActive = true },
                                shape = RoundedCornerShape(4.dp),
                                color = if (graphViewActive) NeonCyan.copy(alpha = 0.25f) else Color(0x350A192A),
                                border = BorderStroke(1.dp, if (graphViewActive) NeonCyan else CyberCardBorder.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "📊 GRAPH",
                                    color = if (graphViewActive) NeonCyan else CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Logs/Graph Display Area (Frosted Glass Console)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Color(0x35030914), RoundedCornerShape(8.dp))
                            .border(1.dp, CyberCardBorder.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(6.dp)
                    ) {
                        if (graphViewActive) {
                            // Real-time Analog Graphing Waveform View
                            Box(modifier = Modifier.fillMaxSize()) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val width = size.width
                                    val height = size.height
                                    val pointsCount = waveformData.size

                                    // Draw background grids
                                    val gridCount = 8
                                    for (i in 1..gridCount) {
                                        val x = (width / (gridCount + 1)) * i
                                        drawLine(
                                            color = NeonCyan.copy(alpha = 0.1f),
                                            start = Offset(x, 0f),
                                            end = Offset(x, height),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                        val y = (height / (gridCount + 1)) * i
                                        drawLine(
                                            color = NeonCyan.copy(alpha = 0.1f),
                                            start = Offset(0f, y),
                                            end = Offset(width, y),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }

                                    // Zero horizontal reference
                                    drawLine(
                                        color = CyberCardBorder.copy(alpha = 0.35f),
                                        start = Offset(0f, height / 2f),
                                        end = Offset(width, height / 2f),
                                        strokeWidth = 1.5.dp.toPx()
                                    )

                                    if (pointsCount > 1) {
                                        val dx = width / (pointsCount - 1)
                                        val path = androidx.compose.ui.graphics.Path()

                                        waveformData.forEachIndexed { idx, valRaw ->
                                            // Scale and center the wave properly
                                            val safeRaw = if (valRaw.isNaN() || valRaw.isInfinite()) 0f else valRaw
                                            val normY = (height / 2f) - (safeRaw / 3.5f) * (height / 2f)
                                            val clampedY = normY.coerceIn(0f, height)
                                            val currentX = idx * dx
                                            if (idx == 0) {
                                                path.moveTo(currentX, clampedY)
                                            } else {
                                                path.lineTo(currentX, clampedY)
                                            }
                                        }

                                        drawPath(
                                            path = path,
                                            color = NeonCyan,
                                            style = Stroke(
                                                width = 2.dp.toPx(),
                                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                                            )
                                        )
                                    }
                                }

                                // Live HUD telemetry display labels
                                val latestVal = waveformData.lastOrNull() ?: 0f
                                val safeLatest = if (latestVal.isNaN() || latestVal.isInfinite()) 0f else latestVal
                                val simulatedVoltage = kotlin.math.abs(safeLatest * 1.25f).coerceIn(0f, 5f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopStart)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "WAVEFORM: ANALOG CH1 (MPU)",
                                        color = NeonCyan.copy(alpha = 0.7f),
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "V_IN: ${String.format(java.util.Locale.US, "%.2f", simulatedVoltage)} V",
                                        color = NeonEmerald,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            if (arduinoSerialLogs.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No serial stream data...\nTap compile or flash to trigger logs.",
                                        color = CyberTextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = serialListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(arduinoSerialLogs) { item ->
                                        val color = when (item.direction) {
                                            "TX" -> NeonPurple
                                            "RX" -> NeonEmerald
                                            "SYS" -> NeonCyan
                                            "FLASH" -> NeonAmber
                                            else -> CyberTextPrimary
                                        }
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) {
                                                    append("[${item.direction}] ")
                                                }
                                                withStyle(SpanStyle(color = CyberTextPrimary)) {
                                                    append(item.content)
                                                }
                                            },
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Command Input row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = serialCmdInput,
                            onValueChange = { serialCmdInput = it },
                            placeholder = { Text("Send serial command...", color = CyberTextMuted, fontSize = 10.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0x3505101E),
                                unfocusedContainerColor = Color(0x2805101E),
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberCardBorder.copy(alpha = 0.6f),
                                focusedTextColor = CyberTextPrimary
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )

                        IconButton(
                            onClick = {
                                if (serialCmdInput.isNotBlank()) {
                                    com.example.system.arduino.ArduinoUsbHardwareBridge.sendSerialCommand(serialCmdInput)
                                    serialCmdInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            
            val perfMetrics by viewModel.livePerformanceMetrics.collectAsState()
            
            CyberGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("float_hud_perf_widget"),
                borderColor = NeonCyan.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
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
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NeonEmerald)
                            )
                            Text(
                                text = "LIVE PERFORMANCE FLOAT HUD WIDGET",
                                color = NeonCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        NeonBadge(
                            text = "${perfMetrics.renderFps} FPS • ${perfMetrics.batteryTempCelsius}°C",
                            color = NeonEmerald
                        )
                    }

                    // Dual Gauge Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // CPU & RAM
                        Column {
                            Text("CPU LOAD: ${perfMetrics.cpuUsagePercent}%", color = CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("RAM ALLOCATED: ${perfMetrics.ramUsageMb} MB / ${perfMetrics.ramTotalMb} MB", color = CyberTextMuted, fontSize = 10.sp)
                        }

                        // Wi-Fi Throughput Stream
                        Column(horizontalAlignment = Alignment.End) {
                            Text("STREAM DOWN: ${perfMetrics.wifiDownMbps} Mbps", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("STREAM UP: ${perfMetrics.wifiUpMbps} Mbps", color = NeonPurple, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Float Mode Action Controls: Flow Mode Button, Float Over Apps, & Dismiss Button (Stacked perfectly for Mobile Phones!)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Microphone Permission Alert Banner (if needed)
                if (!hasMicPermission) {
                    Surface(
                        color = NeonCoral.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MicOff,
                                contentDescription = null,
                                tint = NeonCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MIC PERMISSION REQUIRED",
                                    color = NeonCoral,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Allow microphone access for silent wake-word & voice commands",
                                    color = CyberTextMuted,
                                    fontSize = 10.sp
                                )
                            }
                            Button(
                                onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCoral),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("GRANT", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // PORCUPINE / WAKE-WORD DIAGNOSTIC COMPONENT
                WakeWordDiagnosticCard(
                    modifier = Modifier.fillMaxWidth(),
                    onTestWakeTrigger = { viewModel.triggerManualWakeWordTest() },
                    onRestartEngine = {
                        WakeWordService.stopServiceSafely(context)
                        WakeWordService.startServiceSafely(context)
                        FloatModeManager.returnToWakeWordListening(context)
                    },
                    onTogglePause = { viewModel.togglePauseFloatMode(context) }
                )

                // FLOW MODE TOGGLE
                Button(
                    onClick = { viewModel.toggleFlowMode() },
                    modifier = Modifier
                        .testTag("float_hud_flow_mode_button")
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFlowMode) NeonEmerald else Color(0x350A182C)
                    ),
                    border = BorderStroke(1.dp, if (isFlowMode) NeonEmerald else NeonCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (isFlowMode) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = null,
                            tint = if (isFlowMode) CyberBlack else NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "FLOW MODE",
                                color = if (isFlowMode) CyberBlack else CyberTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isFlowMode) "ACTIVE (Hands-free continuous recognition)" else "PAUSED (Tap to enable continuous mode)",
                                color = if (isFlowMode) CyberBlack.copy(alpha = 0.8f) else CyberTextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // FLOAT OVER ALL APPS (SYSTEM OVERLAY)
                Button(
                    onClick = {
                        viewModel.startFloatModeOverApps(context)
                        viewModel.setFloatMode(false)
                    },
                    modifier = Modifier
                        .testTag("float_hud_system_overlay_button")
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFloatingServiceRunning) NeonAmber else Color(0x350A182C)
                    ),
                    border = BorderStroke(1.dp, if (isFloatingServiceRunning) NeonAmber else NeonAmber.copy(alpha = 0.6f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (isFloatingServiceRunning) CyberBlack else NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "FLOAT OVER APPS",
                                color = if (isFloatingServiceRunning) CyberBlack else NeonAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Render active HUD overlay outside the application",
                                color = if (isFloatingServiceRunning) CyberBlack.copy(alpha = 0.8f) else CyberTextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // BATTERY ESCAPE HATCH: PAUSE / RESUME FLOAT MODE
                Button(
                    onClick = { viewModel.togglePauseFloatMode(context) },
                    modifier = Modifier
                        .testTag("float_hud_battery_pause_button")
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWakeWordPaused) NeonAmber.copy(alpha = 0.25f) else Color(0x350A182C)
                    ),
                    border = BorderStroke(1.dp, if (isWakeWordPaused) NeonAmber else CyberCardBorder.copy(alpha = 0.6f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (isWakeWordPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            tint = if (isWakeWordPaused) NeonAmber else CyberTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (isWakeWordPaused) "RESUME FLOAT MODE" else "PAUSE FLOAT MODE",
                                color = if (isWakeWordPaused) NeonAmber else CyberTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (isWakeWordPaused) "Wake word engine paused • Tap to resume listening"
                                else "Battery escape hatch • Temporarily halt wake word listener",
                                color = CyberTextMuted,
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                // DISMISS HUD
                OutlinedButton(
                    onClick = { viewModel.setFloatMode(false) },
                    modifier = Modifier
                        .testTag("float_hud_cancel_button")
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0x302A0A18)),
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.75f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel",
                        tint = NeonCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CLOSE FLOAT HUD",
                        color = NeonCoral,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Floating Quick System Action Triggers (Glassmorphic Orbs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Torch
                IconButton(
                    onClick = { viewModel.phoneController.toggleFlashlight(); viewModel.refreshPhoneStatus() },
                    modifier = Modifier
                        .testTag("float_hud_torch_button")
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x350A182C))
                        .border(1.dp, if (phoneStatus.isFlashlightOn) NeonAmber else NeonCyan.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (phoneStatus.isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        contentDescription = "Flashlight",
                        tint = if (phoneStatus.isFlashlightOn) NeonAmber else CyberTextSecondary
                    )
                }

                // Camera
                IconButton(
                    onClick = { viewModel.phoneController.launchCamera() },
                    modifier = Modifier
                        .testTag("float_hud_camera_button")
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x350A182C))
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Camera",
                        tint = NeonCyan
                    )
                }

                // Dialer
                IconButton(
                    onClick = { viewModel.phoneController.launchDialer() },
                    modifier = Modifier
                        .testTag("float_hud_dialer_button")
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x350A182C))
                        .border(1.dp, NeonEmerald.copy(alpha = 0.45f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Dialer",
                        tint = NeonEmerald
                    )
                }

                // Hacker Scan
                IconButton(
                    onClick = {
                        viewModel.runNetworkScan()
                        viewModel.selectTab(3)
                        viewModel.setFloatMode(false)
                    },
                    modifier = Modifier
                        .testTag("float_hud_scan_button")
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x350A182C))
                        .border(1.dp, NeonPurple.copy(alpha = 0.45f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Hacker Scan",
                        tint = NeonPurple
                    )
                }
            }
        }
    }
}

/**
 * High-craft Glassmorphic Cyber Surface with specular bevel highlight and sci-fi brackets
 */
@Composable
fun CyberGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = NeonCyan.copy(alpha = 0.45f),
    cornerShape: RoundedCornerShape = RoundedCornerShape(16.dp),
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(14.dp),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(cornerShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x380A182C),
                        Color(0x22061220),
                        Color(0x32091626)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            borderColor,
                            NeonPurple.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.25f),
                            borderColor.copy(alpha = 0.2f)
                        )
                    )
                ),
                cornerShape
            )
            .drawBehind {
                // Top frosted specular rim reflection (glass bevel)
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.45f),
                            borderColor.copy(alpha = 0.7f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(16.dp.toPx(), 1.5.dp.toPx()),
                    end = Offset(size.width - 16.dp.toPx(), 1.5.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )

                // Corner sci-fi brackets
                val bLen = 10.dp.toPx()
                val bStroke = 1.5.dp.toPx()
                // Top-Left
                drawLine(borderColor, Offset(6.dp.toPx(), 6.dp.toPx()), Offset(6.dp.toPx() + bLen, 6.dp.toPx()), bStroke)
                drawLine(borderColor, Offset(6.dp.toPx(), 6.dp.toPx()), Offset(6.dp.toPx(), 6.dp.toPx() + bLen), bStroke)
                // Bottom-Right
                drawLine(borderColor, Offset(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()), Offset(size.width - 6.dp.toPx() - bLen, size.height - 6.dp.toPx()), bStroke)
                drawLine(borderColor, Offset(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()), Offset(size.width - 6.dp.toPx(), size.height - 6.dp.toPx() - bLen), bStroke)
            }
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Animated Cybernetic Brain Neural Synaptic Matrix Canvas
 * Renders biological-cyber cortical calibration rings, pulsing synaptic clusters,
 * glowing axon connections and traveling electrical data packets.
 */
@Composable
fun CyberBrainNeuralMatrix(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cyberBrain")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counterRotation"
    )
    val synapticPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "synapticPhase"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // 1. Delicate Cyber Laser Grid with high transparency for maximum underlying visibility
        val gridSpacing = 48.dp.toPx()
        if (gridSpacing > 1f && width > 0f && height > 0f) {
            var x = 0f
            while (x <= width) {
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.055f),
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = 1.dp.toPx()
                )
                x += gridSpacing
            }
            var y = 0f
            while (y <= height) {
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.055f),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += gridSpacing
            }
        }

        // 2. Concentric Cyber Brain Cortex Rings
        val centerX = width / 2f
        val centerY = 240.dp.toPx()

        // Outer Cortex Ring
        val outerR = 150.dp.toPx()
        drawCircle(
            color = NeonCyan.copy(alpha = 0.10f + pulse * 0.06f),
            radius = outerR,
            center = Offset(centerX, centerY),
            style = Stroke(width = 1.2.dp.toPx())
        )

        // Rotating radar calibration ticks around outer ring
        val tickCount = 28
        for (i in 0 until tickCount) {
            val angleRad = Math.toRadians((i * (360f / tickCount) + rotationAngle).toDouble())
            val tickStartR = outerR - 5.dp.toPx()
            val tickEndR = outerR + 5.dp.toPx()
            val sx = centerX + (tickStartR * cos(angleRad)).toFloat()
            val sy = centerY + (tickStartR * sin(angleRad)).toFloat()
            val ex = centerX + (tickEndR * cos(angleRad)).toFloat()
            val ey = centerY + (tickEndR * sin(angleRad)).toFloat()
            drawLine(
                color = if (i % 4 == 0) NeonAmber.copy(alpha = 0.35f) else NeonCyan.copy(alpha = 0.16f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = if (i % 4 == 0) 1.8.dp.toPx() else 1.dp.toPx()
            )
        }

        // Inner Dashed Cortex Ring
        val innerR = 96.dp.toPx()
        drawCircle(
            color = NeonPurple.copy(alpha = 0.14f),
            radius = innerR,
            center = Offset(centerX, centerY),
            style = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), counterRotation)
            )
        )

        // Center Synaptic Ambient Halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = 0.10f + pulse * 0.06f),
                    NeonPurple.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY),
                radius = 180.dp.toPx()
            ),
            center = Offset(centerX, centerY),
            radius = 180.dp.toPx()
        )

        // 3. Neural Synaptic Nodes & Axon Pathways
        val neuralNodes = listOf(
            // Left hemisphere
            Offset(width * 0.16f, height * 0.14f),
            Offset(width * 0.28f, height * 0.20f),
            Offset(width * 0.14f, height * 0.30f),
            Offset(width * 0.30f, height * 0.34f),
            Offset(width * 0.18f, height * 0.44f),
            Offset(width * 0.32f, height * 0.48f),
            Offset(width * 0.22f, height * 0.58f),
            // Right hemisphere
            Offset(width * 0.84f, height * 0.14f),
            Offset(width * 0.72f, height * 0.20f),
            Offset(width * 0.86f, height * 0.30f),
            Offset(width * 0.70f, height * 0.34f),
            Offset(width * 0.82f, height * 0.44f),
            Offset(width * 0.68f, height * 0.48f),
            Offset(width * 0.78f, height * 0.58f)
        )

        val axonConnections = listOf(
            Pair(0, 1), Pair(1, 3), Pair(2, 1), Pair(2, 4), Pair(3, 5), Pair(4, 6), Pair(5, 6),
            Pair(7, 8), Pair(8, 10), Pair(9, 8), Pair(9, 11), Pair(10, 12), Pair(11, 13), Pair(12, 13),
            // Cross-hemisphere corpus callosum bridges
            Pair(3, 10), Pair(5, 12)
        )

        // Axon Pathways and Synaptic firing packets
        axonConnections.forEachIndexed { idx, pair ->
            if (pair.first < neuralNodes.size && pair.second < neuralNodes.size) {
                val p1 = neuralNodes[pair.first]
                val p2 = neuralNodes[pair.second]

                drawLine(
                    color = NeonCyan.copy(alpha = 0.08f + (pulse * 0.04f)),
                    start = p1,
                    end = p2,
                    strokeWidth = 1.dp.toPx()
                )

                val progress = (synapticPhase + idx * 0.12f) % 1f
                val packetX = p1.x + (p2.x - p1.x) * progress
                val packetY = p1.y + (p2.y - p1.y) * progress

                drawCircle(
                    color = if (idx % 2 == 0) NeonCyan.copy(alpha = 0.75f) else NeonPurple.copy(alpha = 0.75f),
                    radius = 2.4.dp.toPx(),
                    center = Offset(packetX, packetY)
                )
            }
        }

        // Synaptic nodes
        neuralNodes.forEachIndexed { i, node ->
            val nodePulse = ((pulse + i * 0.15f) % 1f)
            drawCircle(
                color = NeonCyan.copy(alpha = 0.08f + nodePulse * 0.10f),
                radius = (5f + nodePulse * 3f).dp.toPx(),
                center = node
            )
            drawCircle(
                color = if (i % 3 == 0) NeonEmerald else NeonCyan,
                radius = 2.5.dp.toPx(),
                center = node
            )
        }

        // 4. Frosted Glass Specular Rim Highlight (Top edge)
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.5f),
                    NeonCyan.copy(alpha = 0.8f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, 1.dp.toPx()),
            end = Offset(width, 1.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
    }
}
