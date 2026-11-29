package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiEvolutionReportData
import com.example.data.model.EvolutionMutation
import com.example.ui.theme.*

/**
 * Interactive Neural Card displaying AI Self-Evolution cycles,
 * benchmarked metrics, and Keep/Revert decisions across all 3 pillars:
 * 1. Self-Editing Scaffolding & Control Loops
 * 2. Neural Architecture Search / AutoML (AlphaEvolve)
 * 3. Self-Play & Constitutional AI Fine-Tuning (RLAIF)
 */
@Composable
fun AiSelfEvolutionCard(
    report: AiEvolutionReportData,
    onRerunCycle: () -> Unit = {},
    onResetBaseline: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("ai_self_evolution_card"),
        shape = RoundedCornerShape(16.dp),
        color = CyberDarkSurface.copy(alpha = 0.95f),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(NeonCyan, NeonPurple, NeonEmerald))
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(NeonPurple.copy(alpha = 0.2f), CircleShape)
                            .border(1.dp, NeonPurple, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Self Evolution",
                            tint = NeonPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "AI RECURSIVE SELF-EVOLUTION",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${report.currentAiVersion} ➔ ${report.nextAiVersion} • Cycle ${report.cycleId}",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NeonBadge(
                        text = "+${String.format("%.1f", report.overallImprovementPercent * 100)}% NET",
                        color = NeonEmerald
                    )
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Details",
                            tint = CyberTextMuted
                        )
                    }
                }
            }

            // Summary Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = CyberBlack.copy(alpha = 0.6f),
                border = BorderStroke(0.5.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = report.summary,
                        color = CyberTextPrimary,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 14.sp
                    )
                }
            }

            // Expanded Mutations & Benchmarks Breakdown
            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TRIALS, METRIC BENCHMARKS & VERIFIED DECISIONS:",
                        color = CyberTextMuted,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    report.mutations.forEach { mutation ->
                        MutationItemView(mutation = mutation)
                    }

                    // Action Controls: Re-run evolution trial or rollback to baseline
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRerunCycle,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonPurple.copy(alpha = 0.25f),
                                contentColor = NeonPurple
                            ),
                            border = BorderStroke(1.dp, NeonPurple),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("rerun_evolution_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "TRIGGER NEXT CYCLE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        OutlinedButton(
                            onClick = onResetBaseline,
                            border = BorderStroke(1.dp, CyberCardBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("reset_baseline_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Undo,
                                contentDescription = null,
                                tint = CyberTextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "RESET TO BASELINE",
                                color = CyberTextMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MutationItemView(mutation: EvolutionMutation) {
    val isKept = mutation.decision == "KEPT"
    val accentColor = if (isKept) NeonEmerald else NeonCoral
    val scoreDelta = mutation.candidateScore - mutation.baselineScore

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = CyberBlack.copy(alpha = 0.45f),
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = if (isKept) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = mutation.targetComponent,
                        color = CyberTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                NeonBadge(
                    text = "${mutation.decision}: ${if (scoreDelta >= 0) "+" else ""}${String.format("%.1f", scoreDelta)}%",
                    color = accentColor
                )
            }

            Text(
                text = mutation.description,
                color = CyberTextSecondary,
                fontSize = 10.sp,
                lineHeight = 13.sp
            )

            // Diff preview box
            if (mutation.diffPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = CyberDarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mutation.diffPreview,
                        color = NeonCyan.copy(alpha = 0.9f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }

            // Benchmark Metric Progress & Reason
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${mutation.metricName}: ${mutation.baselineScore}% ➔ ${mutation.candidateScore}%",
                    color = CyberTextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = mutation.reasoning.take(45) + if (mutation.reasoning.length > 45) "..." else "",
                    color = accentColor.copy(alpha = 0.8f),
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
