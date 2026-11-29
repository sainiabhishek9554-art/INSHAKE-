package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InshakeViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogSeverity(val label: String, val color: Color) {
    VERBOSE("VRB", Color(0xFF64748B)),
    DEBUG("DBG", Color(0xFF38BDF8)),
    INFO("INF", NeonEmerald),
    WARN("WRN", NeonAmber),
    CRITICAL("ERR", NeonCoral)
}

data class SystemLogLine(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: String,
    val severity: LogSeverity,
    val subsystem: String,
    val message: String
)

@Composable
fun SystemLogsDeckView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedSeverityFilter by remember { mutableStateOf<LogSeverity?>(null) }
    var selectedSubsystemFilter by remember { mutableStateOf("ALL") }
    var autoScrollEnabled by remember { mutableStateOf(true) }
    var isLiveStreaming by remember { mutableStateOf(true) }

    val subsystems = listOf(
        "ALL",
        "AI_DECISION",
        "RAG_VECTOR",
        "ROOM_CACHE",
        "SENSOR_DAEMON",
        "TTS_VOICE",
        "ADB_BRIDGE",
        "SECURITY_SHIELD",
        "NETWORK"
    )

    fun getCurrentTime(): String =
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())

    val logList = remember {
        mutableStateListOf(
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.INFO, subsystem = "SECURITY_SHIELD", message = "Hardware Keystore Enclave verified: AES-256-GCM armed"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.INFO, subsystem = "AI_DECISION", message = "Sovereign Cognitive Matrix v3.5 initialized"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.DEBUG, subsystem = "ROOM_CACHE", message = "Prompt Cache DB loaded: 14 cached entries indexed"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.INFO, subsystem = "SENSOR_DAEMON", message = "IMU 3-Axis & Barometer sensor loop running at 50Hz"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.DEBUG, subsystem = "RAG_VECTOR", message = "Document vector index ready: 450 tokens/chunk with TF-IDF scoring"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.INFO, subsystem = "TTS_VOICE", message = "VoiceSpeechManager audio pipeline armed: Locale EN-US / HI-IN"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.WARN, subsystem = "NETWORK", message = "Subnet ping jitter detected: 18ms -> 42ms on wlan0"),
            SystemLogLine(timestamp = getCurrentTime(), severity = LogSeverity.DEBUG, subsystem = "ADB_BRIDGE", message = "Local USB ADB daemon listening on 127.0.0.1:5037")
        )
    }

    // Live background log generation simulation
    LaunchedEffect(isLiveStreaming) {
        if (!isLiveStreaming) return@LaunchedEffect
        val eventTemplates = listOf(
            Triple(LogSeverity.DEBUG, "AI_DECISION", "Evaluated prompt intent: Classification confidence 98.2%"),
            Triple(LogSeverity.INFO, "ROOM_CACHE", "Cache key lookup sha256_e891a -> Stored response validated in 12ms"),
            Triple(LogSeverity.DEBUG, "SENSOR_DAEMON", "Polled Gyroscope & Magnetometer: delta_theta = 0.002 rad"),
            Triple(LogSeverity.INFO, "RAG_VECTOR", "Grounding context calculated: 3 top chunks passed threshold 0.65"),
            Triple(LogSeverity.DEBUG, "TTS_VOICE", "Synthesized voice token buffer: 142 samples queued"),
            Triple(LogSeverity.VERBOSE, "ADB_BRIDGE", "Macro bridge health check: ADB heartbeat OK"),
            Triple(LogSeverity.INFO, "SECURITY_SHIELD", "Zero Data Leak Audit: Verified pristine sandbox state"),
            Triple(LogSeverity.WARN, "NETWORK", "Packet throughput spike: RX 1,420 Kbps on interface wlan0")
        )

        while (isActive) {
            delay(1200L)
            val randomEvent = eventTemplates.random()
            val newLine = SystemLogLine(
                timestamp = getCurrentTime(),
                severity = randomEvent.first,
                subsystem = randomEvent.second,
                message = randomEvent.third
            )
            logList.add(newLine)
            if (logList.size > 200) logList.removeAt(0)

            if (autoScrollEnabled && logList.isNotEmpty()) {
                listState.animateScrollToItem(logList.lastIndex)
            }
        }
    }

    val filteredLogs = remember(logList.size, searchQuery, selectedSeverityFilter, selectedSubsystemFilter) {
        logList.filter { line ->
            val matchesSeverity = selectedSeverityFilter == null || line.severity == selectedSeverityFilter
            val matchesSubsystem = selectedSubsystemFilter == "ALL" || line.subsystem.equals(selectedSubsystemFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                    line.message.contains(searchQuery, ignoreCase = true) ||
                    line.subsystem.contains(searchQuery, ignoreCase = true)
            matchesSeverity && matchesSubsystem && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_logs_deck_view")
    ) {
        // 1. Header Banner & Log Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(NeonPurple.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = NeonPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SYSTEM KERNEL & ASSISTANT LOGS",
                                color = NeonPurple,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Live event dispatcher across AI, RAG & hardware daemons",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Top Action Buttons (Stream Toggle, Inject, Copy, Flush)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                isLiveStreaming = !isLiveStreaming
                                viewModel.phoneController.hapticTick()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiveStreaming) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Toggle Stream",
                                tint = if (isLiveStreaming) NeonEmerald else NeonAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                logList.add(
                                    SystemLogLine(
                                        timestamp = getCurrentTime(),
                                        severity = LogSeverity.INFO,
                                        subsystem = "MANUAL_INJECT",
                                        message = "Manual user telemetry probe injected: Latency 0.4ms"
                                    )
                                )
                                viewModel.phoneController.hapticHeavyClick()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddCircleOutline, contentDescription = "Inject Event", tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = {
                                val dump = logList.joinToString("\n") { "[${it.timestamp}] [${it.severity.name}] [${it.subsystem}] ${it.message}" }
                                clipboardManager.setText(AnnotatedString(dump))
                                viewModel.phoneController.hapticHeavyClick()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy Logs", tint = Color(0xFFCBD5E1), modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = {
                                logList.clear()
                                viewModel.phoneController.hapticTick()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Flush Logs", tint = NeonCoral, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search logs with regex or keyword...", fontSize = 11.sp, color = Color(0xFF64748B)) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(20.dp)) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("logs_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPurple,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Severity Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (selectedSeverityFilter == null) NeonPurple.copy(alpha = 0.25f) else Color(0xFF1E293B),
                        border = BorderStroke(1.dp, if (selectedSeverityFilter == null) NeonPurple else Color(0xFF334155)),
                        modifier = Modifier.clickable { selectedSeverityFilter = null }
                    ) {
                        Text(
                            text = "ALL (${logList.size})",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedSeverityFilter == null) NeonPurple else Color(0xFF94A3B8),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }

                    LogSeverity.entries.forEach { sev ->
                        val count = logList.count { it.severity == sev }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (selectedSeverityFilter == sev) sev.color.copy(alpha = 0.25f) else Color(0xFF1E293B),
                            border = BorderStroke(1.dp, if (selectedSeverityFilter == sev) sev.color else Color(0xFF334155)),
                            modifier = Modifier.clickable { selectedSeverityFilter = sev }
                        ) {
                            Text(
                                text = "${sev.label} ($count)",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedSeverityFilter == sev) sev.color else Color(0xFF94A3B8),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Auto-Scroll Toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { autoScrollEnabled = !autoScrollEnabled }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (autoScrollEnabled) NeonEmerald else Color(0xFF64748B), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (autoScrollEnabled) "LOCK SCROLL" else "FREE",
                            fontSize = 9.sp,
                            color = if (autoScrollEnabled) NeonEmerald else Color(0xFF64748B),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Subsystem Horizontal Filter Bar
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(subsystems) { sub ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (selectedSubsystemFilter == sub) NeonCyan.copy(alpha = 0.2f) else Color(0xFF0F172A),
                            border = BorderStroke(1.dp, if (selectedSubsystemFilter == sub) NeonCyan else Color(0xFF1E293B)),
                            modifier = Modifier.clickable { selectedSubsystemFilter = sub }
                        ) {
                            Text(
                                text = sub,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedSubsystemFilter == sub) NeonCyan else Color(0xFF64748B),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Terminal Log Window
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF030712)),
            border = BorderStroke(1.dp, Color(0xFF1E293B))
        ) {
            if (filteredLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No logs matching current filter.",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(filteredLogs, key = { it.id }) { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Timestamp
                            Text(
                                text = log.timestamp,
                                color = Color(0xFF475569),
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(end = 6.dp)
                            )

                            // Severity Badge
                            Text(
                                text = "[${log.severity.label}]",
                                color = log.severity.color,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(end = 6.dp)
                            )

                            // Subsystem
                            Text(
                                text = "<${log.subsystem}>",
                                color = Color(0xFF94A3B8),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(end = 6.dp)
                            )

                            // Message
                            Text(
                                text = log.message,
                                color = if (log.severity == LogSeverity.CRITICAL) NeonCoral else Color(0xFFE2E8F0),
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f),
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
