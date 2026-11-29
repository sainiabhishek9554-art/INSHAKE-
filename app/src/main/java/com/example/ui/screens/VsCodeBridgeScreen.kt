package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.TerminalLogItem
import com.example.system.UsbConnectionState
import com.example.system.UsbVsCodeBridge
import com.example.ui.InshakeViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VsCodeBridgeScreen(
    viewModel: InshakeViewModel,
    onBackPress: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val connectionState by UsbVsCodeBridge.connectionState.collectAsState()
    val targetHost by UsbVsCodeBridge.targetHost.collectAsState()
    val targetPort by UsbVsCodeBridge.targetPort.collectAsState()
    val requireUserPermission by UsbVsCodeBridge.requireUserPermission.collectAsState()
    val pendingAction by UsbVsCodeBridge.pendingAction.collectAsState()
    val activeFile by UsbVsCodeBridge.activeFile.collectAsState()
    val terminalLogs by UsbVsCodeBridge.terminalLogs.collectAsState()

    var hostInput by remember { mutableStateOf(targetHost) }
    var portInput by remember { mutableStateOf(targetPort.toString()) }
    var editableCode by remember(activeFile.fullContent) { mutableStateOf(activeFile.fullContent) }
    var aiRefactorPrompt by remember { mutableStateOf("") }
    var aiAppPrompt by remember { mutableStateOf("") }
    var pcTerminalInput by remember { mutableStateOf("npm start") }
    var isGeneratingAiCode by remember { mutableStateOf(false) }
    var isGeneratingApp by remember { mutableStateOf(false) }
    var showCompanionSetupSheet by remember { mutableStateOf(false) }

    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        UsbVsCodeBridge.checkUsbStatus(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF06B6D4).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFF06B6D4), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Usb,
                                contentDescription = "USB VS Code",
                                tint = Color(0xFF06B6D4),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "USB CYBERBRIDGE",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "VS CODE REMOTE & PC TERMINAL AI",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackPress) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCompanionSetupSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Setup PC Host",
                            tint = Color(0xFF38BDF8)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B0F19)
                )
            )
        },
        containerColor = Color(0xFF0B0F19)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. USB Connection Header Banner
            val latencyMs by UsbVsCodeBridge.latencyMs.collectAsState()
            val connectionError by UsbVsCodeBridge.connectionError.collectAsState()

            UsbConnectionHeaderCard(
                connectionState = connectionState,
                latencyMs = latencyMs,
                connectionError = connectionError,
                requirePermission = requireUserPermission,
                onPermissionToggle = { UsbVsCodeBridge.setRequireUserPermission(it) },
                hostInput = hostInput,
                portInput = portInput,
                onHostChange = { hostInput = it },
                onPortChange = { portInput = it },
                onConnectClick = {
                    val portInt = portInput.toIntOrNull() ?: 8080
                    UsbVsCodeBridge.setHostAndPort(hostInput, portInt)
                    UsbVsCodeBridge.triggerUsbPermissionRequest()
                },
                onSimulatedClick = {
                    UsbVsCodeBridge.connectToPc(isSimulatedMode = true)
                },
                onDisconnectClick = {
                    UsbVsCodeBridge.disconnect()
                },
                onOpenSetupClick = {
                    showCompanionSetupSheet = true
                }
            )

            // 2. Master Permission Gate Banner (if pending action exists)
            AnimatedVisibility(
                visible = pendingAction != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                pendingAction?.let { pending ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Color(0xFFEAB308), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF422006))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Permission Gate",
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "MASTER PERMISSION GATE",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFACC15)
                                    )
                                    Text(
                                        text = "Grant INSHAKE AI permission to run on PC over USB?",
                                        fontSize = 11.sp,
                                        color = Color(0xFFFEF08A)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1C1204), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Text(pending.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(pending.description, fontSize = 11.sp, color = Color(0xFFCBD5E1), modifier = Modifier.padding(top = 4.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { UsbVsCodeBridge.denyPendingActionPermission() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF991B1B))
                                ) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("DENY", fontSize = 12.sp, color = Color.White)
                                }

                                Button(
                                    onClick = { UsbVsCodeBridge.grantPendingActionPermission() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                                ) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("GRANT PERMISSION", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 3. PC App & Website Autonomous Builder Module
            val activeProjectSpec by UsbVsCodeBridge.activeProjectSpec.collectAsState()
            var selectedTechStack by remember { mutableStateOf("React + Node.js Express") }
            var projectTitleInput by remember { mutableStateOf("MyCyberApp") }
            var projectVisionInput by remember { mutableStateOf("Fullstack E-Commerce Application with JWT authentication, product catalog grid, cart state, order checkout API, dark theme, and responsive UI") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF3B82F6).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AppShortcut,
                                contentDescription = "App Builder",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AUTONOMOUS PROJECT ARCHITECT ENGINE",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Full-Stack AI Builder • Multi-File Generator • Background PC Automation",
                                fontSize = 11.sp,
                                color = Color(0xFF93C5FD)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("1. Select Tech Stack:", fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    val techStacks = listOf(
                        "React + Node.js Express",
                        "Next.js 14 App Router",
                        "Python FastAPI + React",
                        "Electron Desktop GUI",
                        "Node.js REST Microservice"
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(techStacks) { stack ->
                            val isSelected = selectedTechStack == stack
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFF2563EB) else Color(0xFF1E293B))
                                    .border(1.dp, if (isSelected) Color(0xFF60A5FA) else Color(0xFF334155), RoundedCornerShape(8.dp))
                                    .clickable { selectedTechStack = stack }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stack,
                                    fontSize = 11.sp,
                                    color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = projectTitleInput,
                            onValueChange = { projectTitleInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Project / Folder Name", fontSize = 11.sp, color = Color(0xFF94A3B8)) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = Color.White),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF3B82F6),
                                unfocusedBorderColor = Color(0xFF1E3A8A),
                                focusedContainerColor = Color(0xFF0B1329),
                                unfocusedContainerColor = Color(0xFF0B1329)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("2. Describe Project Vision & Requirements:", fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = projectVisionInput,
                        onValueChange = { projectVisionInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        placeholder = {
                            Text(
                                "e.g. Describe everything about your project: frontend UI, backend endpoints, database schema, authentication, styling...",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = Color(0xFF1E3A8A),
                            focusedContainerColor = Color(0xFF0B1329),
                            unfocusedContainerColor = Color(0xFF0B1329)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (projectVisionInput.isBlank()) return@Button
                            isGeneratingApp = true
                            Toast.makeText(context, "🚀 Architecting full-stack project in background...", Toast.LENGTH_SHORT).show()

                            val promptToRun = """
                                You are a Principal Software Architect & Multi-File Code Generator.
                                The user wants to build a complete $selectedTechStack application named '$projectTitleInput'.
                                User Requirements: "$projectVisionInput".
                                
                                Generate a complete, working multi-file project with FULL code implementation (no placeholders, no ellipses, no truncated lines).
                                
                                Return ONLY valid JSON with this EXACT key structure:
                                {
                                  "appName": "$projectTitleInput",
                                  "appType": "$selectedTechStack",
                                  "description": "$projectVisionInput",
                                  "files": {
                                    "package.json": "{ ... }",
                                    "server.js": "const express = require('express')...",
                                    "src/App.jsx": "import React from 'react'...",
                                    "src/components/Header.jsx": "export default function Header()...",
                                    "src/routes/api.js": "...",
                                    "README.md": "# $projectTitleInput"
                                  }
                                }
                            """.trimIndent()

                            viewModel.askGeminiDirectly(
                                userPrompt = promptToRun,
                                onSuccess = { aiResult: String ->
                                    isGeneratingApp = false
                                    val filesMap = parseAiFilesJson(aiResult, projectTitleInput, selectedTechStack, projectVisionInput)
                                    UsbVsCodeBridge.startBackgroundAutonomousProjectBuild(
                                        projectTitle = projectTitleInput,
                                        techStack = selectedTechStack,
                                        description = projectVisionInput,
                                        filesMap = filesMap
                                    )
                                },
                                onError = { _ ->
                                    isGeneratingApp = false
                                    val fallbackMap = getFallbackMultiFileApp(projectTitleInput, selectedTechStack, projectVisionInput)
                                    UsbVsCodeBridge.startBackgroundAutonomousProjectBuild(
                                        projectTitle = projectTitleInput,
                                        techStack = selectedTechStack,
                                        description = projectVisionInput,
                                        filesMap = fallbackMap
                                    )
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        enabled = !isGeneratingApp
                    ) {
                        if (isGeneratingApp) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Architecting Multi-File Project...", fontSize = 12.sp, color = Color.White)
                        } else {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("⚡ BUILD FULL PROJECT ON PC (BACKGROUND)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    // 3B. Active Autonomous Build Progress Card (if running or complete)
                    activeProjectSpec?.let { spec ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF10B981), RoundedCornerShape(12.dp)),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF062016))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "⚙️ BUILDER HUD: ${spec.title}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${spec.techStack} • ${spec.generatedFiles.size} Files",
                                            fontSize = 10.sp,
                                            color = Color(0xFFA7F3D0)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (spec.status == com.example.system.AutonomousBuildStatus.COMPLETE)
                                                    Color(0xFF059669)
                                                else Color(0xFF1E3A8A)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = spec.status.name,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { spec.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = Color(0xFF34D399),
                                    trackColor = Color(0xFF064E3B)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = spec.statusMessage,
                                    fontSize = 11.sp,
                                    color = Color(0xFFE0E7FF),
                                    fontWeight = FontWeight.Medium
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF022C22), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Column {
                                        Text("📱 BACKGROUND EXECUTION ACTIVE:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                                        Text("You can leave this tab or use your phone freely. The builder engine continues creating all files & running PC commands autonomously.", fontSize = 10.sp, color = Color(0xFF91E7C7), lineHeight = 14.sp)
                                    }
                                }

                                if (spec.generatedFiles.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("📁 Generated Files Tree (${spec.generatedFiles.size}):", fontSize = 11.sp, color = Color(0xFFA7F3D0), fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(spec.generatedFiles.keys.toList()) { filePath ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF065F46))
                                                    .border(1.dp, Color(0xFF10B981), RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val content = spec.generatedFiles[filePath] ?: ""
                                                        UsbVsCodeBridge.updateActiveCodeContent(content)
                                                        editableCode = content
                                                        Toast.makeText(context, "Loaded $filePath into VS Code Inspector", Toast.LENGTH_SHORT).show()
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(filePath, fontSize = 10.sp, color = Color.White, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }

                                if (spec.status == com.example.system.AutonomousBuildStatus.COMPLETE) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            UsbVsCodeBridge.launchPcApplication("Chrome Preview", "start chrome ${spec.previewUrl}")
                                            Toast.makeText(context, "Launched Chrome preview on PC at ${spec.previewUrl}", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                                    ) {
                                        Icon(imageVector = Icons.Default.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("🌐 LAUNCH PC PREVIEW (${spec.previewUrl})", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. PC Application Launcher Toolbar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF062016))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("🚀 PC Application Quick Launcher", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Launch installed PC developer software over USB", fontSize = 11.sp, color = Color(0xFF6EE7B7))

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            LaunchAppChip("💻 VS Code") { UsbVsCodeBridge.launchPcApplication("Visual Studio Code", "code .") }
                        }
                        item {
                            LaunchAppChip("🟩 Node.js") { UsbVsCodeBridge.launchPcApplication("Node.js CLI", "node -v") }
                        }
                        item {
                            LaunchAppChip("⚡ Electron") { UsbVsCodeBridge.launchPcApplication("Electron Runtime", "npx electron .") }
                        }
                        item {
                            LaunchAppChip("🌐 Chrome") { UsbVsCodeBridge.launchPcApplication("Google Chrome", "start chrome https://localhost:3000") }
                        }
                        item {
                            LaunchAppChip("🐙 Git") { UsbVsCodeBridge.launchPcApplication("Git CLI", "git status") }
                        }
                        item {
                            LaunchAppChip("🖥️ Terminal") { UsbVsCodeBridge.launchPcApplication("PC Terminal", "cmd.exe /c start") }
                        }
                    }
                }
            }

            // 2. Active PC VS Code Workspace Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "Active File",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = activeFile.fileName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0F172A))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${activeFile.totalLines} lines • ${activeFile.languageId}",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Code Editor Box
                    OutlinedTextField(
                        value = editableCode,
                        onValueChange = {
                            editableCode = it
                            UsbVsCodeBridge.updateActiveCodeContent(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color(0xFF030712), RoundedCornerShape(12.dp)),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0)
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF06B6D4),
                            unfocusedBorderColor = Color(0xFF1E293B),
                            cursorColor = Color(0xFF06B6D4)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                UsbVsCodeBridge.fetchActiveVsCodeFile()
                                editableCode = UsbVsCodeBridge.activeFile.value.fullContent
                                Toast.makeText(context, "Fetched active VS Code file", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFF38BDF8)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fetch PC Code", fontSize = 12.sp, color = Color.White)
                        }

                        Button(
                            onClick = {
                                UsbVsCodeBridge.injectCodeToVsCode(editableCode)
                                Toast.makeText(context, "Code injected into PC VS Code!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inject to PC", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }

            // 3. INSHAKE AI Code Assistant Bar over USB
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF150D2A))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Refactor",
                            tint = Color(0xFFC084FC),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "INSHAKE AI PC REFACTORER",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Refactor PC VS Code file over USB in real-time",
                                fontSize = 11.sp,
                                color = Color(0xFFD8B4FE)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = aiRefactorPrompt,
                        onValueChange = { aiRefactorPrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "e.g. Refactor this file to TypeScript clean architecture with error handling...",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFC084FC),
                            unfocusedBorderColor = Color(0xFF3B0764),
                            focusedContainerColor = Color(0xFF0F0A1F),
                            unfocusedContainerColor = Color(0xFF0F0A1F)
                        ),
                        trailingIcon = {
                            if (isGeneratingAiCode) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color(0xFFC084FC),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                IconButton(
                                    onClick = {
                                        if (aiRefactorPrompt.isBlank()) return@IconButton
                                        isGeneratingAiCode = true
                                        val promptToRun = "Refactor the following code according to this instruction: '$aiRefactorPrompt'. Return ONLY the refactored full code with no markdown backticks:\n\n$editableCode"

                                        viewModel.askGeminiDirectly(
                                            userPrompt = promptToRun,
                                            onSuccess = { aiResult: String ->
                                                isGeneratingAiCode = false
                                                val cleanResult = aiResult.replace("```typescript", "")
                                                    .replace("```javascript", "")
                                                    .replace("```kotlin", "")
                                                    .replace("```python", "")
                                                    .replace("```", "")
                                                    .trim()
                                                editableCode = cleanResult
                                                UsbVsCodeBridge.injectCodeToVsCode(cleanResult)
                                                aiRefactorPrompt = ""
                                                Toast.makeText(context, "AI Refactor complete & injected to PC!", Toast.LENGTH_LONG).show()
                                            },
                                            onError = { err: String ->
                                                isGeneratingAiCode = false
                                                Toast.makeText(context, "AI Refactor Error: $err", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Run AI",
                                        tint = Color(0xFFC084FC)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // 4. Remote PC Terminal Console
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF062016))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "Terminal",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PC TERMINAL REMOTE",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        IconButton(
                            onClick = {
                                val fullLogs = terminalLogs.joinToString("\n\n") { "[${it.timestamp}] $ ${it.command}\n${it.output}" }
                                clipboardManager.setText(AnnotatedString(fullLogs))
                                Toast.makeText(context, "Terminal logs copied!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Logs",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = pcTerminalInput,
                        onValueChange = { pcTerminalInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter PC command (e.g. npm test, git status)", fontSize = 12.sp, color = Color(0xFF6EE7B7)) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF34D399),
                            unfocusedBorderColor = Color(0xFF065F46),
                            focusedContainerColor = Color(0xFF022C22),
                            unfocusedContainerColor = Color(0xFF022C22)
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (pcTerminalInput.isNotBlank()) {
                                        UsbVsCodeBridge.executePcTerminalCommand(pcTerminalInput)
                                        pcTerminalInput = ""
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Execute",
                                    tint = Color(0xFF34D399)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (pcTerminalInput.isNotBlank()) {
                                UsbVsCodeBridge.executePcTerminalCommand(pcTerminalInput)
                                pcTerminalInput = ""
                            }
                        })
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Terminal Output Window
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF021B14))
                            .padding(12.dp)
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(terminalLogs) { log ->
                                Column {
                                    Text(
                                        text = "[${log.timestamp}] $ ${log.command}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF34D399),
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = log.output,
                                        fontSize = 11.sp,
                                        color = if (log.isError) Color(0xFFF87171) else Color(0xFFE2E8F0),
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for PC Companion Script & Setup
    if (showCompanionSetupSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCompanionSetupSheet = false },
            sheetState = bottomSheetState,
            containerColor = Color(0xFF0F172A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ElectricalServices,
                        contentDescription = "Setup",
                        tint = Color(0xFF06B6D4),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PC Companion Host Setup",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "3 simple steps to connect phone to PC VS Code over USB",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. Connect Phone to PC via USB Cable with USB Debugging enabled.", fontSize = 12.sp, color = Color.White)
                        Text("2. Open Terminal/PowerShell on PC and forward socket port:", fontSize = 12.sp, color = Color.White)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text("adb forward tcp:8080 tcp:8080", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF38BDF8))
                        }
                        Text("3. Run the INSHAKE Daemon on PC using Node.js or Python:", fontSize = 12.sp, color = Color.White)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text("node inshake_pc_daemon.js   (OR)   py inshake_pc_daemon.py", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF4ADE80))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val nodeScript = UsbVsCodeBridge.getNodeCompanionScript()
                            clipboardManager.setText(AnnotatedString(nodeScript))
                            Toast.makeText(context, "Copied Node.js script (inshake_pc_daemon.js)!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Node.js Script", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val pyScript = UsbVsCodeBridge.getPythonCompanionScript()
                            clipboardManager.setText(AnnotatedString(pyScript))
                            Toast.makeText(context, "Copied Python script (inshake_pc_daemon.py)!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF06B6D4))
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Python Script", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

        }
        
        
    }
}


@Composable
private fun UsbConnectionHeaderCard(
    connectionState: UsbConnectionState,
    latencyMs: Long,
    connectionError: String?,
    requirePermission: Boolean,
    onPermissionToggle: (Boolean) -> Unit,
    hostInput: String,
    portInput: String,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onConnectClick: () -> Unit,
    onSimulatedClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onOpenSetupClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    val isConnected = connectionState == UsbConnectionState.CONNECTED_ADB_SOCKET ||
            connectionState == UsbConnectionState.CONNECTED_USB_AOA ||
            connectionState == UsbConnectionState.SIMULATED_TEST_BRIDGE

    val statusColor = when (connectionState) {
        UsbConnectionState.CONNECTED_ADB_SOCKET, UsbConnectionState.CONNECTED_USB_AOA -> Color(0xFF10B981)
        UsbConnectionState.SIMULATED_TEST_BRIDGE -> Color(0xFF10B981)
        UsbConnectionState.CONNECTING -> Color(0xFF38BDF8)
        UsbConnectionState.DISCONNECTED -> Color(0xFFEF4444)
    }

    val statusTitle = when (connectionState) {
        UsbConnectionState.CONNECTED_ADB_SOCKET -> "CONNECTED TO PC DAEMON (USB TUNNEL)"
        UsbConnectionState.CONNECTED_USB_AOA -> "CONNECTED TO PC (HARDWARE USB CABLE)"
        UsbConnectionState.SIMULATED_TEST_BRIDGE -> "SIMULATED USB BRIDGE ACTIVE (TEST ENGINE)"
        UsbConnectionState.CONNECTING -> "CONNECTING TO PC USB SOCKET..."
        UsbConnectionState.DISCONNECTED -> "DISCONNECTED - NO USB SOCKET DETECTED"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, statusColor, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B132B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Prominent Connection Indicator Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isConnected) Color(0xFF022C22) else Color(0xFF450A0A),
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        1.dp,
                        if (isConnected) Color(0xFF059669) else Color(0xFFDC2626),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = statusTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        if (isConnected) {
                            Text(
                                text = "Latency: ${latencyMs}ms • Realtime Socket Active",
                                fontSize = 11.sp,
                                color = Color(0xFFA7F3D0)
                            )
                        } else {
                            Text(
                                text = "Plug in USB cable & run PC daemon script",
                                fontSize = 11.sp,
                                color = Color(0xFFFECACA)
                            )
                        }
                    }
                }

                if (isConnected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Connected",
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.UsbOff,
                        contentDescription = "Disconnected",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // ALWAYS VISIBLE: 1-Click Auto Setup & Instant Direct Mode Actions
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        UsbVsCodeBridge.connectSimulatedDirectBridge()
                        Toast.makeText(context, "⚡ Instant Direct Smart PC Engine Active!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("⚡ Instant Direct Smart PC Mode", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(UsbVsCodeBridge.getWindowsAutoSetupScript()))
                        Toast.makeText(context, "Copied Windows 1-Click Auto Setup (.bat) script!", Toast.LENGTH_LONG).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("📥 Copy Setup (.bat)", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Connection Diagnostic Helper Alert Box (ALWAYS VISIBLE for easy setup)
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF1E3A8A), RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "🌐 2 WAYS TO CONNECT PHONE TO PC:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Method 1: Instant Smart PC Mode (Tap green button above - No setup required!)\n• Method 2: Tap 'Copy Setup (.bat)' above, paste & save as 'setup.bat' on PC, double click to launch auto-tunnel!",
                        fontSize = 10.sp,
                        color = Color.White,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Permission Gate Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Require Permission Gate", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Must tap Grant in mobile HUD before PC runs action", fontSize = 10.sp, color = Color(0xFF94A3B8))
                    }
                }

                Switch(
                    checked = requirePermission,
                    onCheckedChange = onPermissionToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFFACC15),
                        checkedTrackColor = Color(0xFF854D0E)
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = onHostChange,
                    modifier = Modifier.weight(2f),
                    label = { Text("PC IP/Host", fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = Color.White),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF06B6D4),
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedContainerColor = Color(0xFF020617),
                        unfocusedContainerColor = Color(0xFF020617)
                    )
                )

                OutlinedTextField(
                    value = portInput,
                    onValueChange = onPortChange,
                    modifier = Modifier.weight(1f),
                    label = { Text("Port", fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = Color.White),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF06B6D4),
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedContainerColor = Color(0xFF020617),
                        unfocusedContainerColor = Color(0xFF020617)
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isConnected) {
                    Button(
                        onClick = onDisconnectClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF991B1B))
                    ) {
                        Icon(imageVector = Icons.Default.UsbOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect USB Tunnel", fontSize = 12.sp, color = Color.White)
                    }
                } else {
                    Button(
                        onClick = onConnectClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Icon(imageVector = Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Connect (Wi-Fi / USB)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onSimulatedClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                    ) {
                        Icon(imageVector = Icons.Default.ElectricalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Simulator", fontSize = 12.sp, color = Color.White)
                    }
                }
            }

        }
        
        
    }
}


@Composable
private fun QuickAppTemplateChip(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1E293B))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LaunchAppChip(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF022C22))
            .border(1.dp, Color(0xFF059669), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, fontSize = 11.sp, color = Color(0xFF6EE7B7), fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(imageVector = Icons.Default.Launch, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(12.dp))

        }
        
        
    }
}


private fun parseAiFilesJson(
    rawAiResult: String,
    title: String,
    techStack: String,
    vision: String
): Map<String, String> {
    try {
        val cleanJsonStr = if (rawAiResult.contains("{")) {
            rawAiResult.substring(rawAiResult.indexOf("{"), rawAiResult.lastIndexOf("}") + 1)
        } else rawAiResult

        val json = org.json.JSONObject(cleanJsonStr)
        val filesObj = json.optJSONObject("files") ?: return getFallbackMultiFileApp(title, techStack, vision)

        val map = mutableMapOf<String, String>()
        val keys = filesObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = filesObj.getString(key)
        }

        if (map.isEmpty()) {
            return getFallbackMultiFileApp(title, techStack, vision)
        }
        return map
    } catch (e: Exception) {
        return getFallbackMultiFileApp(title, techStack, vision)
    }
}

private fun getFallbackMultiFileApp(
    title: String,
    techStack: String,
    vision: String
): Map<String, String> {
    val cleanName = title.lowercase().replace(" ", "-")
    return when {
        techStack.contains("Python", ignoreCase = true) -> mapOf(
            "requirements.txt" to "fastapi\nuvicorn\npydantic\npython-dotenv\n",
            "main.py" to """
                from fastapi import FastAPI, HTTPException
                from pydantic import BaseModel
                from fastapi.middleware.cors import CORSMiddleware

                app = FastAPI(title="$title API", description="Autonomous Python FastAPI service generated by INSHAKE USB Builder")

                app.add_middleware(
                    CORSMiddleware,
                    allow_origins=["*"],
                    allow_credentials=True,
                    allow_methods=["*"],
                    allow_headers=["*"],
                )

                class Item(BaseModel):
                    name: str
                    description: str = None
                    price: float

                items_db = []

                @app.get("/")
                def read_root():
                    return {"status": "online", "app": "$title", "engine": "INSHAKE CyberBridge", "vision": "$vision"}

                @app.get("/api/items")
                def get_items():
                    return {"items": items_db}

                @app.post("/api/items")
                def create_item(item: Item):
                    items_db.append(item.dict())
                    return {"message": "Item created", "item": item}
            """.trimIndent(),
            "index.html" to """
                <!DOCTYPE html>
                <html>
                <head>
                    <title>$title</title>
                    <style>
                        body { background: #0f172a; color: #38bdf8; font-family: sans-serif; display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100vh; margin: 0; }
                        .card { background: #1e293b; border: 1px solid #38bdf8; padding: 2rem; borderRadius: 1rem; text-align: center; max-width: 500px; }
                    </style>
                </head>
                <body>
                    <div class="card">
                        <h1>⚡ $title</h1>
                        <p style="color:#94a3b8;">Python FastAPI + Web Interface</p>
                        <p style="font-size:12px;color:#a7f3d0;">Vision: $vision</p>
                    </div>
                </body>
                </html>
            """.trimIndent(),
            "README.md" to "# $title\n\nBuilt by INSHAKE Autonomous CyberBridge Engine.\nVision: $vision"
        )

        techStack.contains("Electron", ignoreCase = true) -> mapOf(
            "package.json" to """
                {
                  "name": "$cleanName",
                  "version": "1.0.0",
                  "main": "main.js",
                  "scripts": {
                    "start": "electron ."
                  },
                  "devDependencies": {
                    "electron": "^25.0.0"
                  }
                }
            """.trimIndent(),
            "main.js" to """
                const { app, BrowserWindow } = require('electron');
                const path = require('path');

                function createWindow() {
                  const win = new BrowserWindow({
                    width: 1000,
                    height: 700,
                    webPreferences: {
                      nodeIntegration: true,
                      contextIsolation: false
                    }
                  });
                  win.loadFile('index.html');
                }

                app.whenReady().then(createWindow);
                app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
            """.trimIndent(),
            "index.html" to """
                <!DOCTYPE html>
                <html>
                <head>
                  <title>$title</title>
                  <style>
                    body { background: #090d16; color: #34d399; font-family: system-ui, sans-serif; padding: 40px; text-align: center; }
                    .badge { background: #064e3b; border: 1px solid #10b981; padding: 8px 16px; border-radius: 8px; display: inline-block; }
                  </style>
                </head>
                <body>
                  <div class="badge">⚡ INSHAKE Electron Desktop Workstation</div>
                  <h1>$title</h1>
                  <p style="color:#94a3b8;">$vision</p>
                </body>
                </html>
            """.trimIndent(),
            "README.md" to "# $title\n\nElectron Desktop App created by INSHAKE AI over USB."
        )

        else -> mapOf(
            "package.json" to """
                {
                  "name": "$cleanName",
                  "version": "1.0.0",
                  "scripts": {
                    "start": "node server.js",
                    "dev": "node server.js"
                  },
                  "dependencies": {
                    "express": "^4.18.2",
                    "cors": "^2.8.5"
                  }
                }
            """.trimIndent(),
            "server.js" to """
                const express = require('express');
                const cors = require('cors');
                const path = require('path');

                const app = express();
                const PORT = process.env.PORT || 3000;

                app.use(cors());
                app.use(express.json());
                app.use(express.static('public'));

                let store = [
                  { id: 1, title: 'Sample Item A', category: 'General', price: 99.99 },
                  { id: 2, title: 'Sample Item B', category: 'Premium', price: 149.99 }
                ];

                app.get('/api/health', (req, res) => {
                  res.json({ status: 'active', app: '$title', vision: '$vision', time: new Date() });
                });

                app.get('/api/data', (req, res) => {
                  res.json({ success: true, items: store });
                });

                app.post('/api/data', (req, res) => {
                  const newItem = { id: Date.now(), ...req.body };
                  store.push(newItem);
                  res.json({ success: true, item: newItem });
                });

                app.get('*', (req, res) => {
                  res.sendFile(path.join(__dirname, 'public', 'index.html'));
                });

                app.listen(PORT, () => {
                  console.log("⚡ $title Full-Stack server running at http://localhost:" + PORT);
                });
            """.trimIndent(),
            "public/index.html" to """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>$title</title>
                  <style>
                    * { box-sizing: border-box; }
                    body { background: #0b0f19; color: #f8fafc; font-family: system-ui, sans-serif; margin: 0; padding: 20px; }
                    .header { background: #1e293b; border: 1px solid #38bdf8; border-radius: 12px; padding: 24px; margin-bottom: 20px; text-align: center; }
                    .title { font-size: 28px; color: #38bdf8; margin: 0; }
                    .subtitle { color: #94a3b8; margin-top: 8px; }
                    .card-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 16px; }
                    .card { background: #111827; border: 1px solid #1e293b; border-radius: 10px; padding: 16px; }
                  </style>
                </head>
                <body>
                  <div class="header">
                    <h1 class="title">⚡ $title</h1>
                    <p class="subtitle">$vision</p>
                  </div>
                  <div class="card-grid" id="grid">
                    <div class="card">Loading server data...</div>
                  </div>

                  <script>
                    fetch('/api/data')
                      .then(function(r) { return r.json(); })
                      .then(function(d) {
                        const grid = document.getElementById('grid');
                        grid.innerHTML = d.items.map(function(i) {
                          return '<div class="card">' +
                            '<h3 style="color:#60a5fa;margin:0 0 8px;">' + i.title + '</h3>' +
                            '<p style="color:#94a3b8;font-size:12px;">Category: ' + i.category + '</p>' +
                            '<p style="color:#34d399;font-weight:bold;">$' + i.price + '</p>' +
                            '</div>';
                        }).join('');
                      });
                  </script>
                </body>
                </html>
            """.trimIndent(),
            "README.md" to "# $title\n\nFull-stack application created autonomously by INSHAKE CyberBridge AI over USB."
        )
    }
}

