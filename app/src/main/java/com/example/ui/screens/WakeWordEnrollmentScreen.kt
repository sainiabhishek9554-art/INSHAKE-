package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.system.FloatModeManager
import com.example.system.VoiceBiometricManager
import com.example.system.VoiceLockedWakeService
import com.example.system.WakeWordService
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * WakeWordEnrollmentScreen: Full Setup & Voice-Lock Calibration Station.
 *
 * 4-Step UI Flow:
 * 1. "Set your wake word" - Syllable count validator & custom phrase config.
 * 2. "Record your voice" - 3-5 sample enrollment with real-time acoustic quality feedback.
 * 3. "Test it" - Live test station: Authorize owner vs. Stranger silent-rejection confirmation.
 * 4. "Multi-Voice & Profiles" - Manage secondary authorized speakers & sensitivity threshold.
 */
@Composable
fun WakeWordEnrollmentScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val biometricManager = remember { VoiceBiometricManager.getInstance(context) }

    val customPhrase by biometricManager.customWakePhrase.collectAsState()
    val isVoiceLockEnabled by biometricManager.isVoiceLockEnabled.collectAsState()
    val isLockScreenVoiceEnabled by biometricManager.isLockScreenVoiceEnabled.collectAsState()
    val confidenceThreshold by biometricManager.confidenceThreshold.collectAsState()
    val enrolledProfiles by biometricManager.enrolledProfiles.collectAsState()

    val isWakeWordServiceRunning by WakeWordService.isServiceActive.collectAsState()
    val isVoiceLockedServiceRunning by VoiceLockedWakeService.isServiceActive.collectAsState()
    val isLockScreenGated by VoiceLockedWakeService.isLockScreenGated.collectAsState()
    val lastBiometricMatchStatus by VoiceLockedWakeService.lastBiometricMatchStatus.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("1. Set Phrase", "2. Enroll Voice", "3. Test Lock", "4. Profiles")

    var phraseInput by remember(customPhrase) { mutableStateOf(customPhrase) }
    var speakerNameInput by remember { mutableStateOf("Primary Owner") }

    // Syllable check
    val syllableCount = remember(phraseInput) { VoiceBiometricManager.estimateSyllables(phraseInput) }
    val isSyllableValid = syllableCount in 2..4

    // Permission state
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    // Enrollment session state
    var isRecordingSample by remember { mutableStateOf(false) }
    val recordedSamples = remember { mutableListOf<ShortArray>() }
    var sampleCountTarget by remember { mutableIntStateOf(4) }
    var currentQuality by remember { mutableStateOf(VoiceBiometricManager.AudioQuality.GOOD) }
    var liveRmsLevel by remember { mutableFloatStateOf(0f) }
    var enrollmentMessage by remember { mutableStateOf("Tap 'Record Sample 1' and clearly say your wake phrase.") }
    var isEnrollmentComplete by remember { mutableStateOf(false) }

    // Live Test session state
    var isLiveTesting by remember { mutableStateOf(false) }
    var testSimilarityScore by remember { mutableFloatStateOf(0f) }
    var testMatchStatus by remember { mutableStateOf<String?>("Tap 'Start Live Test' and say your phrase.") }
    var lastTestWasMatch by remember { mutableStateOf<Boolean?>(null) }
    var isTestingStrangerMode by remember { mutableStateOf(false) }

    // Background recorder job for enrollment / test
    var activeAudioJob by remember { mutableStateOf<Job?>(null) }

    fun stopActiveAudio() {
        activeAudioJob?.cancel()
        activeAudioJob = null
        isRecordingSample = false
        isLiveTesting = false
        liveRmsLevel = 0f
    }

    DisposableEffect(Unit) {
        onDispose {
            stopActiveAudio()
        }
    }

    ScaffoldWithHeader(
        title = "Voice-Lock Wake Setup",
        subtitle = "Zero Background Noise • On-Device Biometric Vault",
        onNavigateBack = {
            stopActiveAudio()
            onNavigateBack()
        }
    ) { paddingModifier ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(CyberBlack)
                .then(paddingModifier)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Master Hands-Free Voice Listener Switch Banner
            item {
                HandsFreeMasterSwitchCard(
                    isServiceRunning = isVoiceLockedServiceRunning,
                    isLockScreenGated = isLockScreenGated,
                    lastBiometricStatus = lastBiometricMatchStatus,
                    onToggleService = { enable ->
                        if (enable) {
                            if (!hasMicPermission) {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                VoiceLockedWakeService.startServiceSafely(context)
                                FloatModeManager.returnToWakeWordListening(context)
                            }
                        } else {
                            VoiceLockedWakeService.stopServiceSafely(context)
                        }
                    }
                )
            }

            // Tab Selector
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CyberDarkSurface,
                    contentColor = NeonCyan,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = NeonCyan,
                            height = 3.dp
                        )
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                stopActiveAudio()
                                selectedTab = index
                            },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == index) NeonCyan else CyberTextSecondary
                                )
                            },
                            modifier = Modifier.testTag("wake_tab_$index")
                        )
                    }
                }
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    // TAB 1: Set Wake Word
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "1. Set Your Wake Word",
                                        color = CyberTextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    "Type the vocal phrase that activates your floating assistant. 2 to 4 syllables ensure maximum recognition accuracy without false triggers.",
                                    color = CyberTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                OutlinedTextField(
                                    value = phraseInput,
                                    onValueChange = { phraseInput = it },
                                    label = { Text("Custom Wake Phrase", color = CyberTextMuted) },
                                    placeholder = { Text("e.g., Hi Inu, Hey INSHAKE, Jarvis", color = Color.Gray) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = CyberTextPrimary,
                                        unfocusedTextColor = CyberTextPrimary,
                                        focusedBorderColor = if (isSyllableValid) NeonCyan else NeonAmber,
                                        unfocusedBorderColor = Color(0xFF334155),
                                        cursorColor = NeonCyan
                                    ),
                                    trailingIcon = {
                                        Surface(
                                            color = if (isSyllableValid) NeonEmerald.copy(alpha = 0.2f) else NeonAmber.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (isSyllableValid) NeonEmerald else NeonAmber),
                                            modifier = Modifier.padding(end = 8.dp)
                                        ) {
                                            Text(
                                                "$syllableCount Syllables",
                                                color = if (isSyllableValid) NeonEmerald else NeonAmber,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_wake_word_input")
                                )

                                if (syllableCount < 2) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Too short! Single syllable words have a high risk of false triggers.", color = NeonAmber, fontSize = 11.sp)
                                    }
                                } else if (syllableCount > 4) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Too long! Long phrases are slower and harder to detect consistently.", color = NeonAmber, fontSize = 11.sp)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Optimal phrase length for high acoustic reliability.", color = NeonEmerald, fontSize = 11.sp)
                                    }
                                }

                                Text("Quick Presets:", color = CyberTextMuted, fontSize = 11.sp)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf("Hii Inu", "Hey INSHAKE", "Computer", "Jarvis").forEach { preset ->
                                        Surface(
                                            color = if (phraseInput.equals(preset, ignoreCase = true)) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (phraseInput.equals(preset, ignoreCase = true)) NeonCyan else Color(0xFF334155)),
                                            modifier = Modifier
                                                .clickable { phraseInput = preset }
                                                .testTag("preset_$preset")
                                        ) {
                                            Text(
                                                preset,
                                                color = if (phraseInput.equals(preset, ignoreCase = true)) NeonCyan else CyberTextSecondary,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        biometricManager.setCustomWakePhrase(phraseInput)
                                        selectedTab = 1
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("save_phrase_button")
                                ) {
                                    Text("Save Phrase & Proceed to Voice Enrollment", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 2: Voice Enrollment
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Face,
                                        contentDescription = null,
                                        tint = NeonPurple,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "2. Record Your Voice Profile",
                                        color = CyberTextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    "Speak \"$phraseInput\" clearly 3 to 4 times. An on-device acoustic profile is generated and encrypted inside Android Keystore.",
                                    color = CyberTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                OutlinedTextField(
                                    value = speakerNameInput,
                                    onValueChange = { speakerNameInput = it },
                                    label = { Text("Speaker Name", color = CyberTextMuted) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = CyberTextPrimary,
                                        unfocusedTextColor = CyberTextPrimary,
                                        focusedBorderColor = NeonPurple,
                                        unfocusedBorderColor = Color(0xFF334155),
                                        cursorColor = NeonPurple
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Progress indicators for samples
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (i in 0 until sampleCountTarget) {
                                        val isRecorded = i < recordedSamples.size
                                        val isCurrent = i == recordedSamples.size
                                        Surface(
                                            color = if (isRecorded) NeonEmerald.copy(alpha = 0.2f) else if (isCurrent && isRecordingSample) NeonPurple.copy(alpha = 0.2f) else CyberDarkSurface,
                                            border = BorderStroke(1.dp, if (isRecorded) NeonEmerald else if (isCurrent) NeonPurple else Color(0xFF334155)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(
                                                    imageVector = if (isRecorded) Icons.Default.Check else Icons.Default.Mic,
                                                    contentDescription = null,
                                                    tint = if (isRecorded) NeonEmerald else if (isCurrent) NeonPurple else CyberTextMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    "Sample ${i + 1}",
                                                    fontSize = 10.sp,
                                                    color = if (isRecorded) NeonEmerald else CyberTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                // Real-time Quality & RMS feedback card
                                Surface(
                                    color = CyberDarkSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Audio Quality Feedback:", color = CyberTextMuted, fontSize = 11.sp)
                                            val qualityColor = when (currentQuality) {
                                                VoiceBiometricManager.AudioQuality.GOOD -> NeonEmerald
                                                VoiceBiometricManager.AudioQuality.TOO_QUIET -> NeonAmber
                                                VoiceBiometricManager.AudioQuality.TOO_NOISY -> NeonCoral
                                                VoiceBiometricManager.AudioQuality.CLIPPING -> NeonAmber
                                            }
                                            Text(
                                                currentQuality.name.replace("_", " "),
                                                color = qualityColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        LinearProgressIndicator(
                                            progress = { liveRmsLevel.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = if (liveRmsLevel > 0.8f) NeonAmber else NeonEmerald,
                                            trackColor = Color(0xFF1E293B)
                                        )

                                        Text(
                                            enrollmentMessage,
                                            color = CyberTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                // Record Sample Action Button
                                if (!hasMicPermission) {
                                    Button(
                                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Grant Microphone Permission", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                } else if (!isRecordingSample && recordedSamples.size < sampleCountTarget) {
                                    Button(
                                        onClick = {
                                            isRecordingSample = true
                                            enrollmentMessage = "Listening... Say \"$phraseInput\" clearly now!"
                                            activeAudioJob = scope.launch(Dispatchers.IO) {
                                                val sample = recordPcmSample(
                                                    onRmsUpdate = { rms, qual ->
                                                        scope.launch(Dispatchers.Main) {
                                                            liveRmsLevel = rms
                                                            currentQuality = qual
                                                        }
                                                    }
                                                )
                                                withContext(Dispatchers.Main) {
                                                    isRecordingSample = false
                                                    liveRmsLevel = 0f
                                                    if (sample != null && sample.isNotEmpty()) {
                                                        recordedSamples.add(sample)
                                                        enrollmentMessage = "Sample ${recordedSamples.size} captured successfully!"
                                                        if (recordedSamples.size >= sampleCountTarget) {
                                                            isEnrollmentComplete = true
                                                            enrollmentMessage = "All samples recorded! Generating on-device biometric profile..."
                                                            // Save profile
                                                            biometricManager.enrollProfile(
                                                                name = speakerNameInput,
                                                                phrase = phraseInput,
                                                                samples = recordedSamples,
                                                                threshold = confidenceThreshold
                                                            )
                                                            enrollmentMessage = "✅ Profile locked into Keystore! Proceed to Step 3 to test."
                                                        }
                                                    } else {
                                                        enrollmentMessage = "Recording timed out or was too quiet. Please retry."
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("record_sample_button")
                                    ) {
                                        Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Record Sample ${recordedSamples.size + 1} of $sampleCountTarget",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (isRecordingSample) {
                                    OutlinedButton(
                                        onClick = { stopActiveAudio() },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCoral),
                                        border = BorderStroke(1.dp, NeonCoral),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cancel Recording")
                                    }
                                } else {
                                    // Complete
                                    Button(
                                        onClick = { selectedTab = 2 },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("proceed_to_test_button")
                                    ) {
                                        Text("Proceed to Voice-Lock Test", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (recordedSamples.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            stopActiveAudio()
                                            recordedSamples.clear()
                                            isEnrollmentComplete = false
                                            enrollmentMessage = "Reset complete. Tap to record Sample 1."
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberTextMuted),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reset Recorded Samples", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // TAB 3: Test Lock
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "3. Test Voice-Lock Verification",
                                        color = CyberTextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    "Confirm the voice biometric lock works: Speak the phrase yourself (should trigger match), then have someone else say it (should be silently rejected).",
                                    color = CyberTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                Surface(
                                    color = CyberDarkSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (lastTestWasMatch == true) NeonEmerald else if (lastTestWasMatch == false) NeonCoral else Color(0xFF334155)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "Biometric Similarity Score",
                                            color = CyberTextMuted,
                                            fontSize = 12.sp
                                        )

                                        Text(
                                            text = "${"%.1f".format(testSimilarityScore * 100)}%",
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (testSimilarityScore >= confidenceThreshold) NeonEmerald else if (testSimilarityScore > 0f) NeonCoral else CyberTextPrimary
                                        )

                                        LinearProgressIndicator(
                                            progress = { testSimilarityScore.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = if (testSimilarityScore >= confidenceThreshold) NeonEmerald else NeonCoral,
                                            trackColor = Color(0xFF1E293B)
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Stranger (0%)", color = CyberTextMuted, fontSize = 10.sp)
                                            Text("Threshold: ${"%.0f".format(confidenceThreshold * 100)}%", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("Owner (100%)", color = NeonEmerald, fontSize = 10.sp)
                                        }

                                        testMatchStatus?.let { status ->
                                            Text(
                                                status,
                                                color = if (lastTestWasMatch == true) NeonEmerald else if (lastTestWasMatch == false) NeonCoral else CyberTextSecondary,
                                                fontSize = 12.sp,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                if (!isLiveTesting) {
                                    Button(
                                        onClick = {
                                            isLiveTesting = true
                                            testMatchStatus = "Listening... Say \"$phraseInput\" now!"
                                            activeAudioJob = scope.launch(Dispatchers.IO) {
                                                val sample = recordPcmSample(
                                                    onRmsUpdate = { rms, _ ->
                                                        scope.launch(Dispatchers.Main) { liveRmsLevel = rms }
                                                    }
                                                )
                                                withContext(Dispatchers.Main) {
                                                    isLiveTesting = false
                                                    if (sample != null && sample.isNotEmpty()) {
                                                        val result = biometricManager.verifySpeaker(sample)
                                                        testSimilarityScore = result.similarityScore
                                                        lastTestWasMatch = result.isMatch
                                                        testMatchStatus = if (result.isMatch) {
                                                            "✅ AUTHORIZED MATCH: ${result.matchedProfile?.name ?: "Owner"} recognized! Assistant armed."
                                                        } else {
                                                            "🔒 STRANGER REJECTED SILENTLY: Score below threshold. No audio/UI output triggered."
                                                        }
                                                    } else {
                                                        testMatchStatus = "No audio detected or recording timed out."
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("start_live_test_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Start Live Test (Say Phrase)", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { stopActiveAudio() },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCoral),
                                        border = BorderStroke(1.dp, NeonCoral),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Stop Live Test")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // TAB 4: Multi-Voice Profiles & Settings
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Enrolled Voiceprints",
                                            color = CyberTextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Surface(
                                        color = NeonCyan.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, NeonCyan)
                                    ) {
                                        Text(
                                            "${enrolledProfiles.size} Enrolled",
                                            color = NeonCyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Enable Voice-Lock Gate", color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Require biometric match before activating AI", color = CyberTextMuted, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = isVoiceLockEnabled,
                                        onCheckedChange = { biometricManager.setVoiceLockEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NeonCyan,
                                            checkedTrackColor = NeonCyan.copy(alpha = 0.3f),
                                            uncheckedThumbColor = Color.Gray,
                                            uncheckedTrackColor = Color(0xFF1E293B)
                                        ),
                                        modifier = Modifier.testTag("voice_lock_gate_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = if (isLockScreenVoiceEnabled && enrolledProfiles.isNotEmpty()) NeonEmerald else Color.Gray,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Lock Screen Voice Wake", color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            if (enrolledProfiles.isEmpty())
                                                "Enroll your voice profile first to permit lock-screen wake"
                                            else if (isLockScreenVoiceEnabled)
                                                "Protected: Mic shuts off if stranger speaks; wakes assistant only for enrolled owner"
                                            else
                                                "Microphone closes completely whenever screen is off or locked",
                                            color = if (enrolledProfiles.isEmpty()) NeonCoral else CyberTextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = isLockScreenVoiceEnabled && enrolledProfiles.isNotEmpty(),
                                        enabled = enrolledProfiles.isNotEmpty(),
                                        onCheckedChange = { biometricManager.setLockScreenVoiceEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NeonEmerald,
                                            checkedTrackColor = NeonEmerald.copy(alpha = 0.3f),
                                            uncheckedThumbColor = Color.Gray,
                                            uncheckedTrackColor = Color(0xFF1E293B)
                                        ),
                                        modifier = Modifier.testTag("lock_screen_voice_switch")
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Biometric Sensitivity Threshold", color = CyberTextSecondary, fontSize = 12.sp)
                                        Text("${"%.0f".format(confidenceThreshold * 100)}%", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Slider(
                                        value = confidenceThreshold,
                                        onValueChange = { biometricManager.setConfidenceThreshold(it) },
                                        valueRange = 0.45f..0.85f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = NeonCyan,
                                            activeTrackColor = NeonCyan,
                                            inactiveTrackColor = Color(0xFF1E293B)
                                        ),
                                        modifier = Modifier.testTag("biometric_threshold_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("More Lenient (0.45)", color = CyberTextMuted, fontSize = 10.sp)
                                        Text("Strict Security (0.85)", color = CyberTextMuted, fontSize = 10.sp)
                                    }
                                }

                                if (enrolledProfiles.isEmpty()) {
                                    Surface(
                                        color = CyberDarkSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF334155)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("No Voice Profiles Enrolled Yet", color = CyberTextMuted, fontSize = 12.sp)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Button(
                                                onClick = { selectedTab = 1 },
                                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                                            ) {
                                                Text("Enroll Primary Voice", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                } else {
                                    enrolledProfiles.forEach { profile ->
                                        Surface(
                                            color = CyberDarkSurface,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Color(0xFF334155)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(profile.name, color = CyberTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text("Phrase: \"${profile.phrase}\" • ${profile.sampleCount} Samples", color = CyberTextMuted, fontSize = 11.sp)
                                                }

                                                IconButton(
                                                    onClick = { biometricManager.deleteProfile(profile.id) },
                                                    modifier = Modifier.testTag("delete_profile_${profile.id}")
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Profile", tint = NeonCoral)
                                                }
                                            }
                                        }
                                    }

                                    // Add Secondary Voice Button
                                    OutlinedButton(
                                        onClick = {
                                            speakerNameInput = "Secondary User"
                                            recordedSamples.clear()
                                            selectedTab = 1
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                        border = BorderStroke(1.dp, NeonCyan),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("+ Add Second Authorized Voice", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandsFreeMasterSwitchCard(
    isServiceRunning: Boolean,
    isLockScreenGated: Boolean = false,
    lastBiometricStatus: String = "",
    onToggleService: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isServiceRunning) Color(0xFF0D2818) else CyberDarkSurface
        ),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isServiceRunning) NeonEmerald else Color(0xFF334155)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isServiceRunning) NeonEmerald else Color.Gray)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isServiceRunning) "HANDS-FREE LISTENER ACTIVE" else "HANDS-FREE LISTENER OFF",
                            color = if (isServiceRunning) NeonEmerald else CyberTextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        if (isServiceRunning)
                            "Listening silently for your voice-lock phrase. Strangers rejected with zero visual/audio leaks."
                        else
                            "Microphone is completely OFF. Zero background battery or mic usage.",
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                Switch(
                    checked = isServiceRunning,
                    onCheckedChange = onToggleService,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonEmerald,
                        checkedTrackColor = NeonEmerald.copy(alpha = 0.3f),
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier.testTag("hands_free_master_switch")
                )
            }

            if (isServiceRunning && isLockScreenGated) {
                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = NeonCoral,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Device locked: Mic gated & release-held for security",
                            color = NeonCoral,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else if (isServiceRunning && lastBiometricStatus.isNotBlank()) {
                Text(
                    lastBiometricStatus,
                    color = CyberTextMuted,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ScaffoldWithHeader(
    title: String,
    subtitle: String,
    onNavigateBack: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Top Header
        Surface(
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("header_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        color = CyberTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        subtitle,
                        color = CyberTextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        content(Modifier.weight(1f))
    }
}

/**
 * Records a single audio sample (16kHz Mono 16-bit PCM) for ~2.5s and evaluates live RMS quality.
 */
private suspend fun recordPcmSample(
    onRmsUpdate: (Float, VoiceBiometricManager.AudioQuality) -> Unit
): ShortArray? = withContext(Dispatchers.IO) {
    val sampleRate = VoiceBiometricManager.SAMPLE_RATE
    val minBufSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )
    val bufferSize = minBufSize.coerceAtLeast(VoiceBiometricManager.FRAME_SIZE * 4)

    var recorder: AudioRecord? = null
    try {
        recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            return@withContext null
        }

        recorder.startRecording()
        val totalSamples = sampleRate * 2 // 2 seconds
        val fullBuffer = ShortArray(totalSamples)
        var samplesRead = 0
        val tempBuffer = ShortArray(VoiceBiometricManager.FRAME_SIZE)

        while (isActive && samplesRead < totalSamples) {
            val count = recorder.read(tempBuffer, 0, tempBuffer.size)
            if (count > 0) {
                val toCopy = minOf(count, totalSamples - samplesRead)
                System.arraycopy(tempBuffer, 0, fullBuffer, samplesRead, toCopy)
                samplesRead += toCopy

                // Calculate RMS
                var sumSq = 0.0
                for (i in 0 until count) {
                    val s = tempBuffer[i].toDouble()
                    sumSq += s * s
                }
                val rms = sqrt(sumSq / count).toFloat()
                val normRms = (rms / 3000f).coerceIn(0f, 1f)
                val qual = if (rms < 300) VoiceBiometricManager.AudioQuality.TOO_QUIET else if (rms > 7500) VoiceBiometricManager.AudioQuality.TOO_NOISY else VoiceBiometricManager.AudioQuality.GOOD
                onRmsUpdate(normRms, qual)
            }
            delay(20L)
        }
        return@withContext fullBuffer
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext null
    } finally {
        try {
            recorder?.stop()
            recorder?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
