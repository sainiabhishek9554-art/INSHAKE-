package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.max.core.MaxEngine
import com.example.system.max.core.MaxToolRegistry
import com.example.system.max.permissions.MaxPermissionItem
import com.example.system.max.permissions.MaxPermissionManager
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
 * MAX AI Voice Assistant Dashboard Card.
 * Displays real-time engine telemetry, sub-second fast-path status, multilingual test triggers,
 * and 1-tap exact Android settings permission launchers.
 */
@Composable
fun MaxDashboardCard(
    maxEngine: MaxEngine,
    onTestCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val engineState by maxEngine.engineState.collectAsState()
    var permissionSnapshot by remember { mutableStateOf(MaxPermissionManager.getSnapshot(context)) }
    var isPermissionsExpanded by remember { mutableStateOf(!permissionSnapshot.isFullyConfigured) }
    var isToolsExpanded by remember { mutableStateOf(false) }
    var showAuditLogDialog by remember { mutableStateOf(false) }
    var showOemOnboardingDialog by remember { mutableStateOf(false) }
    var showIntelligenceDialog by remember { mutableStateOf(false) }
    var showPerformanceReportDialog by remember { mutableStateOf(false) }
    var showEvalDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDistributionDialog by remember { mutableStateOf(false) }
    var showReceptionistSettingsDialog by remember { mutableStateOf(false) }
    var showVoiceStudioDialog by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "MaxPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MaxPulseAlpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("max_assistant_dashboard_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header: MAX Identity + Pulse + Status Badge + Kill Switch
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
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                if (engineState.isExecuting) NeonCyan.copy(alpha = pulseAlpha)
                                else if (permissionSnapshot.isFullyConfigured) NeonEmerald
                                else NeonAmber
                            )
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "MAX",
                                color = NeonEmerald,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.5.sp
                            )
                            Surface(
                                color = NeonPurple.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "ADVANCED VOICE COPILOT",
                                    color = NeonPurple,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Telecom Control • App Driving • Sub-Second Fast Path",
                            color = CyberTextMuted,
                            fontSize = 9.5.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Voice Experience Studio Button (Phase 5)
                    Button(
                        onClick = { showVoiceStudioDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.2f),
                            contentColor = NeonEmerald
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonEmerald),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_voice_studio_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Studio",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("VOICE STUDIO", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Action Audit Log Ledger Button
                    Button(
                        onClick = { showAuditLogDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.2f),
                            contentColor = NeonCyan
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_audit_log_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Action Audit Log",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AUDIT LOG", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // OEM Battery Saver Onboarding Button
                    Button(
                        onClick = { showOemOnboardingDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber.copy(alpha = 0.2f),
                            contentColor = NeonAmber
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonAmber),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_oem_fix_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "OEM Battery Settings",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OEM FIX", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Intelligence & Memory Button
                    Button(
                        onClick = { showIntelligenceDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonPurple.copy(alpha = 0.2f),
                            contentColor = NeonPurple
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonPurple),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_memory_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "Memory & Routines",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("MEMORY", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Cost & Speed Telemetry Report Button
                    Button(
                        onClick = { showPerformanceReportDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.2f),
                            contentColor = NeonCyan
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_report_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "Cost & Speed Report",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("REPORT", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // 100-Case Eval Harness Button
                    Button(
                        onClick = { showEvalDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.2f),
                            contentColor = NeonEmerald
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonEmerald),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_eval_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = "Eval Harness",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("EVAL 100", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Privacy & Data Control Button
                    Button(
                        onClick = { showPrivacyDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF9C27B0).copy(alpha = 0.25f),
                            contentColor = Color(0xFFE040FB)
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(0xFFE040FB)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_privacy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = "Privacy Ledger",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PRIVACY", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Distribution & Release Button
                    Button(
                        onClick = { showDistributionDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.25f),
                            contentColor = NeonEmerald
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonEmerald),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_release_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Android,
                            contentDescription = "Distribution & Release",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RELEASE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Call Receptionist Settings Button
                    Button(
                        onClick = { showReceptionistSettingsDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.25f),
                            contentColor = NeonCyan
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_recept_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneCallback,
                            contentDescription = "Call Receptionist",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RECEPT", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    // Emergency Kill Switch
                    Button(
                        onClick = { maxEngine.triggerEmergencyKillSwitch() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCoral.copy(alpha = 0.25f),
                            contentColor = NeonCoral
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCoral),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("max_kill_switch_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Emergency Kill Switch",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("KILL SWITCH", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            // 2. Telemetry Banner: Fast-Path Benchmarks & Current State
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Text("Fast Path Latency:", color = CyberTextSecondary, fontSize = 10.sp)
                            Text(
                                text = if (engineState.lastLatencyMs > 0) "${engineState.lastLatencyMs}ms" else "< 10ms",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Speed, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                            Text("Last Routing:", color = CyberTextSecondary, fontSize = 10.sp)
                            Text(
                                text = engineState.lastExecutionPath,
                                color = NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (permissionSnapshot.isFullyConfigured) NeonEmerald.copy(alpha = 0.15f) else NeonAmber.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, if (permissionSnapshot.isFullyConfigured) NeonEmerald else NeonAmber)
                    ) {
                        Text(
                            text = if (permissionSnapshot.isFullyConfigured) "ALL READY" else "${permissionSnapshot.grantedCount}/${permissionSnapshot.totalRequired} PERMS",
                            color = if (permissionSnapshot.isFullyConfigured) NeonEmerald else NeonAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 3. Fast-Path Multilingual Voice Chips (Hindi, English, Hinglish)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "⚡ MULTILINGUAL FAST-PATH SAMPLES (TEST UNDER 1s)",
                    color = NeonCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val samples = listOf(
                        "Show audit log" to "🛡️ Action Audit Log",
                        "What color shirt am I wearing" to "👁️ Vision (Eyes)",
                        "Generate image of a futuristic neon sports car" to "🎨 Generate Image",
                        "Write code for an expense tracker" to "💻 AI Coder",
                        "Turn on ai receptionist" to "📞 AI Receptionist ON",
                        "Turn off ai receptionist" to "📵 AI Receptionist OFF",
                        "Focus mode" to "🎯 Focus Mode",
                        "Stop focus mode" to "🔓 Stop Focus",
                        "Screen time report" to "📊 Screen Time",
                        "Send my last screenshot on WhatsApp" to "📸 Send Screenshot",
                        "Voice status" to "🎙️ Voice Status",
                        "Enable voice lock" to "🔒 Voice-Lock ON",
                        "Disable voice lock" to "🔓 Voice-Lock OFF",
                        "Speak faster" to "⚡ Speak Faster",
                        "Speak slower" to "🐢 Speak Slower",
                        "Read screen" to "📱 Read Screen",
                        "Scroll down" to "⬇️ Scroll Down",
                        "Scroll up" to "⬆️ Scroll Up",
                        "Like post" to "❤️ Like Post",
                        "Torch on karo" to "🔦 Torch ON",
                        "Torch off karo" to "🔦 Torch OFF",
                        "Call Rahul" to "📞 Call Rahul",
                        "Pick up" to "📲 Answer Call",
                        "Reject call" to "📵 Reject Call",
                        "Speaker on" to "🔊 Speaker ON",
                        "Volume badhao" to "🔊 Volume +",
                        "Summarize notifications" to "📬 Notification Summary",
                        "Clear spam" to "🧹 Dismiss Spam",
                        "Open Instagram" to "📸 Open Insta",
                        "WhatsApp kholo" to "💬 Open WhatsApp",
                        "Time kya hua hai" to "🕒 Check Time",
                        "Battery kitni hai" to "🔋 Battery Level",
                        "Cancel automation" to "🛑 Cancel Loop",
                        "Stop all" to "🛑 Kill Switch"
                    )
                    items(samples) { (cmd, label) ->
                        Surface(
                            onClick = { onTestCommand(cmd) },
                            shape = RoundedCornerShape(6.dp),
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = label,
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 4. Exact Settings Permission Matrix (Toggleable)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(15.dp))
                            Text(
                                text = "EXACT SETTINGS PERMISSION MATRIX",
                                color = CyberTextPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (isPermissionsExpanded) "COLLAPSE ▲" else "EXPAND ▼",
                            color = NeonEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable {
                                permissionSnapshot = MaxPermissionManager.getSnapshot(context)
                                isPermissionsExpanded = !isPermissionsExpanded
                            }
                        )
                    }

                    AnimatedVisibility(visible = isPermissionsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            permissionSnapshot.items.forEach { item ->
                                MaxPermissionRow(
                                    item = item,
                                    onGrantClick = {
                                        MaxPermissionManager.openExactSettings(context, item)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5. Registered Tools Explorer
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Widgets, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(15.dp))
                            Text(
                                text = "REGISTERED MAX TOOLS (${MaxToolRegistry.getAllTools().size})",
                                color = CyberTextPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (isToolsExpanded) "HIDE ▲" else "SHOW ▼",
                            color = NeonPurple,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable { isToolsExpanded = !isToolsExpanded }
                        )
                    }

                    AnimatedVisibility(visible = isToolsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (MaxToolRegistry.getAllTools().isEmpty()) {
                                Text(
                                    text = "Tools dynamically registered: Telecom, AppControl, Notification, ScreenActions.",
                                    color = CyberTextMuted,
                                    fontSize = 9.5.sp
                                )
                            } else {
                                MaxToolRegistry.getAllTools().forEach { tool ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tool.name, color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        Text(tool.riskLevel.levelName, color = if (tool.requiresConfirmation) NeonCoral else NeonEmerald, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAuditLogDialog) {
        MaxAuditLogDialog(
            phoneController = maxEngine.phoneController,
            onDismissRequest = { showAuditLogDialog = false }
        )
    }

    if (showOemOnboardingDialog) {
        MaxOemBatteryOnboardingDialog(
            onDismissRequest = { showOemOnboardingDialog = false }
        )
    }

    if (showIntelligenceDialog) {
        MaxIntelligenceDialog(
            maxEngine = maxEngine,
            onDismissRequest = { showIntelligenceDialog = false }
        )
    }

    if (showPerformanceReportDialog) {
        MaxPerformanceReportDialog(
            onDismissRequest = { showPerformanceReportDialog = false }
        )
    }

    if (showEvalDialog) {
        MaxEvalHarnessDialog(
            maxEngine = maxEngine,
            onDismissRequest = { showEvalDialog = false }
        )
    }

    if (showPrivacyDialog) {
        MaxPrivacyDataScreen(
            onDismissRequest = { showPrivacyDialog = false }
        )
    }

    if (showDistributionDialog) {
        MaxDistributionChecklistDialog(
            onDismissRequest = { showDistributionDialog = false }
        )
    }

    if (showReceptionistSettingsDialog) {
        MaxReceptionistSettingsDialog(
            onDismissRequest = { showReceptionistSettingsDialog = false }
        )
    }

    if (showVoiceStudioDialog) {
        MaxVoiceExperienceDialog(
            maxEngine = maxEngine,
            onDismissRequest = { showVoiceStudioDialog = false }
        )
    }
}

@Composable
private fun MaxPermissionRow(
    item: MaxPermissionItem,
    onGrantClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (item.isGranted) NeonEmerald.copy(alpha = 0.06f) else NeonAmber.copy(alpha = 0.08f))
            .border(1.dp, if (item.isGranted) NeonEmerald.copy(alpha = 0.3f) else NeonAmber.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = if (item.isGranted) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (item.isGranted) NeonEmerald else NeonAmber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = item.category.title,
                    color = CyberTextPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = item.category.description,
                color = CyberTextMuted,
                fontSize = 9.sp,
                maxLines = 1
            )
        }

        if (!item.isGranted) {
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.height(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("GRANT", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, tint = Color.Black, modifier = Modifier.size(10.dp))
                }
            }
        } else {
            Text("GRANTED", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}
