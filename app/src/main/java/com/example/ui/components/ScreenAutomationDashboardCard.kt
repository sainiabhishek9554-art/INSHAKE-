package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.social.AutomationStep
import com.example.system.social.AutomationStepStatus
import com.example.system.social.ScreenAutomationTaskState
import com.example.system.social.ScreenAutomationTracker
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

/**
 * Live Dashboard Component for ScreenAutomationService.
 * Displays real-time step execution status ('Success', 'Failed', 'Waiting', 'Running', 'Cancelled'),
 * latency metrics, target payload, and provides an immediate 'Cancel All' emergency stop button.
 */
@Composable
fun ScreenAutomationDashboardCard(
    modifier: Modifier = Modifier,
    onCancelAll: () -> Unit = { ScreenAutomationTracker.cancelAllAutomations() },
    onDismiss: () -> Unit = { ScreenAutomationTracker.clearCurrentTask() }
) {
    val currentTask by ScreenAutomationTracker.currentTaskState.collectAsState()
    val isAccessibilityActive by com.example.system.InshakeAccessibilityService.isServiceActive.collectAsState()

    // Pulse animation for active running state
    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    val task = currentTask

    val borderColor = when (task?.overallStatus) {
        AutomationStepStatus.RUNNING -> NeonCyan
        AutomationStepStatus.SUCCESS -> NeonEmerald
        AutomationStepStatus.FAILED -> NeonCoral
        AutomationStepStatus.CANCELLED -> NeonAmber
        else -> if (isAccessibilityActive) NeonEmerald.copy(alpha = 0.6f) else NeonAmber.copy(alpha = 0.5f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("screen_automation_dashboard_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Dashboard Header: Title + Live Status Pill + Emergency Cancel Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (task?.isRunning == true) NeonCyan.copy(alpha = pulseAlpha)
                                else if (task?.overallStatus == AutomationStepStatus.SUCCESS) NeonEmerald
                                else if (task?.overallStatus == AutomationStepStatus.FAILED) NeonCoral
                                else if (isAccessibilityActive) NeonEmerald
                                else NeonAmber
                            )
                    )
                    Column {
                        Text(
                            text = "AUTOMATION DASHBOARD",
                            color = CyberTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isAccessibilityActive) "ScreenAutomationService: ACTIVE" else "ScreenAutomationService: STANDBY",
                            color = if (isAccessibilityActive) NeonEmerald else NeonAmber,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Status Badge
                    val statusText = when (task?.overallStatus) {
                        AutomationStepStatus.RUNNING -> "RUNNING"
                        AutomationStepStatus.SUCCESS -> "SUCCESS"
                        AutomationStepStatus.FAILED -> "FAILED"
                        AutomationStepStatus.CANCELLED -> "CANCELLED"
                        AutomationStepStatus.WAITING -> "WAITING"
                        null -> if (isAccessibilityActive) "READY" else "DISABLED"
                    }

                    val statusBg = when (task?.overallStatus) {
                        AutomationStepStatus.RUNNING -> NeonCyan.copy(alpha = 0.2f)
                        AutomationStepStatus.SUCCESS -> NeonEmerald.copy(alpha = 0.2f)
                        AutomationStepStatus.FAILED -> NeonCoral.copy(alpha = 0.2f)
                        AutomationStepStatus.CANCELLED -> NeonAmber.copy(alpha = 0.2f)
                        else -> CyberDarkSurface
                    }

                    val statusColor = when (task?.overallStatus) {
                        AutomationStepStatus.RUNNING -> NeonCyan
                        AutomationStepStatus.SUCCESS -> NeonEmerald
                        AutomationStepStatus.FAILED -> NeonCoral
                        AutomationStepStatus.CANCELLED -> NeonAmber
                        else -> CyberTextMuted
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = statusBg,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Emergency "Cancel All" Button
                    Button(
                        onClick = onCancelAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (task?.isRunning == true) NeonCoral else NeonCoral.copy(alpha = 0.2f),
                            contentColor = if (task?.isRunning == true) Color.White else NeonCoral
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCoral),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("emergency_cancel_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Cancel All",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CANCEL ALL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // 2. Active Task Summary & Target Payload
            if (task != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = NeonPurple.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = task.app.uppercase(),
                                        color = NeonPurple,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = task.action.uppercase(),
                                        color = NeonCyan,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (!task.isRunning) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = CyberTextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        if (!task.target.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Target: ", color = CyberTextMuted, fontSize = 10.sp)
                                Text(task.target, color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (!task.content.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Content: ", color = CyberTextMuted, fontSize = 10.sp)
                                Text(
                                    "\"${task.content}\"",
                                    color = NeonCyan,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Summary / Latency
                        if (task.summaryMessage.isNotBlank()) {
                            Text(
                                text = task.summaryMessage,
                                color = when (task.overallStatus) {
                                    AutomationStepStatus.SUCCESS -> NeonEmerald
                                    AutomationStepStatus.FAILED -> NeonCoral
                                    AutomationStepStatus.CANCELLED -> NeonAmber
                                    else -> CyberTextSecondary
                                },
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // 3. Step-by-Step Progress Timeline
                if (task.steps.isNotEmpty()) {
                    val completedCount = task.steps.count { it.status == AutomationStepStatus.SUCCESS }
                    val totalCount = task.steps.size
                    val progressFraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AUTOMATION PIPELINE STEPS",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "$completedCount of $totalCount Completed",
                                color = NeonCyan,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = when (task.overallStatus) {
                                AutomationStepStatus.SUCCESS -> NeonEmerald
                                AutomationStepStatus.FAILED -> NeonCoral
                                AutomationStepStatus.CANCELLED -> NeonAmber
                                else -> NeonCyan
                            },
                            trackColor = CyberDarkSurface
                        )

                        // Steps List
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            task.steps.forEach { step ->
                                AutomationStepRow(step = step)
                            }
                        }
                    }
                }
            } else {
                // Idle Standby State
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = null,
                                tint = CyberTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "No active automation running. Ready for voice/text commands.",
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

/**
 * Individual step item displaying 'Success', 'Failed', 'Waiting', 'Running', or 'Cancelled' state.
 */
@Composable
private fun AutomationStepRow(step: AutomationStep) {
    val statusColor = when (step.status) {
        AutomationStepStatus.SUCCESS -> NeonEmerald
        AutomationStepStatus.RUNNING -> NeonCyan
        AutomationStepStatus.FAILED -> NeonCoral
        AutomationStepStatus.CANCELLED -> NeonAmber
        AutomationStepStatus.WAITING -> CyberTextMuted
    }

    val statusIcon = when (step.status) {
        AutomationStepStatus.SUCCESS -> Icons.Default.CheckCircle
        AutomationStepStatus.RUNNING -> Icons.Default.Sync
        AutomationStepStatus.FAILED -> Icons.Default.Error
        AutomationStepStatus.CANCELLED -> Icons.Default.Block
        AutomationStepStatus.WAITING -> Icons.Default.HourglassEmpty
    }

    val statusLabel = when (step.status) {
        AutomationStepStatus.SUCCESS -> if (step.durationMs > 0) "Success (${step.durationMs}ms)" else "Success"
        AutomationStepStatus.RUNNING -> "In Progress"
        AutomationStepStatus.FAILED -> "Failed"
        AutomationStepStatus.CANCELLED -> "Cancelled"
        AutomationStepStatus.WAITING -> "Waiting"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (step.status == AutomationStepStatus.RUNNING) NeonCyan.copy(alpha = 0.08f)
                else CyberDarkSurface.copy(alpha = 0.6f)
            )
            .border(
                1.dp,
                if (step.status == AutomationStepStatus.RUNNING) NeonCyan.copy(alpha = 0.3f) else Color.Transparent,
                RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Step Number Badge
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                modifier = Modifier.size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${step.index + 1}",
                        color = statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Column {
                Text(
                    text = step.title,
                    color = if (step.status == AutomationStepStatus.WAITING) CyberTextMuted else CyberTextPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = if (step.status == AutomationStepStatus.RUNNING) FontWeight.Bold else FontWeight.Medium
                )
                if (step.description.isNotBlank() && step.status == AutomationStepStatus.RUNNING) {
                    Text(
                        text = step.description,
                        color = CyberTextSecondary,
                        fontSize = 9.sp
                    )
                }
                if (step.errorMessage != null && step.status == AutomationStepStatus.FAILED) {
                    Text(
                        text = step.errorMessage,
                        color = NeonCoral,
                        fontSize = 9.sp
                    )
                }
            }
        }

        // Status Badge / Icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (step.status == AutomationStepStatus.RUNNING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = NeonCyan
                )
            } else {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = statusLabel,
                    tint = statusColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = statusLabel,
                color = statusColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
