package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.GeminiImageService
import com.example.data.model.AIEngineProvider
import com.example.data.model.CameraMotionType
import com.example.data.model.GeneratedArtwork
import com.example.data.model.ImageStudioMode
import com.example.data.model.StudioQualityMode
import com.example.data.model.ClothingPreset
import com.example.data.model.BackgroundPreset
import com.example.data.model.ImageToVideoRequest
import com.example.data.model.LyriaMusicTrack
import com.example.data.model.LyriaVoiceType
import com.example.data.model.MusicGenre
import com.example.data.model.MusicMood
import com.example.data.model.TextToVideoScriptRequest
import com.example.data.model.VeoVideoProject
import com.example.data.model.GeneratedProjectArchitecture
import com.example.data.model.VideoGenerationType
import com.example.data.model.VideoStylePreset
import com.example.data.model.VocalDeliveryStyle
import com.example.ui.InshakeViewModel
import com.example.ui.components.LyriaMusicPlayerView
import com.example.ui.components.VeoVideoPlayerView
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
import androidx.activity.result.PickVisualMediaRequest

/**
 * Creative Studio Screen:
 * 1. 🎬 Veo 3 Video Generator (Text/Blog/Script to Video & Image-to-Video Ad/Portrait Animator)
 * 2. 🎵 Lyria AI Music Studio (Text Prompt to Track & Image to Soundtrack Generator)
 * 3. 🎨 Quantum Image Studio
 * 4. 📁 Project Vault
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreativeStudioScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedMainTab by remember { mutableIntStateOf(0) }

    // Video State
    val isGeneratingVideo by viewModel.isGeneratingVideo.collectAsState()
    val videoProgressStep by viewModel.videoProgressStep.collectAsState()
    val videoProgressFraction by viewModel.videoProgressFraction.collectAsState()
    val currentVideoProject by viewModel.currentVideoProject.collectAsState()
    val savedVideos by viewModel.savedVideoProjects.collectAsState()

    // Music State
    val isGeneratingMusic by viewModel.isGeneratingMusic.collectAsState()
    val musicProgressStep by viewModel.musicProgressStep.collectAsState()
    val currentMusicTrack by viewModel.currentMusicTrack.collectAsState()
    val savedMusicTracks by viewModel.savedMusicTracks.collectAsState()

    // Staged Image for Image-to-Video / Image-to-Music
    val stagedImageBase64 by viewModel.stagedImageBase64.collectAsState()
    val stagedBitmap = remember(stagedImageBase64) {
        stagedImageBase64?.let { GeminiImageService.base64ToBitmap(it) }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bytes = inputStream?.use { it.readBytes() }
                if (bytes != null) {
                    val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    viewModel.setStagedImageBase64(base64)
                    Toast.makeText(context, "📸 Photo staged for Veo 3 / Lyria Studio!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load photo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Quantum Studio Header Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, color = CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            color = NeonCyan.copy(alpha = 0.15f),
                            border = BorderStroke(1.5.dp, NeonCyan)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "QUANTUM CREATIVE STUDIO",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Google Veo 3 Video Gen • Lyria Music Engine",
                                color = NeonCyan,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Vault Count Chip
                    Surface(
                        onClick = { selectedMainTab = 3 },
                        shape = RoundedCornerShape(12.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${savedVideos.size + savedMusicTracks.size}",
                                color = NeonAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Studio Main Tabs
                val tabTitles = listOf("🎬 Veo 3 Video", "🎵 Lyria Music", "🎨 Image Studio", "💻 AI Coder", "📁 Vault")
                ScrollableTabRow(
                    selectedTabIndex = selectedMainTab,
                    edgePadding = 4.dp,
                    containerColor = Color.Transparent,
                    contentColor = NeonCyan,
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedMainTab]),
                            color = when (selectedMainTab) {
                                0 -> NeonCyan
                                1 -> NeonEmerald
                                2 -> NeonPurple
                                3 -> NeonCyan
                                else -> NeonAmber
                            }
                        )
                    },
                    divider = {}
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedMainTab == index,
                            onClick = { selectedMainTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedMainTab == index) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (selectedMainTab == index) Color.White else CyberTextSecondary
                                )
                            }
                        )
                    }
                }
            }
        }

        // Tab Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            when (selectedMainTab) {
                0 -> VeoVideoStudioTab(
                    viewModel = viewModel,
                    stagedBitmap = stagedBitmap,
                    stagedImageBase64 = stagedImageBase64,
                    onPickPhoto = { photoPickerLauncher.launch("image/*") },
                    onClearPhoto = { viewModel.clearStagedImage() },
                    onSwitchToMusicTab = { selectedMainTab = 1 }
                )
                1 -> LyriaMusicStudioTab(
                    viewModel = viewModel,
                    stagedBitmap = stagedBitmap,
                    stagedImageBase64 = stagedImageBase64,
                    onPickPhoto = { photoPickerLauncher.launch("image/*") },
                    onClearPhoto = { viewModel.clearStagedImage() },
                    onSwitchToVideoTab = { selectedMainTab = 0 }
                )
                2 -> ImageStudioSubTab(
                    viewModel = viewModel,
                    onSendToVideo = {
                        selectedMainTab = 0
                    },
                    onSendToMusic = {
                        selectedMainTab = 1
                    }
                )
                3 -> AICoderStudioTab(
                    viewModel = viewModel
                )
                4 -> CreativeVaultTab(
                    savedVideos = savedVideos,
                    savedMusic = savedMusicTracks,
                    savedCodeProjects = viewModel.savedGeneratedProjects.collectAsState().value,
                    savedArtworks = viewModel.savedArtworks.collectAsState().value,
                    viewModel = viewModel,
                    onSelectVideo = { vid ->
                        viewModel.setCurrentVideoProject(vid)
                        selectedMainTab = 0
                    },
                    onSelectMusic = { track ->
                        viewModel.setCurrentMusicTrack(track)
                        selectedMainTab = 1
                    },
                    onSelectCodeProject = { project ->
                        viewModel.setActiveGeneratedProject(project)
                        selectedMainTab = 3
                    },
                    onSelectArtwork = { art ->
                        viewModel.setStagedImageFromBase64(art.base64Data)
                        selectedMainTab = 2
                    }
                )
            }
        }
    }
}

/**
 * 🎬 Veo 3 Video Studio Tab
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VeoVideoStudioTab(
    viewModel: InshakeViewModel,
    stagedBitmap: Bitmap?,
    stagedImageBase64: String?,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onSwitchToMusicTab: () -> Unit
) {
    var videoMode by remember { mutableIntStateOf(0) } // 0: Text-to-Video, 1: Image-to-Video / Product Ad
    var scriptInput by remember { mutableStateOf("") }
    var motionPrompt by remember { mutableStateOf("") }

    var selectedStyle by remember { mutableStateOf(VideoStylePreset.AUTO_MATCH) }
    var selectedMotion by remember { mutableStateOf(CameraMotionType.ORBIT_360) }
    var selectedAnimationMode by remember { mutableStateOf(VideoGenerationType.PRODUCT_DYNAMIC_AD) }
    var selectedAspectRatio by remember { mutableStateOf("16:9") }
    var selectedDurationSec by remember { mutableIntStateOf(8) }
    var includeSoundtrack by remember { mutableStateOf(true) }
    var includeVoiceNarration by remember { mutableStateOf(false) }
    var selectedVideoVoice by remember { mutableStateOf<LyriaVoiceType>(LyriaVoiceType.KORE_SOOTHING) }
    var isStoryAndCharactersMode by remember { mutableStateOf(true) }
    var selectedAiEngine by remember { mutableStateOf<AIEngineProvider>(AIEngineProvider.OPEN_SOURCE_NEURAL) }
    var selectedAudience by remember { mutableStateOf("Children & Family") }

    val isGenerating by viewModel.isGeneratingVideo.collectAsState()
    val isRefiningPrompt by viewModel.isRefiningPrompt.collectAsState()
    val progressStep by viewModel.videoProgressStep.collectAsState()
    val progressFraction by viewModel.videoProgressFraction.collectAsState()
    val videoError by viewModel.videoError.collectAsState()
    val currentProject by viewModel.currentVideoProject.collectAsState()

    var originalScriptInput by remember { mutableStateOf<String?>(null) }
    var isPromptRefined by remember { mutableStateOf(false) }
    var autoRefinePrompt by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Current Rendered Video Player (if available)
        if (currentProject != null) {
            item {
                Text(
                    text = "🎬 ACTIVE VEO 3 VIDEO PRODUCTION",
                    color = NeonCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(6.dp))
                VeoVideoPlayerView(
                    project = currentProject!!,
                    onAttachMusicClick = onSwitchToMusicTab
                )
            }
        }

        // Mode Switcher Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { videoMode = 0 },
                            shape = RoundedCornerShape(10.dp),
                            color = if (videoMode == 0) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (videoMode == 0) NeonCyan else CyberCardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Movie, contentDescription = null, tint = if (videoMode == 0) NeonCyan else CyberTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Text / Script / Blog", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Turn blog/story to video", color = CyberTextSecondary, fontSize = 9.sp)
                            }
                        }

                        Surface(
                            onClick = { videoMode = 1 },
                            shape = RoundedCornerShape(10.dp),
                            color = if (videoMode == 1) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (videoMode == 1) NeonPurple else CyberCardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = if (videoMode == 1) NeonPurple else CyberTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Animate Photo / Ad", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Veo 3 3D Ad & Alive Portrait", color = CyberTextSecondary, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }

        // Mode 0: Text / Script / Blog to Video
        if (videoMode == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "📝 BLOG / SCRIPT / PRODUCT DESCRIPTION",
                            color = NeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = scriptInput,
                            onValueChange = { 
                                scriptInput = it
                                isPromptRefined = false 
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("veo_script_field"),
                            placeholder = {
                                Text(
                                    text = "Paste your blog post, script, story scene, or product description. Veo 3 AI Director will automatically storyboard, generate keyframes, synthesize motion, and score a soundtrack...",
                                    color = CyberTextMuted,
                                    fontSize = 11.5.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedContainerColor = CyberCardSurface,
                                unfocusedContainerColor = CyberCardSurface
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // ✨ Gemini Flash-Lite Prompt Refiner Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    if (scriptInput.isNotBlank() && !isRefiningPrompt) {
                                        if (originalScriptInput == null) {
                                            originalScriptInput = scriptInput
                                        }
                                        viewModel.refineVideoPrompt(scriptInput, selectedStyle) { refined ->
                                            scriptInput = refined
                                            isPromptRefined = true
                                        }
                                    }
                                },
                                enabled = scriptInput.isNotBlank() && !isRefiningPrompt,
                                shape = RoundedCornerShape(16.dp),
                                color = if (isPromptRefined) NeonEmerald.copy(alpha = 0.18f) else NeonCyan.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, if (isPromptRefined) NeonEmerald else NeonCyan),
                                modifier = Modifier.testTag("prompt_refiner_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isRefiningPrompt) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            color = NeonCyan,
                                            strokeWidth = 1.5.dp
                                        )
                                        Text(
                                            text = "✨ Gemini Flash-Lite Refining...",
                                            color = NeonCyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else if (isPromptRefined) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Refined",
                                            tint = NeonEmerald,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "✨ Refined with Gemini Flash-Lite",
                                            color = NeonEmerald,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "Refine",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "✨ Refine Prompt with Gemini Flash-Lite",
                                            color = NeonCyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (isPromptRefined && originalScriptInput != null) {
                                Surface(
                                    onClick = {
                                        scriptInput = originalScriptInput.orEmpty()
                                        isPromptRefined = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CyberCardSurface,
                                    border = BorderStroke(0.5.dp, CyberCardBorder)
                                ) {
                                    Text(
                                        text = "Undo",
                                        color = CyberTextSecondary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Template Chips
                        Text("⚡ Quick Inspiration Scripts:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val templates = listOf(
                                "🕹️ Trendy 80s Retro synthwave adventure with Johnny Voltage and neon laser grids (1985 Retro Video)",
                                "📰 Tech Blog & Video: The revolution of autonomous AI agents and neural storytellers",
                                "🐭 A brave little rat Pip chasing a giant clumsy cat Barnaby through a neighborhood (Children Story & Characters)",
                                "🚀 Quantum Neural Headset 4K Launch Commercial with 3D turntable product highlights",
                                "⚡ Cyberpunk 2099 Flying Vehicle chase through neon skyscraper rain",
                                "☕ Specialty Espresso Brewing Process with warm cinematic sunlight and steam"
                            )
                            items(templates) { templ ->
                                Surface(
                                    onClick = { scriptInput = templ },
                                    shape = RoundedCornerShape(8.dp),
                                    color = CyberCardSurface,
                                    border = BorderStroke(0.5.dp, CyberCardBorder)
                                ) {
                                    Text(
                                        text = templ.take(35) + "...",
                                        color = CyberTextPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Story & Character Studio Pipeline Configuration
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, if (isStoryAndCharactersMode) NeonEmerald else CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.AutoStories,
                                    contentDescription = null,
                                    tint = if (isStoryAndCharactersMode) NeonEmerald else CyberTextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        "STORY & CHARACTER STUDIO PIPELINE",
                                        color = if (isStoryAndCharactersMode) NeonEmerald else CyberTextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        "Creates Story narrative, Cast of Characters (Rat, Cat) & Scene Video",
                                        color = CyberTextSecondary,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                            Switch(
                                checked = isStoryAndCharactersMode,
                                onCheckedChange = { isStoryAndCharactersMode = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NeonEmerald,
                                    checkedTrackColor = NeonEmerald.copy(alpha = 0.3f),
                                    uncheckedTrackColor = CyberCardBorder
                                )
                            )
                        }

                        if (isStoryAndCharactersMode) {
                            Spacer(modifier = Modifier.height(10.dp))

                            // Creative AI Engine Selector
                            Text("🌐 CREATIVE AI ENGINE:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val engines = listOf(
                                    Pair(AIEngineProvider.OPEN_SOURCE_NEURAL, "🌐 Open-Source AI\n(Llama 3 / Flux)"),
                                    Pair(AIEngineProvider.GEMINI_ENTERPRISE, "✨ Gemini AI\n(Studio Engine)"),
                                    Pair(AIEngineProvider.HYBRID_AUTO, "🚀 Hybrid Smart\n(Auto Optimal)")
                                )
                                engines.forEach { (engine, label) ->
                                    val isSelected = selectedAiEngine == engine
                                    Surface(
                                        onClick = { selectedAiEngine = engine },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) NeonCyan else CyberTextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Audience Selector
                            Text("🎯 TARGET AUDIENCE:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Children & Family", "Kids Cartoon", "General Audience", "Teen & Creative").forEach { aud ->
                                    val isSelected = selectedAudience == aud
                                    Surface(
                                        onClick = { selectedAudience = aud },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                                    ) {
                                        Text(
                                            text = aud,
                                            color = if (isSelected) NeonPurple else CyberTextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Mode 1: Animate Image / Product Ad
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "📸 UPLOAD / STAGE PHOTO FOR VEO 3 ANIMATION",
                            color = NeonPurple,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (stagedBitmap != null && stagedImageBase64 != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, NeonPurple, RoundedCornerShape(12.dp))
                            ) {
                                Image(
                                    bitmap = stagedBitmap.asImageBitmap(),
                                    contentDescription = "Staged Image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = onClearPhoto,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(28.dp)
                                        .background(CyberBlack.copy(alpha = 0.7f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Surface(
                                onClick = onPickPhoto,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                color = CyberCardSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Tap to Upload Product Photo or Character Portrait", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Supports PNG, JPG, WebP", color = CyberTextSecondary, fontSize = 9.5.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Animation Mode Selection
                        Text("🎯 Animation Purpose:", color = CyberTextSecondary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val modes = listOf(
                                Triple(VideoGenerationType.PRODUCT_DYNAMIC_AD, "🏢 3D Product Ad", "Turntable & neon lighting"),
                                Triple(VideoGenerationType.CHARACTER_PORTRAIT_ANIMATE, "👤 Alive Portrait", "Blinking & breathing"),
                                Triple(VideoGenerationType.CINEMATIC_LANDSCAPE, "🌄 Live Scene", "Drifting sky & fog")
                            )
                            modes.forEach { (mode, title, sub) ->
                                Surface(
                                    onClick = { selectedAnimationMode = mode },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedAnimationMode == mode) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (selectedAnimationMode == mode) NeonPurple else CyberCardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(sub, color = CyberTextSecondary, fontSize = 8.sp, maxLines = 1)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = motionPrompt,
                            onValueChange = { motionPrompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = when (selectedAnimationMode) {
                                        VideoGenerationType.PRODUCT_DYNAMIC_AD -> "e.g. 3D turntable spin with glowing neon laser streaks and glossy reflections..."
                                        VideoGenerationType.CHARACTER_PORTRAIT_ANIMATE -> "e.g. Natural confident smile, subtle head tilt, soft hair breeze..."
                                        else -> "e.g. Dynamic camera push with floating glowing particles..."
                                    },
                                    color = CyberTextMuted,
                                    fontSize = 11.5.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedBorderColor = NeonPurple,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedContainerColor = CyberCardSurface,
                                unfocusedContainerColor = CyberCardSurface
                            )
                        )
                    }
                }
            }
        }

        // Camera Motion & Parameters Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "🎥 CINEMATIC CAMERA & MOTION CONTROLS",
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Camera Motions
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CameraMotionType.values()) { motion ->
                            Surface(
                                onClick = { selectedMotion = motion },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedMotion == motion) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (selectedMotion == motion) NeonCyan else CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selectedMotion == motion) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
                                    }
                                    Text(motion.displayName, color = Color.White, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Style Presets
                    Text("🎨 Visual Aesthetic Style:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(VideoStylePreset.values()) { style ->
                            Surface(
                                onClick = { selectedStyle = style },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedStyle == style) NeonEmerald.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (selectedStyle == style) NeonEmerald else CyberCardBorder)
                            ) {
                                Text(
                                    text = style.displayName,
                                    color = if (selectedStyle == style) NeonEmerald else CyberTextPrimary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Aspect Ratio & Duration Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Aspect Ratio
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Aspect:", color = CyberTextSecondary, fontSize = 10.5.sp)
                            listOf("16:9", "9:16", "1:1", "4:3").forEach { ar ->
                                Surface(
                                    onClick = { selectedAspectRatio = ar },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selectedAspectRatio == ar) NeonAmber.copy(alpha = 0.25f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (selectedAspectRatio == ar) NeonAmber else CyberCardBorder)
                                ) {
                                    Text(
                                        text = ar,
                                        color = if (selectedAspectRatio == ar) NeonAmber else CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Duration
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Length:", color = CyberTextSecondary, fontSize = 10.5.sp)
                            listOf(5, 8).forEach { sec ->
                                Surface(
                                    onClick = { selectedDurationSec = sec },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selectedDurationSec == sec) NeonCyan.copy(alpha = 0.25f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (selectedDurationSec == sec) NeonCyan else CyberCardBorder)
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        color = if (selectedDurationSec == sec) NeonCyan else CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Lyria Soundtrack Sync Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Audiotrack, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                            Text("Auto-Compose Lyria Soundtrack for Video", color = CyberTextPrimary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = includeSoundtrack,
                            onCheckedChange = { includeSoundtrack = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonEmerald,
                                checkedTrackColor = NeonEmerald.copy(alpha = 0.3f),
                                uncheckedTrackColor = CyberCardBorder
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // AI Voiceover Narration Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Text("AI Voiceover Narration", color = CyberTextPrimary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = includeVoiceNarration,
                            onCheckedChange = { includeVoiceNarration = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonPurple,
                                checkedTrackColor = NeonPurple.copy(alpha = 0.3f),
                                uncheckedTrackColor = CyberCardBorder
                            )
                        )
                    }

                    if (includeVoiceNarration) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Narration Voice Persona:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LyriaVoiceType.values().filter { it != LyriaVoiceType.NONE }) { voice ->
                                val isSelected = selectedVideoVoice == voice
                                Surface(
                                    onClick = { selectedVideoVoice = voice },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                        Text(
                                            text = voice.displayName,
                                            color = if (isSelected) NeonPurple else CyberTextPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = voice.genderDescription,
                                            color = if (isSelected) NeonPurple.copy(alpha = 0.8f) else CyberTextSecondary,
                                            fontSize = 8.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Progress Indicator (when generating)
        if (isGenerating) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = progressStep,
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = NeonCyan,
                            trackColor = CyberCardBorder
                        )
                    }
                }
            }
        }

        // Prominent Error Banner if Generation Failed
        if (!videoError.isNullOrBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0x33FF3333)),
                    border = BorderStroke(1.5.dp, Color(0xFFFF4444)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Error",
                            tint = Color(0xFFFF5555),
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VEO 3.1 GENERATION FAILED",
                                color = Color(0xFFFF6666),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = videoError ?: "An unexpected error occurred during generation.",
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { viewModel.clearVideoError() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color.LightGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Phase 5 Video Engine: Scene Review Card
        item {
            com.example.ui.components.MaxInlineVideoReviewCard(
                planner = viewModel.videoScenePlanner,
                isGenerating = isGenerating,
                progressStep = progressStep,
                progressFraction = progressFraction,
                currentVideo = currentProject,
                onApproveAndRender = { viewModel.approveAndRenderCurrentScenePlan() },
                onNavigateToStudio = { /* already here */ }
            )
        }

        // Phase 5: Plan & Review Scenes Button
        item {
            OutlinedButton(
                onClick = {
                    val topic = scriptInput.ifBlank { "Futuristic Cyberpunk showcase with neon lights and high tech vehicles" }
                    viewModel.planVideoScenes(topic, selectedStyle)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("plan_video_scenes_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonEmerald),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Movie, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Text("📋 PLAN & REVIEW SCENES WITH CHARACTER ANCHORS (PHASE 5)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Generate Action Button
        item {
            Button(
                onClick = {
                    if (videoMode == 0) {
                        val finalPrompt = scriptInput.ifBlank { "Futuristic Cyberpunk showcase with neon lights and high tech vehicles" }
                        if (autoRefinePrompt && !isPromptRefined) {
                            viewModel.refineVideoPrompt(finalPrompt, selectedStyle) { refined ->
                                scriptInput = refined
                                isPromptRefined = true
                                viewModel.generateTextToVideo(
                                    TextToVideoScriptRequest(
                                        topicOrScript = refined,
                                        stylePreset = selectedStyle,
                                        cameraMotion = selectedMotion,
                                        aspectRatio = selectedAspectRatio,
                                        durationSec = selectedDurationSec,
                                        includeMusic = includeSoundtrack,
                                        includeVoiceNarration = includeVoiceNarration,
                                        voiceType = selectedVideoVoice,
                                        isStoryAndCharactersMode = isStoryAndCharactersMode,
                                        aiEngine = selectedAiEngine,
                                        storyAudience = selectedAudience
                                    )
                                )
                            }
                        } else {
                            viewModel.generateTextToVideo(
                                TextToVideoScriptRequest(
                                    topicOrScript = finalPrompt,
                                    stylePreset = selectedStyle,
                                    cameraMotion = selectedMotion,
                                    aspectRatio = selectedAspectRatio,
                                    durationSec = selectedDurationSec,
                                    includeMusic = includeSoundtrack,
                                    includeVoiceNarration = includeVoiceNarration,
                                    voiceType = selectedVideoVoice,
                                    isStoryAndCharactersMode = isStoryAndCharactersMode,
                                    aiEngine = selectedAiEngine,
                                    storyAudience = selectedAudience
                                )
                            )
                        }
                    } else {
                        if (stagedImageBase64 != null) {
                            val finalMotion = motionPrompt.ifBlank {
                                when (selectedAnimationMode) {
                                    VideoGenerationType.PRODUCT_DYNAMIC_AD -> "3D dynamic turntable product showcase with neon reflections"
                                    VideoGenerationType.CHARACTER_PORTRAIT_ANIMATE -> "Natural alive portrait with gentle breathing and eye movements"
                                    else -> "Cinematic camera flythrough"
                                }
                            }
                            viewModel.animateImageToVideo(
                                ImageToVideoRequest(
                                    sourceImageBase64 = stagedImageBase64,
                                    motionPrompt = finalMotion,
                                    animationMode = selectedAnimationMode,
                                    cameraMotion = selectedMotion,
                                    stylePreset = selectedStyle,
                                    aspectRatio = selectedAspectRatio,
                                    durationSec = selectedDurationSec,
                                    includeMusic = includeSoundtrack
                                )
                            )
                        } else {
                            onPickPhoto()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_veo_video_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.2f)),
                border = BorderStroke(1.5.dp, NeonCyan),
                enabled = !isGenerating
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (videoMode == 0) Icons.Default.Movie else Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = NeonCyan
                    )
                    Text(
                        text = if (videoMode == 0) {
                            if (isStoryAndCharactersMode) "🎬 GENERATE AI STORY, CAST & VIDEO" else "⚡ GENERATE VEO 3 VIDEO CLIP"
                        } else {
                            "✨ ANIMATE IMAGE WITH VEO 3"
                        },
                        color = NeonCyan,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * 🎵 Lyria AI Music Studio Tab
 */
@Composable
private fun LyriaMusicStudioTab(
    viewModel: InshakeViewModel,
    stagedBitmap: Bitmap?,
    stagedImageBase64: String?,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onSwitchToVideoTab: () -> Unit
) {
    var musicMode by remember { mutableIntStateOf(0) } // 0: Text to Music, 1: Image to Harmonic Soundtrack
    var musicPrompt by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf(MusicMood.CYBERPUNK) }
    var selectedGenre by remember { mutableStateOf(MusicGenre.SYNTHWAVE) }
    var selectedBpm by remember { mutableIntStateOf(120) }
    var selectedDuration by remember { mutableIntStateOf(15) }
    var isJingleMode by remember { mutableStateOf(false) }
    var selectedVoiceType by remember { mutableStateOf(LyriaVoiceType.NONE) }
    var selectedVocalDelivery by remember { mutableStateOf(VocalDeliveryStyle.SUNG_MELODY) }
    var lyricsInput by remember { mutableStateOf("") }
    var isGeneratingLyrics by remember { mutableStateOf(false) }

    val isGenerating by viewModel.isGeneratingMusic.collectAsState()
    val progressStep by viewModel.musicProgressStep.collectAsState()
    val currentTrack by viewModel.currentMusicTrack.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Rendered Music Player
        if (currentTrack != null) {
            item {
                Text(
                    text = "🎵 ACTIVE LYRIA SYNTHESIZER SCORE",
                    color = NeonEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(6.dp))
                LyriaMusicPlayerView(
                    track = currentTrack!!,
                    onAttachToVideoClick = {
                        viewModel.attachMusicToActiveVideo(currentTrack!!)
                        onSwitchToVideoTab()
                    }
                )
            }
        }

        // Mode Switcher
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { musicMode = 0 },
                            shape = RoundedCornerShape(10.dp),
                            color = if (musicMode == 0) NeonEmerald.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (musicMode == 0) NeonEmerald else CyberCardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = if (musicMode == 0) NeonEmerald else CyberTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Text to Soundtrack", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Prompt, BPM & Instruments", color = CyberTextSecondary, fontSize = 9.sp)
                            }
                        }

                        Surface(
                            onClick = { musicMode = 1 },
                            shape = RoundedCornerShape(10.dp),
                            color = if (musicMode == 1) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (musicMode == 1) NeonPurple else CyberCardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = if (musicMode == 1) NeonPurple else CyberTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Image to Score", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Visual Mood Harmonization", color = CyberTextSecondary, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }

        // Mode 0: Text Prompt Inputs
        if (musicMode == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "💬 SOUNDTRACK CONCEPT / PROMPT",
                            color = NeonEmerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = musicPrompt,
                            onValueChange = { musicPrompt = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .testTag("lyria_prompt_field"),
                            placeholder = {
                                Text(
                                    text = "Describe your desired soundtrack, background beat, brand jingle, or soundscape...",
                                    color = CyberTextMuted,
                                    fontSize = 11.5.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedBorderColor = NeonEmerald,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedContainerColor = CyberCardSurface,
                                unfocusedContainerColor = CyberCardSurface
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Inspiration Chips
                        Text("⚡ Instant Music Ideas:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val ideas = listOf(
                                "⚡ Cyberpunk synthwave bass drop with retro 80s drums",
                                "☕ Chill lo-fi study beat with vinyl crackle and electric piano",
                                "🔔 Catchy 15s commercial tech startup promo jingle",
                                "🎬 Epic orchestral string build-up for action trailer",
                                "🕺 Upbeat neon funk disco groove with slap bass"
                            )
                            items(ideas) { idea ->
                                Surface(
                                    onClick = { musicPrompt = idea },
                                    shape = RoundedCornerShape(8.dp),
                                    color = CyberCardSurface,
                                    border = BorderStroke(0.5.dp, CyberCardBorder)
                                ) {
                                    Text(
                                        text = idea.take(30) + "...",
                                        color = CyberTextPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Mode 1: Image to Music
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "🖼️ SELECT ARTWORK / PHOTO FOR VISUAL SCORING",
                            color = NeonPurple,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (stagedBitmap != null && stagedImageBase64 != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, NeonPurple, RoundedCornerShape(12.dp))
                            ) {
                                Image(
                                    bitmap = stagedBitmap.asImageBitmap(),
                                    contentDescription = "Staged Art",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = onClearPhoto,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(28.dp)
                                        .background(CyberBlack.copy(alpha = 0.7f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Surface(
                                onClick = onPickPhoto,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                color = CyberCardSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Upload Image to Harmonize Soundtrack", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Lyria Vision analyzes color, mood, and scene aesthetics", color = CyberTextSecondary, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Musical Attributes (Mood, Genre, BPM, Duration)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "🎛️ HARMONIC & SYNTHESIZER CONTROLS",
                        color = NeonEmerald,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Mood Grid
                    Text("Emotional Mood:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MusicMood.values()) { mood ->
                            Surface(
                                onClick = { selectedMood = mood },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedMood == mood) NeonEmerald.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (selectedMood == mood) NeonEmerald else CyberCardBorder)
                            ) {
                                Text(
                                    text = "${mood.emoji} ${mood.displayName}",
                                    color = if (selectedMood == mood) NeonEmerald else CyberTextPrimary,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Genre Grid
                    Text("Music Genre:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MusicGenre.values()) { genre ->
                            Surface(
                                onClick = { selectedGenre = genre },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedGenre == genre) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (selectedGenre == genre) NeonCyan else CyberCardBorder)
                            ) {
                                Text(
                                    text = genre.displayName,
                                    color = if (selectedGenre == genre) NeonCyan else CyberTextPrimary,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // BPM Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tempo (BPM):", color = CyberTextSecondary, fontSize = 10.5.sp)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NeonAmber.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, NeonAmber)
                        ) {
                            Text(
                                text = "$selectedBpm BPM",
                                color = NeonAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Slider(
                        value = selectedBpm.toFloat(),
                        onValueChange = { selectedBpm = it.toInt() },
                        valueRange = 60f..180f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = NeonAmber,
                            activeTrackColor = NeonAmber,
                            inactiveTrackColor = CyberCardBorder
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Duration & Jingle Mode Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Duration:", color = CyberTextSecondary, fontSize = 10.5.sp)
                            listOf(15, 30, 60).forEach { dur ->
                                Surface(
                                    onClick = { selectedDuration = dur },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selectedDuration == dur) NeonEmerald.copy(alpha = 0.25f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (selectedDuration == dur) NeonEmerald else CyberCardBorder)
                                ) {
                                    Text(
                                        text = "${dur}s",
                                        color = if (selectedDuration == dur) NeonEmerald else CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Jingle mode toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Jingle Mode", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Switch(
                                checked = isJingleMode,
                                onCheckedChange = { isJingleMode = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NeonEmerald,
                                    checkedTrackColor = NeonEmerald.copy(alpha = 0.3f),
                                    uncheckedTrackColor = CyberCardBorder
                                )
                            )
                        }
                    }
                }
            }
        }

        // Voice Synthesis & Vocal Persona Card (All Lyria Voice Types & Delivery Styles)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, if (selectedVoiceType != LyriaVoiceType.NONE) NeonPurple else CyberCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Text(
                                text = "🎤 LYRIA VOCAL SYNTHESIS & VOICE PERSONA",
                                color = NeonPurple,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (selectedVoiceType != LyriaVoiceType.NONE) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = NeonPurple.copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, NeonPurple)
                            ) {
                                Text(
                                    text = "VOCALS ACTIVE",
                                    color = NeonPurple,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Voice Persona (All 16 Neural Voices):", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LyriaVoiceType.values()) { voice ->
                            val isSelected = selectedVoiceType == voice
                            Surface(
                                onClick = { selectedVoiceType = voice },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                    Text(
                                        text = voice.displayName,
                                        color = if (isSelected) NeonPurple else CyberTextPrimary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = voice.genderDescription,
                                        color = if (isSelected) NeonPurple.copy(alpha = 0.8f) else CyberTextSecondary,
                                        fontSize = 8.5.sp
                                    )
                                }
                            }
                        }
                    }

                    if (selectedVoiceType != LyriaVoiceType.NONE) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Vocal Delivery Style:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VocalDeliveryStyle.values()) { style ->
                                val isSelected = selectedVocalDelivery == style
                                Surface(
                                    onClick = { selectedVocalDelivery = style },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                                ) {
                                    Text(
                                        text = style.displayName,
                                        color = if (isSelected) NeonCyan else CyberTextPrimary,
                                        fontSize = 10.5.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Vocal Lyrics / Refrain:", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)

                            Surface(
                                onClick = {
                                    val currentPrompt = musicPrompt.ifBlank { "${selectedMood.displayName} ${selectedGenre.displayName} track" }
                                    isGeneratingLyrics = true
                                    viewModel.generateLyricsForSong(
                                        prompt = currentPrompt,
                                        mood = selectedMood,
                                        genre = selectedGenre,
                                        voiceType = selectedVoiceType,
                                        delivery = selectedVocalDelivery
                                    ) { generated ->
                                        lyricsInput = generated
                                        isGeneratingLyrics = false
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = NeonPurple.copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, NeonPurple),
                                enabled = !isGeneratingLyrics
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isGeneratingLyrics) {
                                        CircularProgressIndicator(color = NeonPurple, modifier = Modifier.size(10.dp))
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(11.dp))
                                    }
                                    Text(
                                        text = if (isGeneratingLyrics) "Writing..." else "✨ AI Lyrics Writer",
                                        color = NeonPurple,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedTextField(
                            value = lyricsInput,
                            onValueChange = { lyricsInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp),
                            placeholder = {
                                Text(
                                    "Enter lyrics/hook or tap 'AI Lyrics Writer' to generate verses matching voice...",
                                    color = CyberTextMuted,
                                    fontSize = 10.5.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedBorderColor = NeonPurple,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedContainerColor = CyberCardSurface,
                                unfocusedContainerColor = CyberCardSurface
                            )
                        )
                    }
                }
            }
        }

        // Live Progress Indicator
        if (isGenerating) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = NeonEmerald, modifier = Modifier.size(20.dp))
                        Text(
                            text = progressStep,
                            color = NeonEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Generate Music Button
        item {
            Button(
                onClick = {
                    if (musicMode == 0) {
                        val prompt = musicPrompt.ifBlank { "Cyberpunk Synthwave rhythm with heavy bass" }
                        viewModel.generateLyriaMusic(
                            prompt = prompt,
                            mood = selectedMood,
                            genre = selectedGenre,
                            bpm = selectedBpm,
                            durationSec = selectedDuration,
                            isJingle = isJingleMode,
                            voiceType = selectedVoiceType,
                            lyrics = lyricsInput,
                            vocalDelivery = selectedVocalDelivery
                        )
                    } else {
                        if (stagedImageBase64 != null) {
                            viewModel.generateMusicFromImage(
                                imageBase64 = stagedImageBase64,
                                genre = selectedGenre,
                                durationSec = selectedDuration,
                                voiceType = selectedVoiceType
                            )
                        } else {
                            onPickPhoto()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_lyria_music_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.2f)),
                border = BorderStroke(1.5.dp, NeonEmerald),
                enabled = !isGenerating
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonEmerald)
                    Text(
                        text = if (musicMode == 0) "🎵 SYNTHESIZE LYRIA SOUNDTRACK" else "🖼️ COMPOSE SCORE FROM IMAGE",
                        color = NeonEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * 🎨 Integrated Pro Quantum Image Studio Sub-Tab
 */
@Composable
private fun ImageStudioSubTab(
    viewModel: InshakeViewModel,
    onSendToVideo: () -> Unit,
    onSendToMusic: () -> Unit
) {
    val context = LocalContext.current
    var promptInput by remember { mutableStateOf("") }
    var tryOnFitNotes by remember { mutableStateOf("") }
    var selectedAspectRatio by remember { mutableStateOf("1:1") }

    // Pro Adjustments Sliders States
    var showAdjustments by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1.0f) }
    var saturation by remember { mutableFloatStateOf(1.0f) }
    var warmth by remember { mutableFloatStateOf(0f) }
    var vignette by remember { mutableFloatStateOf(0f) }
    var cyberGlow by remember { mutableFloatStateOf(0f) }
    var filmGrain by remember { mutableFloatStateOf(0f) }

    // States from ViewModel
    val stagedImageBase64 by viewModel.stagedImageBase64.collectAsState()
    val stagedGarmentBase64 by viewModel.stagedGarmentImageBase64.collectAsState()
    val stagedCustomBgBase64 by viewModel.stagedCustomBackgroundImageBase64.collectAsState()
    val selectedMode by viewModel.selectedImageStudioMode.collectAsState()
    val selectedQualityMode by viewModel.selectedQualityMode.collectAsState()
    val isGenerating by viewModel.isGeneratingImage.collectAsState()
    val savedArtworks by viewModel.savedArtworks.collectAsState()

    val stagedPersonBitmapState = produceState<Bitmap?>(initialValue = null, stagedImageBase64) {
        value = withContext(Dispatchers.IO) {
            stagedImageBase64?.let { GeminiImageService.base64ToBitmap(it) }
        }
    }
    val stagedPersonBitmap = stagedPersonBitmapState.value

    val stagedGarmentBitmapState = produceState<Bitmap?>(initialValue = null, stagedGarmentBase64) {
        value = withContext(Dispatchers.IO) {
            stagedGarmentBase64?.let { GeminiImageService.base64ToBitmap(it) }
        }
    }
    val stagedGarmentBitmap = stagedGarmentBitmapState.value

    val stagedCustomBgBitmapState = produceState<Bitmap?>(initialValue = null, stagedCustomBgBase64) {
        value = withContext(Dispatchers.IO) {
            stagedCustomBgBase64?.let { GeminiImageService.base64ToBitmap(it) }
        }
    }
    val stagedCustomBgBitmap = stagedCustomBgBitmapState.value

    // Launchers for Person Photo
    val personGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.stageImageFromUri(context, uri)
        }
    }

    val personCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val base64 = GeminiImageService.bitmapToBase64(bitmap, Bitmap.CompressFormat.PNG, 95)
            viewModel.stageImageForEdit(base64)
            Toast.makeText(context, "Person photo captured & staged!", Toast.LENGTH_SHORT).show()
        }
    }

    // Launchers for Garment Photo (Try-On)
    val garmentGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.stageGarmentFromUri(context, uri)
        }
    }

    val garmentCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val base64 = GeminiImageService.bitmapToBase64(bitmap, Bitmap.CompressFormat.PNG, 95)
            viewModel.stageGarmentImage(base64)
            Toast.makeText(context, "Garment photo captured & staged!", Toast.LENGTH_SHORT).show()
        }
    }

    // Launcher for Custom Background
    val customBgGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.stageCustomBackgroundFromUri(context, uri)
        }
    }

    // Presets for Changing Clothes
    val clothingPresets = remember {
        listOf(
            ClothingPreset("Bespoke Tuxedo", "Tailored Navy Silk Lapels", "tailored bespoke navy blue tuxedo suit with silk satin lapels, crisp white dress shirt, and bow tie, luxury Italian styling", "🤵"),
            ClothingPreset("Red Evening Gown", "Haute Couture Silk Drape", "haute couture emerald red satin evening gown with flowing silk drape, delicate embroidery, and elegant neckline", "💃"),
            ClothingPreset("Cyber Streetwear", "Neon Techwear Buckles", "cyberpunk neon high-collar leather jacket with techwear buckles, reflective trim, and futuristic styling", "🧥"),
            ClothingPreset("Summer Linen Fit", "Relaxed Mediterranean", "relaxed minimalist beige linen button-down shirt and tailored casual pants, Mediterranean summer aesthetic", "👕"),
            ClothingPreset("80s Windbreaker", "Pastel Geometric Retro", "authentic 1980s retro pastel geometric color-block windbreaker jacket, nostalgic vintage fashion", "🧥"),
            ClothingPreset("Silk Kimono", "Gold Embroidered Robe", "luxurious traditional silk kimono robe with gold embroidery, Japanese floral motif, and wide flowing sleeves", "🥋"),
            ClothingPreset("Athletic Activewear", "Sleek Performance Fit", "high-performance athletic sportswear compression top, sleek matte finish, fitness apparel", "🏃"),
            ClothingPreset("Distressed Leather", "Classic Biker Jacket", "classic dark brown distressed leather motorcycle jacket with metallic zippers and textured grain", "🦺")
        )
    }

    // Presets for Changing Background
    val backgroundPresets = remember {
        listOf(
            BackgroundPreset("Tokyo Neon Night", "Cyberpunk Rain City", "rain-slicked futuristic Tokyo street at night, glowing neon kanji signs, holographic ads, volumetric fog", "🌆"),
            BackgroundPreset("Paris Golden Hour", "Eiffel Balcony View", "luxurious Parisian rooftop balcony with wrought iron railing, golden hour sunset, Eiffel Tower softly blurred in background", "🗼"),
            BackgroundPreset("Luxury Penthouse", "City Skyline Sunset", "ultra-modern minimalist penthouse living room with floor-to-ceiling glass windows overlooking city skyline at dusk", "🏙️"),
            BackgroundPreset("Tropical Beach", "Sunset Palms & Waves", "pristine white sand tropical beach at warm pastel sunset, gentle turquoise waves, silhouetted palm trees", "🏖️"),
            BackgroundPreset("Minimalist Studio", "Warm Diffused Cyclorama", "clean high-end photo studio with neutral warm grey cyclorama backdrop, soft diffusion light, and elegant rim highlight", "🏛️"),
            BackgroundPreset("Alpine Peak", "Misty Sunrise Summit", "breathtaking alpine mountain summit at sunrise, dramatic sun rays cutting through golden morning clouds", "🏔️"),
            BackgroundPreset("Starship Bridge", "Nebula Cosmic Window", "sleek futuristic starship bridge, panoramic observation windows showing deep nebula stars and cosmic light", "🚀")
        )
    }

    // Creative Style Presets (Text-to-Image)
    val textToImagePresets = listOf(
        "8K Ultra-HDR" to "8k cinematic ultra-HDR resolution, photorealistic, dramatic rim lighting, intricate textures",
        "Trendy 80s Photo" to "Authentic 1980s trendy vintage yearbook photo, neon laser backdrop, voluminous 80s hairstyle, 35mm flash photography, Kodachrome",
        "Cyberpunk Neon" to "Vibrant cyberpunk neon lights, cyan and magenta lighting, high contrast, futuristic city background",
        "Anime Ghibli" to "Studio ghibli anime illustration style, soft watercolor textures, rich whimsical colors",
        "35mm Vintage" to "35mm retro film photography, vintage color grading, soft vignette, nostalgic film grain",
        "3D Pixar" to "3D digital character render, Pixar style, cute styled features, smooth clay shader",
        "Dark Noir" to "Moody cinematic dark noir style, high contrast shadows, atmospheric fog, dramatic key light",
        "Oil Painting" to "Impressionist oil painting masterpiece, rich dynamic canvas paint strokes, textured surface"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
    ) {
        // 1. BEST QUALITY MASTER BANNER
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.5.dp, NeonAmber)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = NeonAmber.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, NeonAmber),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                                }
                            }
                            Column {
                                Text(
                                    text = "💎 ALWAYS BEST QUALITY ENGINE",
                                    color = NeonAmber,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Gemini 3.1 Preview • 4K UHD • Micro-Contrast Sharpening",
                                    color = CyberTextSecondary,
                                    fontSize = 9.5.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NeonAmber.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonAmber)
                        ) {
                            Text(
                                text = selectedQualityMode.badge,
                                color = NeonAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quality Mode Selector Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioQualityMode.values().forEach { qMode ->
                            val isSelected = selectedQualityMode == qMode
                            Surface(
                                onClick = { viewModel.setQualityMode(qMode) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) NeonAmber.copy(alpha = 0.25f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (isSelected) NeonAmber else CyberCardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = qMode.displayName,
                                        color = if (isSelected) NeonAmber else CyberTextSecondary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. IMAGE STUDIO CAPABILITY MODE TABS
        item {
            Text(
                text = "⚡ SELECT STUDIO CAPABILITY:",
                color = CyberTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ImageStudioMode.values().toList()) { mode ->
                    val isSelected = selectedMode == mode
                    Surface(
                        onClick = { viewModel.setImageStudioMode(mode) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberDarkSurface,
                        border = BorderStroke(1.2.dp, if (isSelected) NeonPurple else CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (mode) {
                                    ImageStudioMode.CHANGE_CLOTHES -> "👔"
                                    ImageStudioMode.CHANGE_BACKGROUND -> "🌄"
                                    ImageStudioMode.VIRTUAL_TRY_ON -> "👗"
                                    ImageStudioMode.QUANTUM_CREATE -> "✨"
                                    ImageStudioMode.PRO_CANVAS -> "🎛️"
                                },
                                fontSize = 13.sp
                            )
                            Column {
                                Text(
                                    text = mode.title,
                                    color = if (isSelected) NeonPurple else CyberTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mode.badge,
                                    color = if (isSelected) NeonCyan else CyberTextMuted,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. WORKSPACE BASED ON SELECTED CAPABILITY
        when (selectedMode) {
            // ==========================================
            // CAPABILITY 1: CHANGE CLOTHES
            // ==========================================
            ImageStudioMode.CHANGE_CLOTHES -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.5.dp, NeonPurple)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("👔 CHANGE CLOTHES", color = NeonPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Surface(color = NeonPurple.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text("WARDROBE SWAP", color = NeonPurple, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (stagedPersonBitmap != null) {
                                    Text(
                                        text = "Clear",
                                        color = NeonCoral,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { viewModel.clearStagedImage() }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Person Image Staging Box
                            if (stagedPersonBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Image(
                                        bitmap = stagedPersonBitmap.asImageBitmap(),
                                        contentDescription = "Person photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        color = CyberBlack.copy(alpha = 0.8f),
                                        border = BorderStroke(1.dp, NeonPurple)
                                    ) {
                                        Text("👤 Person Detected", color = NeonPurple, fontSize = 9.5.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { personGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, CyberCardBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Swap Person Photo", color = CyberTextSecondary, fontSize = 10.sp)
                                    }
                                    Button(
                                        onClick = { personCameraLauncher.launch(null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, CyberCardBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Snap Camera", color = CyberTextSecondary, fontSize = 10.sp)
                                    }
                                }
                            } else {
                                // Upload prompt box
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, NeonPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            personGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                    color = CyberCardSurface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Step 1: Upload Photo of Person", color = NeonPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Select any photo with a visible person or outfit", color = CyberTextSecondary, fontSize = 10.sp)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = NeonPurple.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, NeonPurple)
                                            ) {
                                                Text("📁 Choose from Gallery", color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = NeonCyan.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, NeonCyan),
                                                modifier = Modifier.clickable { personCameraLauncher.launch(null) }
                                            ) {
                                                Text("📸 Camera", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Wardrobe Presets
                            Text("✨ One-Tap Wardrobe Presets:", color = CyberTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(clothingPresets) { preset ->
                                    Surface(
                                        onClick = { promptInput = preset.prompt },
                                        shape = RoundedCornerShape(8.dp),
                                        color = CyberCardSurface,
                                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(preset.emoji, fontSize = 14.sp)
                                            Column {
                                                Text(preset.title, color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Text(preset.description, color = CyberTextMuted, fontSize = 8.5.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Custom Clothing Prompt Input
                            OutlinedTextField(
                                value = promptInput,
                                onValueChange = { promptInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp),
                                placeholder = {
                                    Text(
                                        "Describe new clothes (e.g. red satin evening dress, luxury Italian velvet blazer, cyberpunk techwear jacket, traditional silk kimono)...",
                                        color = CyberTextMuted,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = CyberCardBorder,
                                    focusedContainerColor = CyberCardSurface,
                                    unfocusedContainerColor = CyberCardSurface
                                )
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Change Clothes CTA
                            Button(
                                onClick = {
                                    viewModel.changeClothes(
                                        prompt = promptInput.ifBlank { "tailored luxury designer outfit with photorealistic fabric texture and studio lighting" },
                                        aspectRatio = selectedAspectRatio
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                enabled = !isGenerating && stagedImageBase64 != null
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isGenerating) {
                                        CircularProgressIndicator(color = CyberBlack, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberBlack)
                                    }
                                    Text("👗 CHANGE CLOTHES (BEST QUALITY)", color = CyberBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // CAPABILITY 2: CHANGE BACKGROUND
            // ==========================================
            ImageStudioMode.CHANGE_BACKGROUND -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.5.dp, NeonCyan)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("🌄 CHANGE BACKGROUND", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Surface(color = NeonCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text("SCENERY SWAP", color = NeonCyan, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (stagedPersonBitmap != null) {
                                    Text(
                                        text = "Clear",
                                        color = NeonCoral,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { viewModel.clearStagedImage() }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Subject Image Staging Box
                            if (stagedPersonBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Image(
                                        bitmap = stagedPersonBitmap.asImageBitmap(),
                                        contentDescription = "Subject photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        color = CyberBlack.copy(alpha = 0.8f),
                                        border = BorderStroke(1.dp, NeonCyan)
                                    ) {
                                        Text("🎯 Foreground Subject Protected", color = NeonCyan, fontSize = 9.5.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { personGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, CyberCardBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Swap Subject Photo", color = CyberTextSecondary, fontSize = 10.sp)
                                    }
                                    Button(
                                        onClick = { personCameraLauncher.launch(null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, CyberCardBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Snap Camera", color = CyberTextSecondary, fontSize = 10.sp)
                                    }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            personGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                    color = CyberCardSurface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Step 1: Upload Subject Photo", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("AI will isolate subject and swap surrounding scenery", color = CyberTextSecondary, fontSize = 10.sp)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = NeonCyan.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, NeonCyan)
                                        ) {
                                            Text("📁 Choose from Gallery", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Background Scene Presets
                            Text("🏙️ Popular Scenery Presets:", color = CyberTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(backgroundPresets) { preset ->
                                    Surface(
                                        onClick = {
                                            promptInput = preset.prompt
                                            viewModel.clearCustomBackgroundImage()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = CyberCardSurface,
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(preset.emoji, fontSize = 14.sp)
                                            Column {
                                                Text(preset.title, color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Text(preset.description, color = CyberTextMuted, fontSize = 8.5.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Custom Background Upload Slot (Optional)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🖼️ Or Upload Custom Background Photo:", color = CyberTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                if (stagedCustomBgBitmap != null) {
                                    Text("Clear BG", color = NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { viewModel.clearCustomBackgroundImage() })
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            if (stagedCustomBgBitmap != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyberCardSurface)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        bitmap = stagedCustomBgBitmap.asImageBitmap(),
                                        contentDescription = "Custom Background",
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Custom Background Loaded", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("${stagedCustomBgBitmap.width}x${stagedCustomBgBitmap.height} • Ready to blend", color = CyberTextMuted, fontSize = 8.5.sp)
                                    }
                                    Button(
                                        onClick = { customBgGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Change", color = CyberTextPrimary, fontSize = 9.sp)
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = { customBgGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = CyberCardSurface,
                                    border = BorderStroke(1.dp, CyberCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pick Background Image from Gallery (Optional)", color = NeonCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Custom Background Prompt Textfield
                            OutlinedTextField(
                                value = promptInput,
                                onValueChange = { promptInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp),
                                placeholder = {
                                    Text(
                                        "Describe new scenery (e.g. Paris sunset terrace, cyberpunk Tokyo street, luxury penthouse, tropical beach, futuristic spaceship bridge)...",
                                        color = CyberTextMuted,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = CyberCardBorder,
                                    focusedContainerColor = CyberCardSurface,
                                    unfocusedContainerColor = CyberCardSurface
                                )
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Change Background CTA
                            Button(
                                onClick = {
                                    viewModel.changeBackground(
                                        prompt = promptInput.ifBlank { "luxury modern architectural studio with soft rim lighting" },
                                        aspectRatio = selectedAspectRatio
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                enabled = !isGenerating && stagedImageBase64 != null
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isGenerating) {
                                        CircularProgressIndicator(color = CyberBlack, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberBlack)
                                    }
                                    Text("🌄 REPLACE BACKGROUND (BEST QUALITY)", color = CyberBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // CAPABILITY 3: WEAR GIVEN CLOTHES (VIRTUAL TRY-ON)
            // ==========================================
            ImageStudioMode.VIRTUAL_TRY_ON -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.5.dp, NeonEmerald)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("👗 VIRTUAL TRY-ON", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Surface(color = NeonEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text("2-IMAGE TRANSFER", color = NeonEmerald, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text("Dual Image Match", color = CyberTextMuted, fontSize = 9.sp)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Dual Image Matcher Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // SLOT 1: PERSON IMAGE
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, if (stagedPersonBitmap != null) NeonEmerald else CyberCardBorder, RoundedCornerShape(10.dp)),
                                    color = CyberCardSurface
                                ) {
                                    if (stagedPersonBitmap != null) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                bitmap = stagedPersonBitmap.asImageBitmap(),
                                                contentDescription = "Person",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp),
                                                color = CyberBlack.copy(alpha = 0.8f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text("1. The Person", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .clickable { personGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                                color = CyberBlack.copy(alpha = 0.85f)
                                            ) {
                                                Text("Swap Person", color = CyberTextPrimary, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(4.dp))
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { personGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                                .padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("1. Person Photo", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("Model or Portrait", color = CyberTextMuted, fontSize = 8.sp)
                                        }
                                    }
                                }

                                // SLOT 2: GARMENT IMAGE
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, if (stagedGarmentBitmap != null) NeonAmber else CyberCardBorder, RoundedCornerShape(10.dp)),
                                    color = CyberCardSurface
                                ) {
                                    if (stagedGarmentBitmap != null) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                bitmap = stagedGarmentBitmap.asImageBitmap(),
                                                contentDescription = "Garment",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp),
                                                color = CyberBlack.copy(alpha = 0.8f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text("2. The Clothes", color = NeonAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .clickable { garmentGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                                color = CyberBlack.copy(alpha = 0.85f)
                                            ) {
                                                Text("Swap Garment", color = CyberTextPrimary, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(4.dp))
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { garmentGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                                .padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("2. Garment Photo", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("Dress, Jacket, Suit", color = CyberTextMuted, fontSize = 8.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Quick Sample Garment Buttons
                            Text("⚡ Don't have a clothes photo? Try Sample Garments:", color = CyberTextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val sampleGarments = listOf(
                                    "Bespoke Italian Suit" to "tailored Italian navy blue wool blazer with peak lapels, white shirt",
                                    "Red Silk Evening Gown" to "couture scarlet red satin evening gown, elegant neckline and flowing drape",
                                    "Biker Leather Jacket" to "distressed black leather motorcycle jacket with metallic zippers",
                                    "Neon Cyber Techwear" to "futuristic cyberpunk hoodie with glowing neon accents and tech buckles"
                                )
                                items(sampleGarments) { sample ->
                                    Surface(
                                        onClick = {
                                            tryOnFitNotes = sample.first
                                            promptInput = sample.second
                                            // Synthesize a quick garment proxy
                                            val proxy = GeminiImageService.generateProceduralGarment(sample.second, 512, 512)
                                            val base64 = GeminiImageService.bitmapToBase64(proxy, Bitmap.CompressFormat.PNG, 95)
                                            viewModel.stageGarmentImage(base64)
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = CyberCardSurface,
                                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = sample.first,
                                            color = NeonEmerald,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Fit & Drape Notes TextField
                            OutlinedTextField(
                                value = tryOnFitNotes,
                                onValueChange = { tryOnFitNotes = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp),
                                placeholder = {
                                    Text("Fit notes (e.g. slim fit, tucked in, oversized streetwear, formal styling)...", color = CyberTextMuted, fontSize = 11.sp)
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonEmerald,
                                    unfocusedBorderColor = CyberCardBorder,
                                    focusedContainerColor = CyberCardSurface,
                                    unfocusedContainerColor = CyberCardSurface
                                )
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Virtual Try-On CTA Button
                            Button(
                                onClick = {
                                    viewModel.wearGivenClothes(
                                        fitNotes = tryOnFitNotes.ifBlank { promptInput.ifBlank { "Photorealistic tailored fit garment transfer" } },
                                        aspectRatio = selectedAspectRatio
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                enabled = !isGenerating && stagedImageBase64 != null && stagedGarmentBase64 != null
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isGenerating) {
                                        CircularProgressIndicator(color = CyberBlack, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberBlack)
                                    }
                                    Text("✨ WEAR GIVEN CLOTHES TO PERSON (TRY-ON)", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // CAPABILITY 4: QUANTUM CREATE (TEXT TO IMAGE)
            // ==========================================
            ImageStudioMode.QUANTUM_CREATE -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.5.dp, NeonPurple)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✨ TEXT-TO-IMAGE GENERATION", color = NeonPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Surface(color = NeonPurple.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                    Text("BEST QUALITY 4K", color = NeonPurple, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = promptInput,
                                onValueChange = { promptInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                placeholder = {
                                    Text(
                                        "Describe image to synthesize in best quality (e.g. futuristic cyberpunk cyborg with neon tattoos in Tokyo, 8k uhd photorealistic studio lighting)...",
                                        color = CyberTextMuted,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = CyberCardBorder,
                                    focusedContainerColor = CyberCardSurface,
                                    unfocusedContainerColor = CyberCardSurface
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text("🎨 Style Presets (Appends to Prompt):", color = CyberTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(textToImagePresets) { style ->
                                    Surface(
                                        onClick = {
                                            promptInput = if (promptInput.isBlank()) style.second else "$promptInput, styled in ${style.first} (${style.second})"
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = CyberCardSurface,
                                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = style.first,
                                            color = NeonPurple,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Aspect Ratio Selector
                            Text("Aspect Ratio:", color = CyberTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("1:1", "16:9", "9:16", "4:3").forEach { ar ->
                                    Surface(
                                        onClick = { selectedAspectRatio = ar },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selectedAspectRatio == ar) NeonPurple.copy(alpha = 0.25f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (selectedAspectRatio == ar) NeonPurple else CyberCardBorder)
                                    ) {
                                        Text(
                                            text = ar,
                                            color = if (selectedAspectRatio == ar) NeonPurple else CyberTextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    viewModel.generateImage(
                                        prompt = promptInput.ifBlank { "Futuristic cyberpunk portrait, vibrant details, 8k cinematic resolution, studio backlighting" },
                                        aspectRatio = selectedAspectRatio,
                                        isHighQuality = true
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                enabled = !isGenerating && promptInput.isNotBlank()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isGenerating) {
                                        CircularProgressIndicator(color = CyberBlack, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberBlack)
                                    }
                                    Text("SYNTHESIZE NEW ARTWORK (BEST QUALITY)", color = CyberBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // CAPABILITY 5: PRO CANVAS RETOUCH
            // ==========================================
            ImageStudioMode.PRO_CANVAS -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                                Text("🎛️ PRO CANVAS ADJUSTMENTS (LOCAL)", color = NeonPurple, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text("Brightness: ${brightness.toInt()}%", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -100f..100f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Text("Contrast: ${String.format("%.1fx", contrast)}", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..2.0f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Text("Saturation: ${String.format("%.1fx", saturation)}", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0.0f..2.5f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Text("Warmth / Tint: ${warmth.toInt()}%", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = warmth, onValueChange = { warmth = it }, valueRange = -100f..100f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Text("Vignette: ${(vignette * 100).toInt()}%", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = vignette, onValueChange = { vignette = it }, valueRange = 0.0f..1.0f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Text("Cyber Glow: ${(cyberGlow * 100).toInt()}%", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = cyberGlow, onValueChange = { cyberGlow = it }, valueRange = 0.0f..1.0f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Text("Film Grain: ${(filmGrain * 100).toInt()}%", color = CyberTextPrimary, fontSize = 10.5.sp)
                            Slider(value = filmGrain, onValueChange = { filmGrain = it }, valueRange = 0.0f..1.0f, colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple))

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    viewModel.applyProAdjustmentsToStagedImage(
                                        context = context,
                                        brightness = brightness,
                                        contrast = contrast,
                                        saturation = saturation,
                                        warmth = warmth,
                                        vignette = vignette,
                                        cyberGlow = cyberGlow,
                                        filmGrain = filmGrain
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple.copy(alpha = 0.25f)),
                                border = BorderStroke(1.2.dp, NeonPurple),
                                shape = RoundedCornerShape(8.dp),
                                enabled = stagedImageBase64 != null
                            ) {
                                Text("Apply Local Adjustments & Re-render Canvas", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 4. CREATIVE GALLERY & RECENT ARTWORKS
        if (savedArtworks.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎨 STUDIO CREATIONS (${savedArtworks.size})",
                                color = NeonPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text("Best Quality Archive", color = CyberTextMuted, fontSize = 9.sp)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(savedArtworks.take(10)) { artwork ->
                                val bmp = remember(artwork.base64Data) {
                                    GeminiImageService.base64ToBitmap(artwork.base64Data)
                                }
                                Surface(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp)),
                                    color = CyberCardSurface
                                ) {
                                    Column {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(110.dp),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = artwork.mode,
                                                color = NeonCyan,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = artwork.prompt,
                                                color = CyberTextPrimary,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Re-stage",
                                                    color = NeonPurple,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.clickable {
                                                        viewModel.stageImageForEdit(artwork.base64Data)
                                                    }
                                                )
                                                Text(
                                                    text = "Save",
                                                    color = NeonAmber,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.clickable {
                                                        viewModel.saveImageToGallery(context, artwork.base64Data, "INSHAKE_${artwork.mode}_${System.currentTimeMillis()}")
                                                    }
                                                )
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
    }
}

/**
 * 📁 Creative Vault Tab: View & Replay All Created Videos, Music, Code Projects & AI Images
 */
@Composable
private fun CreativeVaultTab(
    savedVideos: List<VeoVideoProject>,
    savedMusic: List<LyriaMusicTrack>,
    savedCodeProjects: List<GeneratedProjectArchitecture> = emptyList(),
    savedArtworks: List<GeneratedArtwork> = emptyList(),
    viewModel: InshakeViewModel,
    onSelectVideo: (VeoVideoProject) -> Unit,
    onSelectMusic: (LyriaMusicTrack) -> Unit,
    onSelectCodeProject: (GeneratedProjectArchitecture) -> Unit = {},
    onSelectArtwork: (GeneratedArtwork) -> Unit = {}
) {
    var vaultFilter by remember { mutableIntStateOf(0) } // 0: All, 1: Videos, 2: Music, 3: Code Projects, 4: Images

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "All Vault (${savedVideos.size + savedMusic.size + savedCodeProjects.size + savedArtworks.size})",
                    "🎬 Veo Videos (${savedVideos.size})",
                    "🎵 Lyria Music (${savedMusic.size})",
                    "💻 Code Projects (${savedCodeProjects.size})",
                    "🎨 AI Images (${savedArtworks.size})"
                ).forEachIndexed { idx, label ->
                    Surface(
                        onClick = { vaultFilter = idx },
                        shape = RoundedCornerShape(8.dp),
                        color = if (vaultFilter == idx) NeonAmber.copy(alpha = 0.25f) else CyberDarkSurface,
                        border = BorderStroke(1.dp, if (vaultFilter == idx) NeonAmber else CyberCardBorder)
                    ) {
                        Text(
                            text = label,
                            color = if (vaultFilter == idx) NeonAmber else CyberTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (savedVideos.isEmpty() && savedMusic.isEmpty() && savedCodeProjects.isEmpty() && savedArtworks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(42.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Creative Vault is Empty", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Generated Veo 3 videos, Lyria soundtracks, Imagen 3 artworks, and AI Coder projects will appear here for instant loading and management.",
                            color = CyberTextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Render Code Projects
        if (vaultFilter == 0 || vaultFilter == 3) {
            items(savedCodeProjects) { project ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCodeProject(project) },
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = NeonCyan.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(project.projectType.emoji, fontSize = 22.sp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(project.projectName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("💻 ${project.projectType.displayName} • ${project.files.size} Files", color = NeonCyan, fontSize = 10.sp)
                            Text(project.tagline, color = CyberTextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        IconButton(onClick = { onSelectCodeProject(project) }) {
                            Icon(Icons.Default.Code, contentDescription = "Open Project", tint = NeonCyan)
                        }

                        IconButton(
                            onClick = { viewModel.deleteGeneratedCodeProject(project) },
                            modifier = Modifier.testTag("delete_code_project_${project.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = NeonCoral)
                        }
                    }
                }
            }
        }

        // Render Videos
        if (vaultFilter == 0 || vaultFilter == 1) {
            items(savedVideos) { video ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectVideo(video) },
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val firstFrame = video.framesBase64.firstOrNull()?.let { GeminiImageService.base64ToBitmap(it) }
                        if (firstFrame != null) {
                            Image(
                                bitmap = firstFrame.asImageBitmap(),
                                contentDescription = "Thumb",
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(60.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = CyberCardSurface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Videocam, contentDescription = null, tint = NeonCyan)
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("🎬 ${video.type.name} • ${video.durationSec}s • ${video.aspectRatio}", color = NeonCyan, fontSize = 10.sp)
                            Text(video.prompt, color = CyberTextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        IconButton(onClick = { onSelectVideo(video) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = NeonCyan)
                        }

                        IconButton(
                            onClick = { viewModel.deleteVideoProject(video) },
                            modifier = Modifier.testTag("delete_video_${video.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Video", tint = NeonCoral)
                        }
                    }
                }
            }
        }

        // Render Music Tracks
        if (vaultFilter == 0 || vaultFilter == 2) {
            items(savedMusic) { track ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMusic(track) },
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = NeonEmerald.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonEmerald)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.mood.emoji} ${track.genre.displayName} • ${track.bpm} BPM • ${track.durationSec}s", color = NeonEmerald, fontSize = 10.sp)
                            Text(track.prompt, color = CyberTextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        IconButton(onClick = { onSelectMusic(track) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = NeonEmerald)
                        }

                        IconButton(
                            onClick = { viewModel.deleteMusicTrack(track) },
                            modifier = Modifier.testTag("delete_music_${track.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Track", tint = NeonCoral)
                        }
                    }
                }
            }
        }

        // Render AI Images / Artworks
        if (vaultFilter == 0 || vaultFilter == 4) {
            items(savedArtworks) { art ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectArtwork(art) },
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val bitmap = GeminiImageService.base64ToBitmap(art.base64Data)
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Artwork Thumbnail",
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(60.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = CyberCardSurface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = NeonPurple)
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = art.title.ifBlank { "AI Artwork" },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "🎨 Image • ${art.aspectRatio} ${if (art.isHighQuality) "• Pro HQ" else ""}",
                                color = NeonPurple,
                                fontSize = 10.sp
                            )
                            Text(
                                text = art.prompt,
                                color = CyberTextSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = { onSelectArtwork(art) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Image", tint = NeonPurple)
                        }

                        IconButton(
                            onClick = { viewModel.deleteArtwork(art) },
                            modifier = Modifier.testTag("delete_artwork_${art.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Image", tint = NeonCoral)
                        }
                    }
                }
            }
        }
    }
}
