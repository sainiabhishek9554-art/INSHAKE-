package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InshakeViewModel
import com.example.ui.components.MaxDashboardCard
import com.example.ui.components.ScreenAutomationDashboardCard
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * MAX Module Screen: Comprehensive Control Center for MAX Voice Copilot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaxModuleScreen(
    viewModel: InshakeViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var commandInput by remember { mutableStateOf("") }
    val maxEngineState by viewModel.maxEngine.engineState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "MAX VOICE COPILOT",
                            color = NeonEmerald,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Phase 1: Architecture • Fast-Path • Permission Broker",
                            color = CyberTextMuted,
                            fontSize = 9.5.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonEmerald
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberDarkSurface
                )
            )
        },
        containerColor = CyberBlack,
        modifier = modifier.fillMaxSize().testTag("max_module_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // 1. MAX Core Telemetry & Fast-Path Dashboard
            item {
                MaxDashboardCard(
                    maxEngine = viewModel.maxEngine,
                    onTestCommand = { cmd ->
                        viewModel.handleMaxCommand(cmd)
                    }
                )
            }

            // 2. Interactive Voice & Text Command Console
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyberCardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🎙️ INTERACTIVE MAX CONSOLE (HINDI / ENGLISH / HINGLISH)",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        OutlinedTextField(
                            value = commandInput,
                            onValueChange = { commandInput = it },
                            placeholder = {
                                Text(
                                    "Try: 'Torch on karo', 'Call Rahul', 'Open WhatsApp'...",
                                    color = CyberTextMuted,
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedContainerColor = CyberDarkSurface,
                                unfocusedContainerColor = CyberDarkSurface
                            ),
                            shape = RoundedCornerShape(8.dp),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (commandInput.isNotBlank()) {
                                            viewModel.handleMaxCommand(commandInput)
                                            commandInput = ""
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = "Send Command",
                                        tint = NeonCyan
                                    )
                                }
                            }
                        )

                        // Output console stream
                        if (maxEngineState.lastSpeechReply.isNotBlank() || maxEngineState.lastPrompt.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CyberDarkSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "LAST COMMAND: \"${maxEngineState.lastPrompt}\"",
                                        color = CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "MAX REPLY: \"${maxEngineState.lastSpeechReply}\"",
                                        color = NeonEmerald,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "⚡ Executed via ${maxEngineState.lastExecutionPath} in ${maxEngineState.lastLatencyMs}ms",
                                        color = NeonCyan,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Screen Automation Live Status Card
            item {
                ScreenAutomationDashboardCard(
                    onCancelAll = { viewModel.cancelAllScreenAutomations() }
                )
            }
        }
    }
}
