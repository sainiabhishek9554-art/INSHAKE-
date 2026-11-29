package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PsychologyAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.system.max.core.MaxEngine
import com.example.system.max.memory.MaxPersonalMemoryManager
import com.example.system.max.proactive.MaxProactiveAssistantEngine
import com.example.system.max.routines.MaxRoutine
import com.example.system.max.routines.MaxRoutineEngine
import com.example.system.max.routines.MaxRoutineStep
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.launch

/**
 * Intelligence & Memory Settings Dialog for MAX.
 * Manages personal contact/location aliases, voice routines, quiet hours, and proactive speech limits.
 */
@Composable
fun MaxIntelligenceDialog(
    maxEngine: MaxEngine,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val memoryManager = remember { MaxPersonalMemoryManager.getInstance(context) }
    val routineEngine = remember { MaxRoutineEngine.getInstance(context) }
    val proactiveEngine = remember { MaxProactiveAssistantEngine.getInstance(context) }

    val aliasesMap by memoryManager.aliases.collectAsState()
    val routinesMap by routineEngine.routines.collectAsState()
    val preferences by memoryManager.preferences.collectAsState()
    val dailyProactiveCount by proactiveEngine.dailyCount.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // New Alias state
    var newAliasKey by remember { mutableStateOf("") }
    var newAliasValue by remember { mutableStateOf("") }

    // New Routine state
    var newRoutineTrigger by remember { mutableStateOf("") }
    var newRoutineName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = NeonPurple
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MAX Intelligence & Memory",
                            color = CyberTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color(0xFF101622),
                    contentColor = NeonCyan
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Aliases", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Routines", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { selectedTabIndex = 2 },
                        text = { Text("Proactive", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTabIndex) {
                    // TAB 0: ALIASES MEMORY
                    0 -> {
                        Column {
                            // Add New Alias row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newAliasKey,
                                    onValueChange = { newAliasKey = it },
                                    placeholder = { Text("Alias (bhai)", fontSize = 10.sp, color = CyberTextMuted) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = Color(0xFF233044)
                                    )
                                )
                                OutlinedTextField(
                                    value = newAliasValue,
                                    onValueChange = { newAliasValue = it },
                                    placeholder = { Text("Target (Rahul)", fontSize = 10.sp, color = CyberTextMuted) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = Color(0xFF233044)
                                    )
                                )
                                IconButton(
                                    onClick = {
                                        if (newAliasKey.isNotBlank() && newAliasValue.isNotBlank()) {
                                            memoryManager.saveAlias(newAliasKey, newAliasValue)
                                            newAliasKey = ""
                                            newAliasValue = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Alias", tint = NeonEmerald)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(aliasesMap.values.toList()) { entry ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                                        border = BorderStroke(1.dp, Color(0xFF233044))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "'${entry.alias}' = ${entry.resolvedTarget}",
                                                    color = NeonCyan,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Category: ${entry.category}",
                                                    color = CyberTextMuted,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            IconButton(onClick = { memoryManager.deleteAlias(entry.alias) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF5252))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 1: VOICE ROUTINES
                    1 -> {
                        Column {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(routinesMap.values.toList()) { routine ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                                        border = BorderStroke(1.dp, Color(0xFF233044))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = routine.displayName,
                                                        color = CyberTextPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Trigger: \"${routine.triggerPhrase}\"",
                                                        color = NeonAmber,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                Row {
                                                    IconButton(
                                                        onClick = {
                                                            scope.launch {
                                                                routineEngine.executeRoutine(routine, maxEngine)
                                                            }
                                                        }
                                                    ) {
                                                        Icon(Icons.Default.PlayArrow, contentDescription = "Run Routine", tint = NeonEmerald)
                                                    }
                                                    IconButton(onClick = { routineEngine.deleteRoutine(routine.id) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Delete Routine", tint = Color(0xFFFF5252))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${routine.steps.size} steps: " + routine.steps.joinToString { it.toolName },
                                                color = CyberTextMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: PROACTIVE & QUIET HOURS
                    2 -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                                border = BorderStroke(1.dp, NeonAmber)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Schedule, contentDescription = null, tint = NeonAmber)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Quiet Hours Setting",
                                            color = CyberTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Current: ${preferences.quietHoursStart}:00 - ${preferences.quietHoursEnd}:00",
                                        color = NeonAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "MAX will not speak first or send proactive alerts during these hours.",
                                        color = CyberTextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                                border = BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonEmerald)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Daily Proactive Speech Cap",
                                            color = CyberTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Today's Alerts: $dailyProactiveCount / 5 used",
                                        color = NeonEmerald,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Limits proactive spoken alerts for upcoming calendar events, VIP messages, and missed calls.",
                                        color = CyberTextMuted,
                                        fontSize = 10.sp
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
