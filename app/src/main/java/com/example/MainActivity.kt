package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.content.IntentFilter
import com.example.system.UsbConnectionManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.example.ui.theme.CyberTextSecondary
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.material3.IconButton
import com.example.ui.theme.NeonAmber
import com.example.ui.InshakeViewModel
import com.example.ui.components.TranslucentFloatingTelemetryHud
import com.example.ui.screens.ChatVoiceScreen
import com.example.ui.screens.FloatModeHud
import com.example.ui.screens.GlobalCommandScreen
import com.example.ui.screens.HackerDeckOverlayScreen
import com.example.ui.screens.HackerDeckScreen
import com.example.ui.screens.LanguageTutorScreen
import com.example.ui.screens.LiveSightVisionScreen
import com.example.ui.screens.MemoryVaultScreen
import com.example.ui.screens.NavigationMapScreen
import com.example.ui.screens.QrStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VsCodeBridgeScreen
import com.example.ui.screens.ArduinoMicrocontrollerStudioView
import com.example.ui.screens.CreativeStudioScreen
import com.example.ui.screens.AiSyndicateCouncilScreen
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Explore
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.InshakeTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

class MainActivity : androidx.fragment.app.FragmentActivity() {

    private val viewModel: InshakeViewModel by viewModels()

    private fun showSystemBiometricPrompt(
        title: String,
        subtitle: String,
        allowBypassWhenUnavailable: Boolean = false,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val biometricManager = BiometricManager.from(this)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            if (allowBypassWhenUnavailable) {
                onSuccess()
            } else {
                onFailure("Set up a device screen lock or fingerprint in Android Settings first.")
            }
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onFailure(errString.toString())
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onFailure("Biometric match failed. Please use registered finger.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()

        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            if (allowBypassWhenUnavailable) {
                onSuccess()
            } else {
                onFailure(e.message ?: "Sensor error")
            }
        }
    }

        override fun onResume() {
        super.onResume()
        UsbConnectionManager.initialize(this)
    }

    override fun onPause() {
        super.onPause()
        UsbConnectionManager.unregister(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAssistantIntent(intent)
    }

    private fun handleAssistantIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action == Intent.ACTION_ASSIST ||
            action == Intent.ACTION_VOICE_COMMAND ||
            action == "android.intent.action.ASSIST" ||
            action == "android.intent.action.VOICE_COMMAND"
        ) {
            viewModel.selectTab(0)
            viewModel.triggerMic()
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleAssistantIntent(intent)

        setContent {
            InshakeTheme {
                RequestPermissionsOnLaunch()

                val currentTab by viewModel.currentTab.collectAsState()
                var showMenuSheet by remember { mutableStateOf(false) }
                val isFloatModeOpen by viewModel.isFloatModeOpen.collectAsState()
                val isHackerDeckOverlayOpen by viewModel.isHackerDeckOverlayOpen.collectAsState()
                val isFloatingTelemetryHudOpen by viewModel.isFloatingTelemetryHudOpen.collectAsState()
                val isPersistentDefenseMatrixOverlayOpen by viewModel.isPersistentDefenseMatrixOverlayOpen.collectAsState()
                val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsState()
                val isAppLockVerified by viewModel.isAppLockVerified.collectAsState()
                val biometricTrigger by viewModel.biometricTriggerFlow.collectAsState()

                BackHandler(enabled = isHackerDeckOverlayOpen) {
                    viewModel.closeHackerDeckOverlay()
                }

                BackHandler(enabled = !isHackerDeckOverlayOpen && isPersistentDefenseMatrixOverlayOpen) {
                    viewModel.closePersistentDefenseMatrixOverlay()
                }

                BackHandler(enabled = !isHackerDeckOverlayOpen && !isPersistentDefenseMatrixOverlayOpen && isFloatingTelemetryHudOpen) {
                    viewModel.closeFloatingTelemetryHud()
                }

                BackHandler(enabled = !isHackerDeckOverlayOpen && !isPersistentDefenseMatrixOverlayOpen && !isFloatingTelemetryHudOpen && isFloatModeOpen) {
                    viewModel.setFloatMode(false)
                }

                BackHandler(enabled = !isHackerDeckOverlayOpen && !isPersistentDefenseMatrixOverlayOpen && !isFloatingTelemetryHudOpen && !isFloatModeOpen && currentTab != 0) {
                    viewModel.selectTab(0)
                }

                BackHandler(enabled = isAppLockEnabled && !isAppLockVerified) {
                    // Block back press from bypassing App Lock
                }

                LaunchedEffect(isAppLockEnabled, isAppLockVerified) {
                    if (isAppLockEnabled && !isAppLockVerified) {
                        viewModel.triggerBiometricsForAppLock("app_startup")
                    }
                }

                LaunchedEffect(biometricTrigger) {
                    biometricTrigger?.let { trigger ->
                        showSystemBiometricPrompt(
                            title = "INSHAKE SECURE BIO-KEYGUARD",
                            subtitle = when (trigger.purpose) {
                                "vault" -> "Confirm identity to access encrypted Neural Vault"
                                "enable_lock" -> "Confirm identity to activate App Lock security"
                                "disable_lock" -> "Confirm identity to deactivate App Lock security"
                                "app_startup" -> "Scan registered finger to decrypt application"
                                "hacker_deck" -> "Verify identity to access Hacker Deck"
                                "command_center" -> "Verify identity for Global Command Center"
                                else -> "Confirm your biometric identity"
                            },
                            allowBypassWhenUnavailable = trigger.purpose != "enable_lock",
                            onSuccess = {
                                viewModel.clearBiometricTrigger()
                                when (trigger.purpose) {
                                    "vault" -> {
                                        viewModel.onVaultBiometricsVerified()
                                    }
                                    "enable_lock" -> {
                                        viewModel.setAppLockEnabled(true)
                                        viewModel.setAppLockVerified(true)
                                        viewModel.voiceManager.speak("Biometric lock system activated.", "en")
                                    }
                                    "disable_lock" -> {
                                        viewModel.setAppLockEnabled(false)
                                        viewModel.setAppLockVerified(false)
                                        viewModel.voiceManager.speak("Biometric lock system deactivated.", "en")
                                    }
                                    "command_center" -> {
                                        viewModel.setCommandCenterUnlocked(true)
                                        viewModel.selectTab(2)
                                        viewModel.voiceManager.speak("Global Command Center unlocked.", "en")
                                    }
                                    "hacker_deck" -> {
                                        viewModel.setHackerDeckUnlocked(true)
                                        viewModel.selectTab(3)
                                        viewModel.voiceManager.speak("Hacker Deck operational.", "en")
                                    }
                                    "app_startup" -> {
                                        viewModel.setAppLockVerified(true)
                                        viewModel.voiceManager.speak("Decryption successful. Welcome, Master Abhishek Saini.", "en")
                                    }
                                }
                            },
                            onFailure = { error ->
                                viewModel.clearBiometricTrigger()
                                viewModel.onBiometricVerificationFailed(trigger.purpose, error)
                            }
                        )
                    }
                }

                val isImeVisible = WindowInsets.isImeVisible
                val floatModeDimAlpha by animateFloatAsState(
                    targetValue = if (isFloatModeOpen) 0.65f else 0f,
                    animationSpec = tween(durationMillis = 300),
                    label = "floatModeDim"
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = CyberBlack,
                        bottomBar = {
                            if (!isImeVisible) {
                                InshakeBottomNavigationBar(
                                    currentTab = currentTab,
                                    onTabSelect = { viewModel.selectTab(it) },
                                    onMenuClick = { showMenuSheet = true }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .imePadding()
                        ) {
                            when (currentTab) {
                                0 -> ChatVoiceScreen(viewModel = viewModel)
                                1 -> LanguageTutorScreen(viewModel = viewModel)
                                2 -> GlobalCommandScreen(viewModel = viewModel)
                                3 -> HackerDeckScreen(viewModel = viewModel)
                                4 -> LiveSightVisionScreen(viewModel = viewModel)
                                5 -> QrStudioScreen(viewModel = viewModel)
                                6 -> MemoryVaultScreen(viewModel = viewModel)
                                7 -> SettingsScreen(viewModel = viewModel)
                                8 -> VsCodeBridgeScreen(viewModel = viewModel, onBackPress = { viewModel.selectTab(0) })
                                9 -> NavigationMapScreen(viewModel = viewModel)
                                10 -> ArduinoMicrocontrollerStudioView(viewModel = viewModel)
                                11 -> CreativeStudioScreen(viewModel = viewModel)
                                12 -> AiSyndicateCouncilScreen(viewModel = viewModel)
                            }
                        }
                    }

                    // Performant background dimming layer when Float Mode HUD is active
                    if (floatModeDimAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CyberBlack.copy(alpha = floatModeDimAlpha))
                        )
                    }

                    // Full-screen Float Mode HUD Overlay (Continuous Flow Mode & Cancel HUD)
                    AnimatedVisibility(
                        visible = isFloatModeOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        FloatModeHud(viewModel = viewModel)
                    }

                    // Hacker Deck Raw System Telemetry & Network Diagnostics Overlay Screen
                    AnimatedVisibility(
                        visible = isHackerDeckOverlayOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        HackerDeckOverlayScreen(
                            viewModel = viewModel,
                            onClose = { viewModel.closeHackerDeckOverlay() }
                        )
                    }

                    // Translucent Floating Telemetry Glass HUD
                    AnimatedVisibility(
                        visible = isFloatingTelemetryHudOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        TranslucentFloatingTelemetryHud(
                            viewModel = viewModel,
                            onClose = { viewModel.closeFloatingTelemetryHud() }
                        )
                    }

                    // Persistent Semi-Transparent Visual Defense Matrix HUD
                    AnimatedVisibility(
                        visible = isPersistentDefenseMatrixOverlayOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        com.example.ui.components.PersistentDefenseMatrixOverlayHud(
                            viewModel = viewModel,
                            onClose = { viewModel.closePersistentDefenseMatrixOverlay() }
                        )
                    }

                    // Secure Biometric App Lock Cover Screen
                    if (isAppLockEnabled && !isAppLockVerified) {
                        BiometricAppLockOverlay(viewModel = viewModel)
                    }

                    // Custom sub-system module menu sheet
                    if (showMenuSheet) {
                        Dialog(
                            onDismissRequest = { showMenuSheet = false }
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = CyberDarkSurface.copy(alpha = 0.96f),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonPurple)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(20.dp)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Title Header with custom neon style
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "⚡ CYBER SHELL MENU",
                                            color = NeonPurple,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            letterSpacing = 1.sp
                                        )
                                        IconButton(onClick = { showMenuSheet = false }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Close Menu",
                                                tint = CyberTextSecondary
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(CyberCardBorder)
                                    )

                                    Text(
                                        text = "Select a sub-system module to deploy:",
                                        color = CyberTextSecondary,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.align(Alignment.Start)
                                    )

                                    // Gorgeous two-column Grid of the sub-options!
                                    val subMenuOptions = listOf(
                                        MenuOptionItem(12, "AI Council", "Health, Wealth & Projects", Icons.Default.Psychology, NeonPurple, "menu_council"),
                                        MenuOptionItem(11, "Creative Studio", "Veo 3 Video & Lyria Music", Icons.Default.AutoAwesome, NeonCyan, "menu_creative"),
                                        MenuOptionItem(10, "Arduino Studio", "Micro IDE & Compiler", Icons.Default.DeveloperBoard, NeonCyan, "menu_arduino"),
                                        MenuOptionItem(9, "Navigation Map", "GPS & Vector Tiles", Icons.Default.Explore, NeonEmerald, "menu_map"),
                                        MenuOptionItem(2, "Global Command", "World Telemetry Node", Icons.Default.Public, NeonPurple, "menu_global"),
                                        MenuOptionItem(1, "Language Tutor", "Translation Engine", Icons.Default.Language, NeonAmber, "menu_tutor"),
                                        MenuOptionItem(8, "USB PC Bridge", "Adb Workspace Tunnel", Icons.Default.Usb, NeonCyan, "menu_usb_pc"),
                                        MenuOptionItem(4, "Sight Vision", "Live Sight AR Engine", Icons.Default.Visibility, NeonEmerald, "menu_sight"),
                                        MenuOptionItem(5, "QR Matrix", "Barcode Synthesizer", Icons.Default.QrCode, NeonPurple, "menu_qr")
                                    )

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        subMenuOptions.chunked(2).forEach { rowItems ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                rowItems.forEach { opt ->
                                                    Surface(
                                                        onClick = {
                                                            viewModel.selectTab(opt.index)
                                                            showMenuSheet = false
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = CyberBlack,
                                                        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(12.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(36.dp)
                                                                    .background(opt.tint.copy(alpha = 0.15f), androidx.compose.foundation.shape.CircleShape)
                                                                    .border(1.dp, opt.tint.copy(alpha = 0.6f), androidx.compose.foundation.shape.CircleShape),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = opt.icon,
                                                                    contentDescription = opt.title,
                                                                    tint = opt.tint,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            Text(
                                                                text = opt.title,
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = FontFamily.Monospace,
                                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                            )
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(
                                                                text = opt.subtitle,
                                                                color = CyberTextMuted,
                                                                fontSize = 8.5.sp,
                                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                if (rowItems.size < 2) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ✨ Full-screen In-App Siri Glow Border Overlay
                    val isSiriGlowEnabled by com.example.system.InshakeSiriGlowOverlayManager.isGlowEnabled.collectAsState()
                    val siriGlowState by com.example.system.InshakeSiriGlowOverlayManager.activeVisualState.collectAsState()
                    val siriGlowConfig by com.example.system.InshakeSiriGlowOverlayManager.currentConfig.collectAsState()
                    val siriGlowAudioRms by com.example.system.InshakeSiriGlowOverlayManager.activeAudioRms.collectAsState()

                    if (isSiriGlowEnabled && siriGlowState != com.example.ui.components.OrbVisualState.IDLE) {
                        com.example.ui.components.InshakeSiriGlowBorder(
                            visualState = siriGlowState,
                            config = siriGlowConfig,
                            audioRmsLevel = siriGlowAudioRms
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppReturnedToForeground()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppPutToBackground()
    }

    @Composable
    private fun BiometricAppLockOverlay(viewModel: InshakeViewModel) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBlack)
                .clickable(enabled = false) {}, // Absorb all click interactions
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            // Procedural glowing grid background
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val gridSpacing = 45.dp.toPx()
                for (x in 0..width.toInt() step gridSpacing.toInt()) {
                    drawLine(
                        color = Color(0xFF0D1B2A).copy(alpha = 0.45f),
                        start = androidx.compose.ui.geometry.Offset(x.toFloat(), 0f),
                        end = androidx.compose.ui.geometry.Offset(x.toFloat(), height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                for (y in 0..height.toInt() step gridSpacing.toInt()) {
                    drawLine(
                        color = Color(0xFF0D1B2A).copy(alpha = 0.45f),
                        start = androidx.compose.ui.geometry.Offset(0f, y.toFloat()),
                        end = androidx.compose.ui.geometry.Offset(width, y.toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            androidx.compose.foundation.layout.Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .border(2.dp, NeonPurple, RoundedCornerShape(20.dp))
                        .background(Color(0xFF0F0A1C)),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Security,
                        contentDescription = "Security Vault Shield",
                        tint = NeonPurple,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Text(
                    text = "CONTAINER SECURED VIA BIOMETRIC",
                    color = NeonPurple,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )

                Text(
                    text = "A hardware biometric scan of your registered phone fingerprint is required to decrypt memory and authenticate access.",
                    color = CyberTextSecondary,
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                androidx.compose.material3.Button(
                    onClick = { viewModel.triggerBiometricsForAppLock("app_startup") },
                    modifier = Modifier
                        .testTag("biometric_app_lock_unlock_button")
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = NeonPurple)
                ) {
                    Icon(imageVector = androidx.compose.material.icons.Icons.Default.Visibility, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("INITIALIZE BIO-SENSOR", color = CyberBlack, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Text(
                    text = "Security Protection: Master Abhishek Saini certified container. Verification executed via secure enclave TEE.",
                    color = CyberTextMuted,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }

    @Composable
    private fun RequestPermissionsOnLaunch() {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { grantedMap ->
            if (grantedMap[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                grantedMap[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
                viewModel.detectCurrentGpsLocation()
            }
        }

        LaunchedEffect(Unit) {
            val permissionsToRequest = mutableListOf<String>()
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.RECORD_AUDIO)
            }
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.CAMERA)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (permissionsToRequest.isNotEmpty()) {
                permissionLauncher.launch(permissionsToRequest.toTypedArray())
            } else {
                viewModel.detectCurrentGpsLocation()
            }
        }
    }
}

@Composable
fun InshakeBottomNavigationBar(
    currentTab: Int,
    onTabSelect: (Int) -> Unit,
    onMenuClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        color = CyberDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            modifier = Modifier.height(70.dp)
        ) {
            val navItems = listOf(
                NavigationItem(0, "INSHAKE", Icons.Default.ChatBubble, "nav_core"),
                NavigationItem(3, "Hacker", Icons.Default.Security, "nav_hacker"),
                NavigationItem(-1, "MENU", Icons.Default.Menu, "nav_menu"),
                NavigationItem(7, "Setting", Icons.Default.Settings, "nav_settings"),
                NavigationItem(6, "Memory", Icons.Default.Memory, "nav_memory")
            )

            navItems.forEach { item ->
                val isSelected = if (item.index == -1) {
                    currentTab in listOf(1, 2, 4, 5, 8, 9, 10, 11, 12)
                } else {
                    currentTab == item.index
                }
                NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                        if (item.index == -1) {
                            onMenuClick()
                        } else {
                            onTabSelect(item.index)
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(20.dp),
                            tint = if (isSelected) NeonCyan else CyberTextMuted
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) NeonCyan else CyberTextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = NeonCyan.copy(alpha = 0.15f),
                        selectedIconColor = NeonCyan,
                        selectedTextColor = NeonCyan,
                        unselectedIconColor = CyberTextMuted,
                        unselectedTextColor = CyberTextMuted
                    ),
                    modifier = Modifier.testTag(item.testTag)
                )
            }
        }
    }
}

data class NavigationItem(
    val index: Int,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String
)

data class MenuOptionItem(
    val index: Int,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val tag: String
)
