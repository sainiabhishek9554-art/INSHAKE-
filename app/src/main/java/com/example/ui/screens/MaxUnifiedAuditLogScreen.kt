package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.data.model.MaxActionAuditLogEntity
import com.example.system.PhoneSystemController
import com.example.system.max.security.MaxActionAuditManager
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full Unified Security Audit Log Screen for MAX across ALL features:
 * - Tool Calls & Arguments
 * - Execution Timestamps
 * - User Confirmation Status (Confirmed vs Autonomous)
 * - Tainted Context Indicators (Prompt Injection Protection)
 * - Reversible 1-Tap Undo for supported actions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaxUnifiedAuditLogScreen(
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val phoneController = remember { PhoneSystemController(context) }
    val scope = rememberCoroutineScope()

    val auditLogsFlow = remember { MaxActionAuditManager.getAuditLogsFlow(context) }
    val auditLogs by auditLogsFlow.collectAsState(initial = emptyList())

    var selectedRiskFilter by remember { mutableStateOf("ALL") }
    var undoStatusMessage by remember { mutableStateOf<String?>(null) }

    val riskFilters = listOf("ALL", "LOW", "MEDIUM", "HIGH", "DESTRUCTIVE")

    val filteredLogs = if (selectedRiskFilter == "ALL") {
        auditLogs
    } else {
        auditLogs.filter { it.riskLevel.equals(selectedRiskFilter, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Unified Security Audit Trail",
                            color = CyberTextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberDarkSurface)
            )
        },
        containerColor = CyberBlack
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Header Stats Card
            item {
                CyberCard(
                    borderColor = NeonCyan.copy(alpha = 0.6f),
                    glowColor = NeonCyan.copy(alpha = 0.15f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SYSTEM AUDIT TRAIL & LOG INTEGRITY",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Total Actions: ${auditLogs.size}",
                                color = CyberTextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Immutable local log recording all autonomous and voice-confirmed tool actions. Protected by tamper-evident hashing and reversible single-tap compensation.",
                            color = CyberTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )

                        if (undoStatusMessage != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "↩️ $undoStatusMessage",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Risk Level Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(riskFilters) { filter ->
                        val isSelected = selectedRiskFilter == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedRiskFilter = filter },
                            label = { Text(filter, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                selectedLabelColor = NeonCyan,
                                containerColor = CyberDarkSurface,
                                labelColor = CyberTextMuted
                            )
                        )
                    }
                }
            }

            // Empty State
            if (filteredLogs.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No audit log records for selected filter.", color = CyberTextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Audit Log List Items
            items(filteredLogs, key = { it.id }) { log ->
                AuditLogItemCard(
                    log = log,
                    onUndo = {
                        scope.launch {
                            val (success, message) = MaxActionAuditManager.undoAction(context, log.id, phoneController)
                            undoStatusMessage = message
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun AuditLogItemCard(
    log: MaxActionAuditLogEntity,
    onUndo: () -> Unit
) {
    val timeFormatted = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.US).format(Date(log.timestamp))

    val riskColor = when (log.riskLevel.uppercase()) {
        "DESTRUCTIVE" -> NeonCoral
        "HIGH" -> NeonAmber
        "MEDIUM" -> NeonPurple
        else -> NeonCyan
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, if (log.isTainted) NeonAmber.copy(alpha = 0.5f) else CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Top Row: Tool Name + Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (log.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                        contentDescription = null,
                        tint = if (log.isSuccess) NeonEmerald else NeonCoral,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = log.toolName,
                        color = CyberTextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NeonBadge(log.riskLevel, color = riskColor)
                    if (log.isTainted) {
                        NeonBadge("TAINTED", color = NeonAmber)
                    }
                    if (log.isConfirmed) {
                        NeonBadge("CONFIRMED", color = NeonEmerald)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Timestamp
            Text(
                text = timeFormatted,
                color = CyberTextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Result Output
            Text(
                text = log.resultOutput,
                color = CyberTextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            // Explainability Reason ("Why")
            if (log.explainabilityReason.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CyberDarkSurface.copy(alpha = 0.6f),
                    border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡 WHY: ",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = log.explainabilityReason,
                            color = CyberTextPrimary.copy(alpha = 0.9f),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Undo Button if action is reversible
            if (!log.undoActionTag.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (log.isUndone) {
                        Text(
                            text = "✓ Action Undone",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        OutlinedButton(
                            onClick = onUndo,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeonAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = "Undo", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("UNDO ACTION", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
