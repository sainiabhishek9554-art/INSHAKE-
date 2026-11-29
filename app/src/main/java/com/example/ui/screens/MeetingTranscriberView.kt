package com.example.ui.screens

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
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CountryTravelPreset
import com.example.data.model.MeetingSummary
import com.example.data.model.MeetingTranscriptItem
import com.example.data.model.TravelPhraseItem
import com.example.data.model.UniversalLanguage
import com.example.data.repository.UniversalTranscriberRepository
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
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

@Composable
fun MeetingTranscriberView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedMeetingTab.collectAsState()
    val foreignLanguage by viewModel.foreignLanguage.collectAsState()
    val userLanguage by viewModel.userLanguage.collectAsState()
    val isAutoSpeak by viewModel.isAutoSpeakTranslation.collectAsState()
    val isOfflineForced by viewModel.isOfflineTranslationForced.collectAsState()
    val downloadedModels by viewModel.downloadedOfflineModels.collectAsState()
    val isListeningForeign by viewModel.isLiveListeningForeign.collectAsState()
    val isListeningUser by viewModel.isLiveListeningUser.collectAsState()
    val isTranslating by viewModel.isTranslatingWithGemini.collectAsState()
    val isTranscribingMeeting by viewModel.isTranscribingMeeting.collectAsState()
    val transcripts by viewModel.meetingTranscripts.collectAsState()
    val summary by viewModel.meetingSummary.collectAsState()
    val detectedBanner by viewModel.detectedLanguageBanner.collectAsState()

    var showLanguageDialogForForeign by remember { mutableStateOf(false) }
    var showLanguageDialogForUser by remember { mutableStateOf(false) }
    var manualInputText by remember { mutableStateOf("") }
    var selectedPhraseCategory by remember { mutableStateOf("All") }

    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()

    LaunchedEffect(transcripts.size) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // ==========================================
        // 1. TOP HEADER & NAVIGATION TABS
        // ==========================================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Translate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text(
                                text = "UNIVERSAL NEURAL INTERPRETER",
                                color = NeonCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Worldwide Multilingual Diarization & Speech Matrix",
                                color = CyberTextMuted,
                                fontSize = 9.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Offline Force Toggle (Air-Travel Mode)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.toggleForceOfflineTranslation() }
                                .testTag("toggle_offline_mode_button"),
                            color = if (isOfflineForced) NeonAmber.copy(alpha = 0.25f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isOfflineForced) NeonAmber else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isOfflineForced) "⚡ OFFLINE" else "🌐 HYBRID",
                                    color = if (isOfflineForced) NeonAmber else CyberTextMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Auto TTS Playback Toggle
                        IconButton(
                            onClick = { viewModel.toggleAutoSpeakTranslation() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isAutoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "Auto Speak",
                                tint = if (isAutoSpeak) NeonEmerald else CyberTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        NeonBadge(if (isOfflineForced) "ML KIT ON-DEVICE" else "GEMINI 3.5", color = if (isOfflineForced) NeonAmber else NeonCyan)
                    }
                }

                // 4-MODE NAVIGATION TABS
                val tabs = listOf(
                    "🌐 Live Interpreter",
                    "🎙️ Meeting Diarizer",
                    "🧠 AI Summary",
                    "🧳 Phrasebook"
                )

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = NeonCyan,
                    edgePadding = 0.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = NeonCyan,
                            height = 2.dp
                        )
                    },
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { viewModel.setSelectedMeetingTab(index) },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTab == index) NeonCyan else CyberTextSecondary
                                )
                            },
                            modifier = Modifier.testTag("meeting_tab_$index")
                        )
                    }
                }
            }
        }

        // ==========================================
        // 2. UNIVERSAL LANGUAGE PAIR SELECTION BAR
        // ==========================================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberCardSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Foreign Speaker Language Selector Button
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showLanguageDialogForForeign = true }
                            .testTag("select_foreign_lang_button"),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = foreignLanguage.flag, fontSize = 16.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FOREIGN / TARGET",
                                    color = NeonPurple,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = foreignLanguage.name,
                                    color = CyberTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Swap Languages Button (⇄)
                    IconButton(
                        onClick = { viewModel.swapInterpreterLanguages() },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("swap_languages_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Swap Languages",
                            tint = NeonAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // User Language Selector Button
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showLanguageDialogForUser = true }
                            .testTag("select_user_lang_button"),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = userLanguage.flag, fontSize = 16.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MY VOICE / SOURCE",
                                    color = NeonCyan,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = userLanguage.name,
                                    color = CyberTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Quick Country Travel Presets Carousel
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(UniversalTranscriberRepository.travelPresets) { preset ->
                        val isSelected = foreignLanguage.name.contains(preset.primaryLanguage, ignoreCase = true) ||
                                foreignLanguage.country.contains(preset.countryName, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.applyTravelPreset(preset) },
                            color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(preset.flag, fontSize = 12.sp)
                                Text(
                                    text = preset.countryName.substringBefore(" ("),
                                    color = if (isSelected) NeonPurple else CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 3. ACTIVE TAB CONTENT
        // ==========================================
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> LiveTwoWayInterpreterTab(
                    viewModel = viewModel,
                    foreignLanguage = foreignLanguage,
                    userLanguage = userLanguage,
                    isListeningForeign = isListeningForeign,
                    isListeningUser = isListeningUser,
                    isTranslating = isTranslating,
                    transcripts = transcripts
                )
                1 -> ConferenceMeetingDiarizerTab(
                    viewModel = viewModel,
                    isTranscribing = isTranscribingMeeting,
                    transcripts = transcripts,
                    listState = listState,
                    foreignLanguage = foreignLanguage,
                    userLanguage = userLanguage
                )
                2 -> AiSummaryTab(
                    viewModel = viewModel,
                    summary = summary,
                    isTranslating = isTranslating,
                    transcriptCount = transcripts.size
                )
                3 -> TravelPhrasebookTab(
                    viewModel = viewModel,
                    foreignLanguage = foreignLanguage,
                    selectedCategory = selectedPhraseCategory,
                    onSelectCategory = { selectedPhraseCategory = it }
                )
            }
        }
    }

    // ==========================================
    // 4. SEARCHABLE LANGUAGE PICKER MODAL
    // ==========================================
    if (showLanguageDialogForForeign) {
        UniversalLanguagePickerDialog(
            title = "Select Foreign / Target Country Language",
            currentLanguage = foreignLanguage,
            viewModel = viewModel,
            onSelect = {
                viewModel.setForeignLanguage(it)
                showLanguageDialogForForeign = false
            },
            onDismiss = { showLanguageDialogForForeign = false }
        )
    }

    if (showLanguageDialogForUser) {
        UniversalLanguagePickerDialog(
            title = "Select Your Native Spoken Language",
            currentLanguage = userLanguage,
            viewModel = viewModel,
            onSelect = {
                viewModel.setUserLanguage(it)
                showLanguageDialogForUser = false
            },
            onDismiss = { showLanguageDialogForUser = false }
        )
    }
}

/**
 * =========================================================================
 * TAB 1: 🌐 LIVE 2-WAY INTERPRETER (Face-to-Face Travel Mode)
 * =========================================================================
 */
@Composable
private fun LiveTwoWayInterpreterTab(
    viewModel: InshakeViewModel,
    foreignLanguage: UniversalLanguage,
    userLanguage: UniversalLanguage,
    isListeningForeign: Boolean,
    isListeningUser: Boolean,
    isTranslating: Boolean,
    transcripts: List<MeetingTranscriptItem>
) {
    var quickTextInput by remember { mutableStateOf("") }
    val lastForeignTurn = transcripts.findLast { it.isForeignSpeaker }
    val lastUserTurn = transcripts.findLast { !it.isForeignSpeaker }

    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // TOP HALF: FOREIGN SPEAKER CARD (e.g. Japanese Local)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
            border = BorderStroke(1.5.dp, if (isListeningForeign) NeonPurple else CyberCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Foreign Card Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(foreignLanguage.flag, fontSize = 18.sp)
                        Text(
                            text = "FOREIGN SPEAKER (${foreignLanguage.name.uppercase()})",
                            color = NeonPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (isListeningForeign) {
                        NeonBadge("LISTENING...", color = NeonPurple)
                    } else if (isTranslating) {
                        NeonBadge("TRANSLATING...", color = NeonAmber)
                    }
                }

                // Captured Speech & Translation
                if (lastForeignTurn != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        // Original Spoken
                        Text(
                            text = lastForeignTurn.originalText,
                            color = CyberTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Romaji / Phonetics
                        if (lastForeignTurn.phoneticRomanization.isNotBlank()) {
                            Text(
                                text = "🔤 Phonetics: ${lastForeignTurn.phoneticRomanization}",
                                color = NeonAmber,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Translated to User Language
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("↳ Translated:", color = NeonEmerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = lastForeignTurn.translatedText,
                                color = NeonEmerald,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tap button below to record the local person speaking ${foreignLanguage.name}.\nWill instantly translate into ${userLanguage.name} with phonetics.",
                            color = CyberTextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Quick Foreign Test Phrases
                val foreignQuickPhrases = when {
                    foreignLanguage.name.contains("Japan", ignoreCase = true) -> listOf("こんにちは (Hello)", "駅はどこですか？", "おすすめは何ですか？", "いくらですか？")
                    foreignLanguage.name.contains("French", ignoreCase = true) -> listOf("Bonjour !", "Où est la gare ?", "L'addition s'il vous plaît", "Merci")
                    foreignLanguage.name.contains("German", ignoreCase = true) -> listOf("Guten Tag !", "Wo ist der Bahnhof?", "Wie viel kostet das?", "Danke")
                    foreignLanguage.name.contains("Spanish", ignoreCase = true) -> listOf("¡Hola! ¿Qué tal?", "¿Dónde está la estación?", "¿Cuánto cuesta?", "Gracias")
                    foreignLanguage.name.contains("Hindi", ignoreCase = true) -> listOf("नमस्ते जी!", "स्टेशन कहाँ है?", "यह कितने का है?", "धन्यवाद")
                    else -> listOf(foreignLanguage.sampleGreeting, "Where is the station?", "How much is this?", "Thank you")
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(foreignQuickPhrases) { phrase ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    val cleanText = phrase.substringBefore(" (")
                                    viewModel.processSpeechTurn(
                                        speakerRole = "Foreign Speaker (${foreignLanguage.flag} ${foreignLanguage.name})",
                                        text = cleanText,
                                        isForeignSpeaker = true
                                    )
                                },
                            color = CyberBlack,
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = phrase,
                                color = NeonPurple,
                                fontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Foreign Card Action / Mic Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lastForeignTurn != null) {
                        IconButton(
                            onClick = { viewModel.voiceManager.speak(lastForeignTurn.originalText, foreignLanguage.localeTag) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Listen Original", tint = NeonPurple, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.size(36.dp))
                    }

                    Button(
                        onClick = { viewModel.startListeningForeignSpeaker() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListeningForeign) NeonCoral else NeonPurple
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .scale(if (isListeningForeign) pulseScale else 1f)
                            .testTag("listen_foreign_mic_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isListeningForeign) Icons.Default.MicOff else Icons.Default.Hearing,
                            contentDescription = null,
                            tint = CyberBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isListeningForeign) "STOP RECORDING" else "LISTEN TO FOREIGN SPEAKER",
                            color = CyberBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (lastForeignTurn != null) {
                        IconButton(
                            onClick = { viewModel.voiceManager.speak(lastForeignTurn.translatedText, userLanguage.localeTag) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen Translation", tint = NeonEmerald, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.size(36.dp))
                    }
                }
            }
        }

        // BOTTOM HALF: MY VOICE CARD (e.g. English / Hindi Speaker)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
            border = BorderStroke(1.5.dp, if (isListeningUser) NeonCyan else CyberCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // User Card Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(userLanguage.flag, fontSize = 18.sp)
                        Text(
                            text = "MY VOICE (${userLanguage.name.uppercase()})",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (isListeningUser) {
                        NeonBadge("LISTENING...", color = NeonCyan)
                    }
                }

                // Captured User Speech & Translation
                if (lastUserTurn != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        // Original Spoken
                        Text(
                            text = lastUserTurn.originalText,
                            color = CyberTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Translated to Foreign Language
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("↳ (${foreignLanguage.name}):", color = NeonPurple, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = lastUserTurn.translatedText,
                                color = NeonPurple,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Romaji / Phonetics
                        if (lastUserTurn.phoneticRomanization.isNotBlank()) {
                            Text(
                                text = "🔤 Romaji: ${lastUserTurn.phoneticRomanization}",
                                color = NeonAmber,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tap button below to speak in your language (${userLanguage.name}).\nWill translate and speak aloud in ${foreignLanguage.name}.",
                            color = CyberTextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Quick User Test Phrases
                val userQuickPhrases = listOf(
                    "Where is the nearest train station?",
                    "How much does this cost?",
                    "Can I please get the menu and water?",
                    "I am allergic to peanuts and seafood",
                    "Please take me to this hotel address"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(userQuickPhrases) { phrase ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.processSpeechTurn(
                                        speakerRole = "My Voice (${userLanguage.flag} ${userLanguage.name})",
                                        text = phrase,
                                        isForeignSpeaker = false
                                    )
                                },
                            color = CyberBlack,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = phrase,
                                color = NeonCyan,
                                fontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // User Card Action / Mic Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lastUserTurn != null) {
                        IconButton(
                            onClick = { viewModel.voiceManager.speak(lastUserTurn.originalText, userLanguage.localeTag) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Listen Original", tint = NeonCyan, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.size(36.dp))
                    }

                    Button(
                        onClick = { viewModel.startListeningUserSpeaker() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListeningUser) NeonCoral else NeonCyan
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .scale(if (isListeningUser) pulseScale else 1f)
                            .testTag("speak_user_mic_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isListeningUser) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = null,
                            tint = CyberBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isListeningUser) "STOP RECORDING" else "SPEAK MY LANGUAGE",
                            color = CyberBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (lastUserTurn != null) {
                        IconButton(
                            onClick = { viewModel.voiceManager.speak(lastUserTurn.translatedText, foreignLanguage.localeTag) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen Foreign Audio", tint = NeonPurple, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.size(36.dp))
                    }
                }
            }
        }

        // QUICK TEXT INPUT BAR (Keyboard Fallback)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = quickTextInput,
                    onValueChange = { quickTextInput = it },
                    placeholder = { Text("Type sentence to translate into ${foreignLanguage.name}...", color = CyberTextMuted, fontSize = 11.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("interpreter_quick_text_input"),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedContainerColor = CyberBlack,
                        unfocusedContainerColor = CyberBlack,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    )
                )

                Button(
                    onClick = {
                        if (quickTextInput.isNotBlank()) {
                            viewModel.processSpeechTurn(
                                speakerRole = "My Voice (${userLanguage.flag} ${userLanguage.name})",
                                text = quickTextInput.trim(),
                                isForeignSpeaker = false
                            )
                            quickTextInput = ""
                        }
                    },
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = CyberBlack, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * =========================================================================
 * TAB 2: 🎙️ CONFERENCE MEETING DIARIZER (Multi-Speaker Diarization Log)
 * =========================================================================
 */
@Composable
private fun ConferenceMeetingDiarizerTab(
    viewModel: InshakeViewModel,
    isTranscribing: Boolean,
    transcripts: List<MeetingTranscriptItem>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    foreignLanguage: UniversalLanguage,
    userLanguage: UniversalLanguage
) {
    var activeSpeakerRole by remember { mutableStateOf("Speaker A (${userLanguage.name})") }
    var turnTextInput by remember { mutableStateOf("") }
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Control Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "LIVE DIARIZATION LOG (${transcripts.size} TURNS)",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { viewModel.toggleMeetingTranscription() },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isTranscribing) NeonCoral else NeonEmerald),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isTranscribing) Icons.Default.MicOff else Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = CyberBlack,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isTranscribing) "ARMED • STOP" else "CONTINUOUS ARM",
                            color = CyberBlack,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    IconButton(
                        onClick = { viewModel.generateMeetingSummary() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Summary", tint = NeonAmber, modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = { viewModel.saveMeetingToVault() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Bookmark, contentDescription = "Save Vault", tint = NeonCyan, modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = { viewModel.clearMeetingTranscripts() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Clear", tint = NeonCoral, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Transcripts List
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            if (transcripts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No meeting dialogue captured yet.\nArm continuous listener or enter dialogue turn below.",
                        color = CyberTextMuted,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transcripts) { item ->
                        val isForeign = item.isForeignSpeaker || item.speakerRole.contains("Foreign", ignoreCase = true) || item.speakerRole.contains("B", ignoreCase = true)
                        val themeColor = if (isForeign) NeonPurple else NeonCyan

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, if (item.isPinned) NeonAmber else themeColor.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(themeColor)
                                        )
                                        Text(
                                            text = item.speakerName,
                                            color = themeColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = item.timestamp,
                                            color = CyberTextMuted,
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        IconButton(
                                            onClick = {
                                                val localeTag = if (isForeign) userLanguage.localeTag else foreignLanguage.localeTag
                                                viewModel.voiceManager.speak(item.translatedText, localeTag)
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Play Audio", tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString("${item.originalText}\n↳ ${item.translatedText}"))
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy", tint = CyberTextMuted, modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(
                                            onClick = { viewModel.togglePinTranscriptItem(item) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (item.isPinned) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "Pin",
                                                tint = if (item.isPinned) NeonAmber else CyberTextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                // Original Text
                                Text(
                                    text = item.originalText,
                                    color = CyberTextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                // Phonetics
                                if (item.phoneticRomanization.isNotBlank()) {
                                    Text(
                                        text = "🔤 ${item.phoneticRomanization}",
                                        color = NeonAmber,
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                // Translated Text
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("↳ (${item.targetLang}):", color = NeonEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text(item.translatedText, color = NeonEmerald, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Speaker Turn Input Bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { activeSpeakerRole = "Speaker A (${userLanguage.name})" },
                    color = if (activeSpeakerRole.contains("A")) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                    border = BorderStroke(1.dp, if (activeSpeakerRole.contains("A")) NeonCyan else CyberCardBorder)
                ) {
                    Text(
                        text = "🗣️ Speaker A (${userLanguage.name})",
                        color = if (activeSpeakerRole.contains("A")) NeonCyan else CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { activeSpeakerRole = "Speaker B (${foreignLanguage.name})" },
                    color = if (activeSpeakerRole.contains("B")) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface,
                    border = BorderStroke(1.dp, if (activeSpeakerRole.contains("B")) NeonPurple else CyberCardBorder)
                ) {
                    Text(
                        text = "👥 Speaker B (${foreignLanguage.name})",
                        color = if (activeSpeakerRole.contains("B")) NeonPurple else CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = turnTextInput,
                    onValueChange = { turnTextInput = it },
                    placeholder = { Text("Speak or enter $activeSpeakerRole dialogue...", color = CyberTextMuted, fontSize = 11.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("meeting_turn_input"),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (activeSpeakerRole.contains("A")) NeonCyan else NeonPurple,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedContainerColor = CyberCardSurface,
                        unfocusedContainerColor = CyberCardSurface,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    )
                )

                Button(
                    onClick = {
                        if (turnTextInput.isNotBlank()) {
                            val isForeign = activeSpeakerRole.contains("B")
                            viewModel.processSpeechTurn(activeSpeakerRole, turnTextInput.trim(), isForeign)
                            turnTextInput = ""
                        }
                    },
                    modifier = Modifier
                        .testTag("add_meeting_turn_button")
                        .height(44.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (activeSpeakerRole.contains("A")) NeonCyan else NeonPurple)
                ) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = CyberBlack, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * =========================================================================
 * TAB 3: 🧠 AI EXECUTIVE SUMMARY & MEETING MINUTES
 * =========================================================================
 */
@Composable
private fun AiSummaryTab(
    viewModel: InshakeViewModel,
    summary: MeetingSummary?,
    isTranslating: Boolean,
    transcriptCount: Int
) {
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Summary Action Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = "AI EXECUTIVE MEETING SUMMARY",
                        color = NeonAmber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = { viewModel.generateMeetingSummary() },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isTranslating) "ANALYZING..." else "RE-GENERATE",
                        color = CyberBlack,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        if (isTranslating) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = NeonAmber, modifier = Modifier.size(32.dp))
                    Text("Gemini 3.5 Flash is analyzing multilingual dialogue turns...", color = NeonAmber, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        } else if (summary != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Executive Synthesis Card
                item {
                    CyberCard(borderColor = NeonAmber) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("EXECUTIVE SYNTHESIS", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                NeonBadge(summary.sentimentTone, color = NeonEmerald)
                            }
                            Text(text = summary.executiveSummary, color = CyberTextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }

                // Key Decisions Card
                item {
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("KEY DECISIONS & AGREEMENTS", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            summary.keyDecisions.forEach { decision ->
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                    Text(decision, color = CyberTextSecondary, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                // Action Items Card
                item {
                    CyberCard(borderColor = NeonCoral) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ACTION ITEMS & TO-DOS", color = NeonCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            summary.actionItems.forEach { action ->
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("⚡", fontSize = 12.sp)
                                    Text(action, color = CyberTextSecondary, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                // Speaker Contributions & Metadata
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("PARTICIPATION & LINGUISTIC BREAKDOWN", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text(summary.speakerContributions, color = CyberTextMuted, fontSize = 10.5.sp)
                            if (summary.languagesDetected.isNotEmpty()) {
                                Text("Languages Active: ${summary.languagesDetected.joinToString(", ")}", color = NeonPurple, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Export & Save Options
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.saveMeetingToVault() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            Icon(imageVector = Icons.Default.Bookmark, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SAVE TO VAULT", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val fullText = buildString {
                                    appendLine("=== AI MEETING MINUTES ===")
                                    appendLine(summary.executiveSummary)
                                    appendLine("\nKey Decisions:")
                                    summary.keyDecisions.forEach { appendLine("• $it") }
                                    appendLine("\nAction Items:")
                                    summary.actionItems.forEach { appendLine("⚡ $it") }
                                }
                                clipboardManager.setText(AnnotatedString(fullText))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("COPY MINUTES", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "No summary generated yet.\nTap below to analyze all $transcriptCount transcript dialogue turns.",
                        color = CyberTextMuted,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { viewModel.generateMeetingSummary() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GENERATE AI SUMMARY", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * =========================================================================
 * TAB 4: 🧳 TRAVEL PHRASEBOOK & QUICK COMMUNICATOR
 * =========================================================================
 */
@Composable
private fun TravelPhrasebookTab(
    viewModel: InshakeViewModel,
    foreignLanguage: UniversalLanguage,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val categories = listOf("All", "Essentials", "Directions", "Dining", "Hotel", "Shopping", "Emergency", "Business")
    val allPhrases = UniversalTranscriberRepository.travelPhrases
    val filteredPhrases = if (selectedCategory == "All") allPhrases else allPhrases.filter { it.category == selectedCategory }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Category Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { cat ->
                val isSelected = selectedCategory == cat
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCategory(cat) },
                    color = if (isSelected) NeonCyan else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) CyberBlack else CyberTextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Phrase Cards List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filteredPhrases) { phrase ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.translateTravelPhrase(phrase) },
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(phrase.icon, fontSize = 18.sp)
                            Column {
                                Text(
                                    text = phrase.englishText,
                                    color = CyberTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Tap to translate to ${foreignLanguage.flag} ${foreignLanguage.name} & Speak",
                                    color = NeonCyan,
                                    fontSize = 9.5.sp
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Speak Phrase",
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * =========================================================================
 * UNIVERSAL SEARCHABLE COUNTRY & LANGUAGE PICKER DIALOG
 * =========================================================================
 */
@Composable
private fun UniversalLanguagePickerDialog(
    title: String,
    currentLanguage: UniversalLanguage,
    viewModel: InshakeViewModel,
    onSelect: (UniversalLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val downloadedModels by viewModel.downloadedOfflineModels.collectAsState()
    val allLanguages = UniversalTranscriberRepository.allLanguages
    val filteredLanguages = if (searchQuery.isBlank()) {
        allLanguages
    } else {
        val q = searchQuery.trim().lowercase()
        allLanguages.filter {
            it.name.lowercase().contains(q) ||
                    it.country.lowercase().contains(q) ||
                    it.nativeScript.lowercase().contains(q) ||
                    it.localeTag.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            shape = RoundedCornerShape(16.dp),
            color = CyberBlack,
            border = BorderStroke(1.5.dp, NeonCyan)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title.uppercase(),
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Close", tint = CyberTextMuted, modifier = Modifier.size(16.dp))
                    }
                }

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search country, language (e.g. Japan, Hindi, French)...", color = CyberTextMuted, fontSize = 11.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_picker_search_input"),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedContainerColor = CyberDarkSurface,
                        unfocusedContainerColor = CyberDarkSurface,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    )
                )

                // Language List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredLanguages) { lang ->
                        val isSelected = lang.id == currentLanguage.id
                        val mlKitCode = com.example.data.service.OfflineTranslatorEngine.mapToMlKitLanguage(lang.localeTag)
                        val isOfflineReady = downloadedModels.contains(mlKitCode)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelect(lang) }
                                .testTag("lang_item_${lang.id}"),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(lang.flag, fontSize = 20.sp)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = lang.name,
                                                color = if (isSelected) NeonCyan else CyberTextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (isOfflineReady && !lang.isAutoDetect) {
                                                Text(
                                                    text = "⚡ OFFLINE READY",
                                                    color = NeonEmerald,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${lang.country} • ${lang.nativeScript}",
                                            color = CyberTextMuted,
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!isOfflineReady && !lang.isAutoDetect) {
                                        IconButton(
                                            onClick = { viewModel.downloadOfflineLanguagePack(lang) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Text("📥", fontSize = 12.sp)
                                        }
                                    }

                                    if (isSelected) {
                                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Selected", tint = NeonCyan, modifier = Modifier.size(16.dp))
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
