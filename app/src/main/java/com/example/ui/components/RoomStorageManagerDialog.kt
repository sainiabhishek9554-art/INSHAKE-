package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CommandHistoryEntity
import com.example.data.model.SessionDataEntity
import com.example.data.model.UserPreferencesEntity
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RoomStorageManagerDialog(
    userPreferences: UserPreferencesEntity,
    commandHistory: List<CommandHistoryEntity>,
    activeSessions: List<SessionDataEntity>,
    onSavePreferences: (UserPreferencesEntity) -> Unit,
    onClearCommandHistory: () -> Unit,
    onStartNewSession: (title: String, mode: String) -> Unit,
    onArchiveSession: (sessionId: String) -> Unit,
    onReExecuteCommand: (commandText: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Preferences, 1: Command History, 2: Sessions

    // Preferences local state
    var editName by remember(userPreferences) { mutableStateOf(userPreferences.userName) }
    var selectedTheme by remember(userPreferences) { mutableStateOf(userPreferences.themeMode) }
    var voiceFeedback by remember(userPreferences) { mutableStateOf(userPreferences.enableVoiceFeedback) }
    var hapticFeedback by remember(userPreferences) { mutableStateOf(userPreferences.enableHapticFeedback) }
    var soundEffects by remember(userPreferences) { mutableStateOf(userPreferences.enableSoundEffects) }
    var preferredLang by remember(userPreferences) { mutableStateOf(userPreferences.preferredLanguage) }
    var micSensitivity by remember(userPreferences) { mutableStateOf(userPreferences.micSensitivityLevel) }
    var hudMode by remember(userPreferences) { mutableStateOf(userPreferences.hudDisplayMode) }
    var navProvider by remember(userPreferences) { mutableStateOf(userPreferences.defaultNavigationProvider) }

    // History search filter
    var searchQuery by remember { mutableStateOf("") }
    val filteredHistory = remember(commandHistory, searchQuery) {
        if (searchQuery.isBlank()) commandHistory
        else commandHistory.filter {
            it.commandText.contains(searchQuery, ignoreCase = true) ||
                    it.intentCategory.contains(searchQuery, ignoreCase = true) ||
                    it.resultSummary.contains(searchQuery, ignoreCase = true)
        }
    }

    // New Session Form State
    var newSessionTitle by remember { mutableStateOf("INSHAKE Active Session") }
    var newSessionMode by remember { mutableStateOf("ASSISTANT_HUD") }
    var showNewSessionForm by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .testTag("room_storage_manager_dialog"),
            color = Color(0xFF0A0F1D)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = "Room Storage",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "INSHAKE ROOM STORAGE",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "SQLite Local Persistence • Preferences & Logs",
                                color = Color(0xFF80D8FF),
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_room_storage_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Navigation Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF131C31),
                    contentColor = Color(0xFF00E5FF),
                    divider = {}
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("tab_user_preferences"),
                        text = {
                            Text(
                                text = "Preferences",
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        icon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("tab_command_history"),
                        text = {
                            Text(
                                text = "History (${commandHistory.size})",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("tab_session_data"),
                        text = {
                            Text(
                                text = "Sessions (${activeSessions.size})",
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tab Content
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> PreferencesTabContent(
                            editName = editName,
                            onNameChange = { editName = it },
                            selectedTheme = selectedTheme,
                            onThemeChange = { selectedTheme = it },
                            voiceFeedback = voiceFeedback,
                            onVoiceFeedbackToggle = { voiceFeedback = it },
                            hapticFeedback = hapticFeedback,
                            onHapticToggle = { hapticFeedback = it },
                            soundEffects = soundEffects,
                            onSoundEffectsToggle = { soundEffects = it },
                            preferredLang = preferredLang,
                            onLangChange = { preferredLang = it },
                            micSensitivity = micSensitivity,
                            onSensitivityChange = { micSensitivity = it },
                            hudMode = hudMode,
                            onHudModeChange = { hudMode = it },
                            navProvider = navProvider,
                            onNavProviderChange = { navProvider = it },
                            onSave = {
                                val updated = userPreferences.copy(
                                    userName = editName,
                                    themeMode = selectedTheme,
                                    enableVoiceFeedback = voiceFeedback,
                                    enableHapticFeedback = hapticFeedback,
                                    enableSoundEffects = soundEffects,
                                    preferredLanguage = preferredLang,
                                    micSensitivityLevel = micSensitivity,
                                    hudDisplayMode = hudMode,
                                    defaultNavigationProvider = navProvider,
                                    lastUpdatedTimestamp = System.currentTimeMillis()
                                )
                                onSavePreferences(updated)
                            }
                        )
                        1 -> CommandHistoryTabContent(
                            historyList = filteredHistory,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            onClearAll = onClearCommandHistory,
                            onReExecute = onReExecuteCommand,
                            dateFormat = dateFormat
                        )
                        2 -> SessionDataTabContent(
                            sessions = activeSessions,
                            showNewSessionForm = showNewSessionForm,
                            onToggleNewSessionForm = { showNewSessionForm = it },
                            newSessionTitle = newSessionTitle,
                            onTitleChange = { newSessionTitle = it },
                            newSessionMode = newSessionMode,
                            onModeChange = { newSessionMode = it },
                            onCreateSession = {
                                onStartNewSession(newSessionTitle, newSessionMode)
                                showNewSessionForm = false
                            },
                            onArchiveSession = onArchiveSession,
                            dateFormat = dateFormat
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesTabContent(
    editName: String,
    onNameChange: (String) -> Unit,
    selectedTheme: String,
    onThemeChange: (String) -> Unit,
    voiceFeedback: Boolean,
    onVoiceFeedbackToggle: (Boolean) -> Unit,
    hapticFeedback: Boolean,
    onHapticToggle: (Boolean) -> Unit,
    soundEffects: Boolean,
    onSoundEffectsToggle: (Boolean) -> Unit,
    preferredLang: String,
    onLangChange: (String) -> Unit,
    micSensitivity: String,
    onSensitivityChange: (String) -> Unit,
    hudMode: String,
    onHudModeChange: (String) -> Unit,
    navProvider: String,
    onNavProviderChange: (String) -> Unit,
    onSave: () -> Unit
) {
    var isSavedNoticeVisible by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("preferences_tab_column"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "PILOT PROFILE & USERNAME",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editName,
                        onValueChange = onNameChange,
                        label = { Text("Display Name", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_user_name_field")
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "THEME & VISUAL HUD MODE",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("CYBER_DARK", "NEON_MATRIX", "HOLOGRAPHIC_BLUE", "SOLAR_LIGHT").forEach { theme ->
                            FilterChip(
                                selected = selectedTheme == theme,
                                onClick = { onThemeChange(theme) },
                                label = { Text(theme.replace("_", " ")) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF00E5FF),
                                    selectedLabelColor = Color.Black,
                                    containerColor = Color(0xFF1A2640),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "SYSTEM FEEDBACK & ACCESSIBILITY",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    PreferenceSwitchRow("Voice Speech Output", "Speak AI answers aloud", voiceFeedback, onVoiceFeedbackToggle)
                    Divider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 6.dp))
                    PreferenceSwitchRow("Haptic Feedback Engine", "Vibrate device on commands", hapticFeedback, onHapticToggle)
                    Divider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 6.dp))
                    PreferenceSwitchRow("Cyber Sound Effects", "Futuristic audio alerts", soundEffects, onSoundEffectsToggle)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "NAVIGATION & MIC SETTINGS",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Map Engine Provider", color = Color.White, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("OPENSTREETMAP", "MAPBOX", "GOOGLE_MAPS").forEach { provider ->
                            FilterChip(
                                selected = navProvider == provider,
                                onClick = { onNavProviderChange(provider) },
                                label = { Text(provider) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF00E5FF),
                                    selectedLabelColor = Color.Black,
                                    containerColor = Color(0xFF1A2640),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSave()
                    isSavedNoticeVisible = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF), contentColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_user_preferences_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("SAVE ROOM PREFERENCES", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            AnimatedVisibility(visible = isSavedNoticeVisible) {
                Text(
                    text = "✓ User preferences safely updated in Room Database!",
                    color = Color(0xFF76FF03),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color.Gray, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color(0xFF00E5FF)
            )
        )
    }
}

@Composable
private fun CommandHistoryTabContent(
    historyList: List<CommandHistoryEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onClearAll: () -> Unit,
    onReExecute: (String) -> Unit,
    dateFormat: SimpleDateFormat
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Filter command logs...", color = Color.Gray, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF00E5FF)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_command_history_field")
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onClearAll,
                modifier = Modifier
                    .background(Color(0xFF2C161D), RoundedCornerShape(10.dp))
                    .testTag("clear_command_history_button")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear History", tint = Color(0xFFFF5252))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (historyList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.HistoryToggleOff,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No command history logs found in Room DB", color = Color.Gray, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("command_history_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(historyList, key = { it.id }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (item.commandType == "VOICE") Color(0xFF00E5FF).copy(alpha = 0.2f) else Color(0xFF90CAF9).copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${if (item.commandType == "VOICE") "🎙️" else "⌨️"} ${item.intentCategory}",
                                        color = Color(0xFF00E5FF),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                Text(
                                    text = dateFormat.format(Date(item.timestamp)),
                                    color = Color.Gray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = item.commandText,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (item.resultSummary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "↳ ${item.resultSummary}",
                                    color = Color(0xFFB0BEC5),
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Status: ${item.executionStatus}",
                                    color = if (item.executionStatus == "SUCCESS") Color(0xFF76FF03) else Color(0xFFFF5252),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                TextButton(
                                    onClick = { onReExecute(item.commandText) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Re-run", fontSize = 11.sp, color = Color(0xFF00E5FF))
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
private fun SessionDataTabContent(
    sessions: List<SessionDataEntity>,
    showNewSessionForm: Boolean,
    onToggleNewSessionForm: (Boolean) -> Unit,
    newSessionTitle: String,
    onTitleChange: (String) -> Unit,
    newSessionMode: String,
    onModeChange: (String) -> Unit,
    onCreateSession: () -> Unit,
    onArchiveSession: (String) -> Unit,
    dateFormat: SimpleDateFormat
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = { onToggleNewSessionForm(!showNewSessionForm) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF131C31), contentColor = Color(0xFF00E5FF)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("toggle_new_session_form_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(if (showNewSessionForm) Icons.Default.ExpandLess else Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (showNewSessionForm) "CANCEL SESSION FORM" else "+ START NEW ASSISTANT SESSION")
        }

        AnimatedVisibility(visible = showNewSessionForm) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF18243D)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("NEW ROOM SESSION CONFIG", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newSessionTitle,
                        onValueChange = onTitleChange,
                        label = { Text("Session Title", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onCreateSession,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF), contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("CREATE & ARCHIVE PREVIOUS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No active session records in Room DB", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("session_data_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sessions, key = { it.sessionId }) { session ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = session.sessionTitle,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Surface(
                                    color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = session.activeFeatureMode,
                                        color = Color(0xFF00E5FF),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Session ID: ${session.sessionId}",
                                color = Color.Gray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Interactions: ${session.interactionCount} • Last Active: ${dateFormat.format(Date(session.lastActiveTime))}",
                                color = Color(0xFFB0BEC5),
                                fontSize = 11.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onArchiveSession(session.sessionId) }) {
                                    Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Archive", fontSize = 11.sp, color = Color(0xFFFFB74D))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
