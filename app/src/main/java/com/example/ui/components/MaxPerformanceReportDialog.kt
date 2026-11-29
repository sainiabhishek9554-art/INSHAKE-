package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.system.max.optimization.MaxTelemetryReporter
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald

/**
 * Performance, Speed & Daily Cost Report Dialog for MAX.
 * Displays:
 * 1. Average Latency per Command Type (Fast Path <100ms, Light LLM ~700ms, Heavy LLM ~2000ms)
 * 2. Daily Cost vs Budget ($0.00 / $0.50)
 * 3. Top 20 LLM commands that are candidates for local fast-path promotion.
 */
@Composable
fun MaxPerformanceReportDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val report = remember { MaxTelemetryReporter.generateReport(context) }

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
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cost & Speed Report",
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

                Spacer(modifier = Modifier.height(12.dp))

                // 1. Latency Breakdown Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Average Latency by Command Type",
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Fast Local Path:", fontSize = 11.sp, color = CyberTextSecondary)
                            Text("${report.latencyMetrics.avgFastPathLatencyMs} ms", fontSize = 11.sp, color = NeonEmerald, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Light Model (Intent/Query):", fontSize = 11.sp, color = CyberTextSecondary)
                            Text("${report.latencyMetrics.avgLightModelLatencyMs} ms", fontSize = 11.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Heavy Model (Plan/Code):", fontSize = 11.sp, color = CyberTextSecondary)
                            Text("${report.latencyMetrics.avgHeavyModelLatencyMs} ms", fontSize = 11.sp, color = NeonAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Daily Cost & Budget Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AttachMoney, contentDescription = null, tint = NeonEmerald)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Daily Cost & API Budget",
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Today's Cost: $${String.format("%.4f", report.dailyCostUsd)} / $${String.format("%.2f", report.budgetLimitUsd)} Limit",
                            color = NeonEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (report.isBudgetExhausted) "Status: BUDGET EXHAUSTED (Fallback Active)" else "Status: Active (Local fallback ready)",
                            color = if (report.isBudgetExhausted) Color(0xFFFF5252) else CyberTextMuted,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. Top 20 LLM Commands List
                Text(
                    text = "Top LLM Commands (Fast-Path Candidates):",
                    color = CyberTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(report.topLlmCandidatesForLocalFastPath) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF101622)),
                            border = BorderStroke(1.dp, Color(0xFF233044))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.prompt, color = CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Response: ${item.responseText}", color = CyberTextMuted, fontSize = 10.sp, maxLines = 1)
                                }
                                Text("${item.frequencyCount}x", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
