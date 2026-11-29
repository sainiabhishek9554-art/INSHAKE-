package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.MaxActionAuditLogEntity
import com.example.system.PhoneSystemController
import com.example.system.max.security.MaxActionAuditManager
import com.example.ui.theme.CyberCardBorder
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

/**
 * Action Audit Log Screen / Dialog for MAX Copilot.
 * Visualizes the chronological security ledger of tool calls, prompt injection taint flags,
 * confirmation results, and single-click undo capability.
 */
@Composable
fun MaxAuditLogDialog(
    phoneController: PhoneSystemController,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logsFlow = remember { MaxActionAuditManager.getAuditLogsFlow(context) }
    val logs by logsFlow.collectAsState(initial = emptyList())
    var selectedFilter by remember { mutableStateOf("ALL") } // "ALL", "TAINTED", "HIGH_RISK"
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val filteredLogs = remember(logs, selectedFilter) {
        when (selectedFilter) {
            "TAINTED" -> logs.filter { it.isTainted }
            "HIGH_RISK" -> logs.filter { it.riskLevel == "HIGH" || it.riskLevel == "DESTRUCTIVE" }
            else -> logs
        }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .fillMaxWidth()
            ) {
                // Header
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
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "MAX ACTION AUDIT LEDGER",
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Total Logged Actions: ${logs.size} • Security Monitored",
                                color = CyberTextSecondary,
                                fontSize = 9.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismissRequest, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Buttons & Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "TAINTED", "HIGH_RISK").forEach { filter ->
                            val isSelected = selectedFilter == filter
                            Surface(
                                onClick = { selectedFilter = filter },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else Color.Transparent,
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                            ) {
                                Text(
                                    text = filter.replace("_", " "),
                                    color = if (isSelected) NeonCyan else CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Clear logs button
                    if (logs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    MaxActionAuditManager.clearAll(context)
                                    statusBanner = "Audit log ledger cleared."
                                }
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Logs", tint = NeonCoral, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Status Banner
                statusBanner?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NeonEmerald.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Text(
                            text = msg,
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Log List
                if (filteredLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (logs.isEmpty()) "No actions logged yet.\nAll voice & system tool calls will be recorded here." else "No actions match the selected filter.",
                            color = CyberTextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLogs, key = { it.id }) { logItem ->
                            MaxAuditLogRow(
                                log = logItem,
                                onUndoClick = {
                                    scope.launch {
                                        val (success, undoMsg) = MaxActionAuditManager.undoAction(context, logItem.id, phoneController)
                                        statusBanner = undoMsg
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaxAuditLogRow(
    log: MaxActionAuditLogEntity,
    onUndoClick: () -> Unit
) {
    val riskColor = when (log.riskLevel.uppercase()) {
        "HIGH", "DESTRUCTIVE" -> NeonCoral
        "MEDIUM" -> NeonAmber
        else -> NeonEmerald
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, if (log.isTainted) NeonCoral.copy(alpha = 0.7f) else CyberCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Top row: Tool Name + Risk Badge + Timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = log.toolName,
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = riskColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, riskColor)
                    ) {
                        Text(
                            text = log.riskLevel,
                            color = riskColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (log.isTainted) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonCoral.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonCoral)
                        ) {
                            Text(
                                text = "TAINTED",
                                color = NeonCoral,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = log.formattedTime,
                    color = CyberTextMuted,
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Output Snippet
            if (log.resultOutput.isNotBlank()) {
                Text(
                    text = log.resultOutput,
                    color = CyberTextSecondary,
                    fontSize = 10.sp,
                    maxLines = 2
                )
            }

            // Bottom status & Undo button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (log.isConfirmed) "✓ User Confirmed" else "• Fast-Path / Direct",
                        color = if (log.isConfirmed) NeonEmerald else CyberTextMuted,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (log.isUndone) {
                        Text(
                            text = "• [UNDONE]",
                            color = NeonAmber,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (log.canBeUndone) {
                    Button(
                        onClick = onUndoClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonPurple.copy(alpha = 0.25f),
                            contentColor = NeonPurple
                        ),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, NeonPurple),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(22.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Undo, contentDescription = "Undo", modifier = Modifier.size(10.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("UNDO", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
