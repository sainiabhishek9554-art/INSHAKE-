package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DialectSlang
import com.example.data.model.LanguageProfile
import com.example.data.model.TutorMessage
import com.example.data.repository.LanguageRepository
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
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

import kotlinx.coroutines.launch
import com.example.system.LanguagePackDownloadManager

@Composable
fun LanguageTutorScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val isLearningMode by viewModel.isLearningModeEnabled.collectAsState()
    val tutorConversation by viewModel.tutorConversation.collectAsState()
    val proficiencyLevel by viewModel.tutorProficiencyLevel.collectAsState()
    val isTutorThinking by viewModel.isTutorThinking.collectAsState()
    val countryFilter by viewModel.tutorCountryFilter.collectAsState()
    val searchQuery by viewModel.tutorSearchQuery.collectAsState()
    val filteredLanguages by viewModel.filteredLanguageList.collectAsState()
    val learnedVocab by viewModel.learnedVocabulary.collectAsState()
    
    val downloadStates by LanguagePackDownloadManager.downloadStates.collectAsState()

    val isListening by viewModel.voiceManager.isListening.collectAsState()
    val recognizedSpeech by viewModel.voiceManager.recognizedText.collectAsState()

    var studentInputText by remember { mutableStateOf("") }
    var showCustomLanguageDialog by remember { mutableStateOf(false) }
    var isLangDropdownOpen by remember { mutableStateOf(false) }
    var customCountryInput by remember { mutableStateOf("") }
    var customLanguageInput by remember { mutableStateOf("") }

    val tutorListState = rememberLazyListState()

    LaunchedEffect(tutorConversation.size) {
        if (tutorConversation.isNotEmpty()) {
            tutorListState.animateScrollToItem(tutorConversation.size - 1)
        }
    }

    LaunchedEffect(recognizedSpeech) {
        if (isLearningMode && recognizedSpeech.isNotBlank()) {
            studentInputText = recognizedSpeech
        }
    }

    var tutorSubMode by remember { mutableStateOf(0) } // 0: AI Tutor Practice, 1: Dual-Language Meeting Transcriber

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Top Sub-Tabs Row
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            tutorSubMode = 0
                            viewModel.phoneController.hapticTick()
                        },
                    color = if (tutorSubMode == 0) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                    border = BorderStroke(1.dp, if (tutorSubMode == 0) NeonCyan else CyberCardBorder)
                ) {
                    Text(
                        text = "🗣️ AI Language Practice",
                        color = if (tutorSubMode == 0) NeonCyan else CyberTextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            tutorSubMode = 1
                            viewModel.phoneController.hapticTick()
                        },
                    color = if (tutorSubMode == 1) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface,
                    border = BorderStroke(1.dp, if (tutorSubMode == 1) NeonPurple else CyberCardBorder)
                ) {
                    Text(
                        text = "🎙️ Meeting Transcriber",
                        color = if (tutorSubMode == 1) NeonPurple else CyberTextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        if (tutorSubMode == 1) {
            MeetingTranscriberView(viewModel = viewModel, modifier = Modifier.fillMaxSize().padding(12.dp))
        } else {
            // Header Ribbon
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isLangDropdownOpen = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("language_selector_dropdown_trigger")
                        ) {
                            Text(text = selectedLang.flagOrIcon, fontSize = 22.sp)
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "LANGUAGE TUTOR • IMMERSION",
                                        color = NeonCyan,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 0.5.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Switch Target Language",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "${selectedLang.name} (${selectedLang.country})",
                                    color = CyberTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = isLangDropdownOpen,
                            onDismissRequest = { isLangDropdownOpen = false },
                            modifier = Modifier
                                .background(CyberCardSurface)
                                .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                        ) {
                            LanguageRepository.supportedLanguages.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(text = lang.flagOrIcon, fontSize = 18.sp)
                                            Column {
                                                Text(text = lang.name, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text(text = lang.region, color = CyberTextSecondary, fontSize = 10.sp)
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectLanguage(lang)
                                        isLangDropdownOpen = false
                                    },
                                    modifier = Modifier.testTag("lang_menu_item_${lang.id}")
                                )
                            }
                        }
                    }

                    // Mode Toggle Button
                    Button(
                        onClick = { viewModel.setLearningMode(!isLearningMode) },
                        modifier = Modifier
                            .testTag("toggle_learning_mode_button")
                            .height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLearningMode) NeonEmerald else NeonCyan
                        )
                    ) {
                        Icon(
                            imageVector = if (isLearningMode) Icons.Default.School else Icons.Default.Translate,
                            contentDescription = null,
                            tint = CyberBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLearningMode) "EXIT CLASS" else "START TUTOR",
                            color = CyberBlack,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (isLearningMode) {
            // ==================== INTERACTIVE TUTOR CHAT VIEW ====================
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Interactive Lesson Control Ribbon
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "TUTOR: ${selectedLang.name.uppercase()}",
                                color = NeonCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.resetTutorConversation() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Restart Lesson",
                                    tint = NeonAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            NeonBadge("AI ACTIVE", color = NeonEmerald)
                        }
                    }
                }

                // Interactive Quick Lesson Topics
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val topics = listOf(
                        "👋 Greetings & Respect",
                        "💬 Street Banter & Slangs",
                        "🛒 Market & Food Ordering",
                        "🧠 Pronunciation Drill",
                        "⚡ Quick Dialect Quiz"
                    )
                    items(topics) { topic ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.startInteractiveLesson(topic) },
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Text(
                                text = topic,
                                color = CyberTextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Chat Message Stream
                LazyColumn(
                    state = tutorListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(tutorConversation, key = { it.id }) { msg ->
                        TutorBubbleItem(
                            message = msg,
                            selectedLang = selectedLang,
                            onSpeak = { text -> viewModel.voiceManager.speak(text, selectedLang.ttsLocaleTag) },
                            onBookmark = { phrase, meaning ->
                                viewModel.addLearnedVocabulary(phrase, meaning, selectedLang.name, "")
                            }
                        )
                    }

                    if (isTutorThinking) {
                        item {
                            Row(
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Tutor synthesizing native phonetics...",
                                    color = NeonCyan,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // Bottom Voice/Text Input Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Mic Button
                        IconButton(
                            onClick = {
                                if (isListening) viewModel.voiceManager.stopListening()
                                else viewModel.voiceManager.startListening(selectedLang.ttsLocaleTag)
                            },
                            modifier = Modifier
                                .testTag("tutor_mic_button")
                                .size(42.dp)
                                .background(
                                    if (isListening) NeonAmber else CyberCardSurface,
                                    CircleShape
                                )
                                .border(1.dp, if (isListening) NeonAmber else CyberCardBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Voice Input",
                                tint = if (isListening) CyberBlack else NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Text Field
                        OutlinedTextField(
                            value = studentInputText,
                            onValueChange = { studentInputText = it },
                            placeholder = { Text("Speak or type response in ${selectedLang.name}...", color = CyberTextMuted, fontSize = 11.5.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tutor_input_field"),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedContainerColor = CyberCardSurface,
                                unfocusedContainerColor = CyberCardSurface,
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary
                            )
                        )

                        // Send Button
                        IconButton(
                            onClick = {
                                if (studentInputText.isNotBlank()) {
                                    viewModel.sendTutorMessage(studentInputText)
                                    studentInputText = ""
                                }
                            },
                            modifier = Modifier
                                .testTag("tutor_send_button")
                                .size(42.dp)
                                .background(NeonEmerald, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send",
                                tint = CyberBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

        } else {
            // ==================== LANGUAGE EXPLORER & VAULT ====================
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // Country Filter Selector & Search Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Public, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Text("SELECT WORLD REGION", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }

                            // Teach custom language button
                            OutlinedButton(
                                onClick = { showCustomLanguageDialog = true },
                                modifier = Modifier.height(30.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ANY DIALECT", color = NeonEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Country Horizontal Filter
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val countries = listOf("All Countries", "India", "United States", "United Kingdom", "Japan", "Germany", "France", "Spain", "Mexico", "Brazil", "China", "South Korea", "Italy", "Vietnam", "Thailand", "Kenya")
                            items(countries) { country ->
                                val isSelected = countryFilter.equals(country, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.setTutorCountryFilter(country) },
                                    color = if (isSelected) NeonCyan else CyberDarkSurface,
                                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                                ) {
                                    Text(
                                        text = country,
                                        color = if (isSelected) CyberBlack else CyberTextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Search Field
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setTutorSearchQuery(it) },
                            placeholder = { Text("Search dialects, slang, region...", color = CyberTextMuted, fontSize = 11.5.sp) },
                            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("language_search_input"),
                            shape = RoundedCornerShape(12.dp),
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
                    }
                }

                // Active Language Card Banner
                item {
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeonBadge("ACTIVE DIALECT MODULE", color = NeonEmerald)
                                Text(selectedLang.country, color = CyberTextSecondary, fontSize = 11.sp)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(selectedLang.flagOrIcon, fontSize = 32.sp)
                                Column {
                                    Text(selectedLang.name, color = CyberTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text(selectedLang.nativeScript, color = NeonCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    Text(selectedLang.region, color = CyberTextMuted, fontSize = 11.sp)
                                }
                            }

                            Text(
                                text = selectedLang.description,
                                color = CyberTextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            
                            val packState = LanguagePackDownloadManager.getPackState(selectedLang.name)
                            
                            if (packState.isDownloaded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                    Text("Offline Language Pack Installed", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            } else if (packState.isDownloading) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("DOWNLOADING OFFLINE PACK...", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                        Text("${(packState.progress * 100).toInt()}%", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = packState.progress,
                                        modifier = Modifier.fillMaxWidth().height(4.dp),
                                        color = NeonCyan,
                                        trackColor = CyberDarkSurface
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.phoneController.hapticTick()
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            LanguagePackDownloadManager.downloadLanguagePack(selectedLang.name)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                    border = BorderStroke(1.dp, NeonCyan)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("DOWNLOAD OFFLINE PACK", fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }

                            Button(
                                onClick = { viewModel.setLearningMode(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_interactive_lesson_button")
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                            ) {
                                Icon(imageVector = Icons.Default.School, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ENTER 1-ON-1 INTERACTIVE LESSON", color = CyberBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Slang & Dialect Greetings Matrix
                item {
                    Text(
                        text = "AUTHENTIC DIALECT SLANG & IDIOMS",
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                items(selectedLang.commonSlangs) { slang ->
                    SlangCardItem(
                        slang = slang,
                        onSpeak = { viewModel.voiceManager.speak("${slang.word}. ${slang.meaning}", selectedLang.ttsLocaleTag) },
                        onBookmark = {
                            viewModel.addLearnedVocabulary(slang.word, slang.meaning, slang.phonetics, slang.exampleUsage)
                        }
                    )
                }

                // Learned Vocabulary Section
                if (learnedVocab.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "SAVED VOCABULARY VAULT (${learnedVocab.size})",
                            color = NeonAmber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    items(learnedVocab.take(5)) { vocab ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vocab.phrase, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(vocab.meaning, color = CyberTextSecondary, fontSize = 11.sp)
                                    Text(vocab.language, color = NeonCyan, fontSize = 10.sp)
                                }
                                IconButton(
                                    onClick = { viewModel.voiceManager.speak(vocab.phrase, "hi-IN") },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Speak", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Language Synthesis Dialog
    if (showCustomLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showCustomLanguageDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        if (customLanguageInput.isNotBlank()) {
                            val country = customCountryInput.ifBlank { "World" }
                            viewModel.teachAnyWorldLanguage(country, customLanguageInput.trim())
                            showCustomLanguageDialog = false
                            customLanguageInput = ""
                            customCountryInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                ) {
                    Text("START LESSON", color = CyberBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCustomLanguageDialog = false }) {
                    Text("CANCEL", color = CyberTextSecondary)
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Translate, contentDescription = null, tint = NeonCyan)
                    Text("TEACH ME ANY WORLD LANGUAGE", color = NeonCyan, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Enter any country and dialect in the world. INSHAKE AI will synthesize native grammar rules, phonetics, and interactive 1-on-1 tutoring immediately.",
                        color = CyberTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    OutlinedTextField(
                        value = customCountryInput,
                        onValueChange = { customCountryInput = it },
                        label = { Text("Country / Region (e.g. India, Japan, Spain)", color = CyberTextMuted, fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder
                        )
                    )
                    OutlinedTextField(
                        value = customLanguageInput,
                        onValueChange = { customLanguageInput = it },
                        label = { Text("Dialect / Language (e.g. Maithili, Basque, Quechua)", color = CyberTextMuted, fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CyberCardBorder
                        )
                    )
                }
            },
            containerColor = CyberCardSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
    }
}

@Composable
fun TutorBubbleItem(
    message: TutorMessage,
    selectedLang: LanguageProfile,
    onSpeak: (String) -> Unit,
    onBookmark: (String, String) -> Unit
) {
    val isTutor = message.sender == "TUTOR"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isTutor) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isTutor) 2.dp else 14.dp,
                bottomEnd = if (isTutor) 14.dp else 2.dp
            ),
            color = if (isTutor) CyberDarkSurface else NeonCyan.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, if (isTutor) NeonCyan.copy(alpha = 0.4f) else NeonCyan)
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
                    Text(
                        text = if (isTutor) "TUTOR (${selectedLang.name})" else "YOU (STUDENT)",
                        color = if (isTutor) NeonCyan else NeonEmerald,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    if (isTutor) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { onSpeak(message.text) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Speak",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            IconButton(
                                onClick = { onBookmark(message.text, message.nativeTranslation) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = "Save",
                                    tint = NeonAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = message.text,
                    color = CyberTextPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (isTutor) FontWeight.SemiBold else FontWeight.Normal
                )

                if (isTutor && message.nativeTranslation.isNotBlank()) {
                    Text(
                        text = message.nativeTranslation,
                        color = CyberTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }

                if (isTutor && message.phoneticGuide.isNotBlank()) {
                    Text(
                        text = "🗣 Phonetics: ${message.phoneticGuide}",
                        color = NeonAmber,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (isTutor && message.grammarTip.isNotBlank()) {
                    Text(
                        text = "💡 Tip: ${message.grammarTip}",
                        color = NeonEmerald,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SlangCardItem(
    slang: DialectSlang,
    onSpeak: () -> Unit,
    onBookmark: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slang.word,
                    color = CyberTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onSpeak, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Listen", tint = NeonCyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onBookmark, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Bookmark, contentDescription = "Save", tint = NeonAmber, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Text(
                text = slang.meaning,
                color = NeonCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            if (slang.exampleUsage.isNotBlank()) {
                Text(
                    text = "Example: \"${slang.exampleUsage}\"",
                    color = CyberTextSecondary,
                    fontSize = 11.5.sp
                )
            }

            Text(
                text = "Phonetics: ${slang.phonetics}",
                color = CyberTextMuted,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
