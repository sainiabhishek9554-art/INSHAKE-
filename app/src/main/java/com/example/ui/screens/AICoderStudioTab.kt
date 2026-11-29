package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.IntegrationInstructions
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AIEngineProvider
import com.example.data.model.GeneratedProjectArchitecture
import com.example.data.model.GeneratedProjectFile
import com.example.data.model.ProjectArchitectureType
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanGlow
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * 💻 AI Coder Studio Tab:
 * Intelligent Software Architecture & Full-Stack Code Generator.
 * Transforms user ideas into complete, production-grade projects with all folders and files,
 * enabling single-tap copying for entire projects, folders, or individual files.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AICoderStudioTab(
    viewModel: InshakeViewModel
) {
    val context = LocalContext.current
    val isGenerating by viewModel.isGeneratingCodeProject.collectAsState()
    val progressStep by viewModel.codeProjectProgressStep.collectAsState()
    val generationProgress by viewModel.projectGenerationProgress.collectAsState()
    val activeProject by viewModel.activeGeneratedProject.collectAsState()
    val savedProjects by viewModel.savedGeneratedProjects.collectAsState()
    val selectedFile by viewModel.selectedProjectFile.collectAsState()
    val folderFilter by viewModel.selectedFolderFilter.collectAsState()

    // AI Multi-File Refactor Studio State
    val showRefactorStudio by viewModel.showAiRefactorStudio.collectAsState()
    val isRefactoring by viewModel.isRefactoringProject.collectAsState()
    val refactorProgress by viewModel.refactorProgressStep.collectAsState()
    val lastRefactorResult by viewModel.lastRefactorResult.collectAsState()
    val lastAutoSaveTimestamp by viewModel.lastAutoSaveTimestamp.collectAsState()

    // 🧠 Project Memory & Refactor Suggestion Tool State
    val projectMemory by viewModel.projectMemory.collectAsState()
    val refactorSuggestions by viewModel.activeRefactorSuggestions.collectAsState()
    val isScanningRefactors by viewModel.isScanningRefactors.collectAsState()

    var projectIdea by remember {
        mutableStateOf("Build a complete enterprise ERP system with inventory SKU management, double-entry accounting ledger, and executive dashboard.")
    }
    var selectedType by remember { mutableStateOf(ProjectArchitectureType.ERP_ENTERPRISE) }
    var selectedEngine by remember { mutableStateOf(AIEngineProvider.GEMINI_ENTERPRISE) }
    var customFrontend by remember { mutableStateOf(selectedType.defaultFrontend) }
    var customBackend by remember { mutableStateOf(selectedType.defaultBackend) }
    var customDatabase by remember { mutableStateOf(selectedType.defaultDatabase) }
    var showTechStackConfig by remember { mutableStateOf(false) }

    var projectViewTab by remember { mutableIntStateOf(0) } // 0: Code Explorer, 1: Project Specs & Tree, 2: Run & Build

    val copyToClipboard: (String, String) -> Unit = { text, label ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "📋 Copied: $label", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Banner & Engine Badge
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = "AI Coder",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "AI CODER • ARCHITECT BRAIN",
                                    color = NeonCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Full-Stack Project & Folder Generator",
                                    color = CyberTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Engine Badge
                        Box(
                            modifier = Modifier
                                .background(NeonEmerald.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(1.dp, NeonEmerald.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "GEMINI 3.1 PRO",
                                color = NeonEmerald,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // 2. Project Type Selector Chips
        item {
            Column {
                Text(
                    text = "SELECT PROJECT ARCHITECTURE TYPE:",
                    color = CyberTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ProjectArchitectureType.entries) { type ->
                        val isSelected = selectedType == type
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) NeonCyan.copy(alpha = 0.18f) else CyberCardSurface
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) NeonCyan else CyberCardBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedType = type
                                    customFrontend = type.defaultFrontend
                                    customBackend = type.defaultBackend
                                    customDatabase = type.defaultDatabase
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = type.emoji, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = type.displayName,
                                        color = if (isSelected) Color.White else CyberTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = type.subtitle.take(28) + if (type.subtitle.length > 28) "..." else "",
                                        color = CyberTextMuted,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Project Idea Input & Quick Chips
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                border = BorderStroke(1.dp, CyberCardBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "PROJECT CONCEPT & DOMAIN REQUIREMENTS:",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = projectIdea,
                        onValueChange = { projectIdea = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        placeholder = {
                            Text(
                                "Describe your project idea in detail (e.g. 'Build a high-speed POS terminal with receipt printing and offline sync' or 'Multi-warehouse ERP with billing')...",
                                color = CyberTextMuted,
                                fontSize = 11.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick inspiration chips
                    Text(
                        text = "Quick Project Blueprints:",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickBlueprints = listOf(
                            "👗 Garment Shop POS" to "Garment retail POS system with SKU inventory, barcode scanner, cart billing, tiered discounts, GST tax calculator, daily sales reports, ESC/POS thermal receipt export, and low-stock alerts.",
                            "🏢 Enterprise ERP" to "Multi-warehouse ERP with SKU inventory, double-entry accounting ledger, employee payroll and executive analytics.",
                            "💳 Touch POS Terminal" to "Low-latency Point-of-Sale terminal with barcode scanner, ESC/POS thermal receipt printer, and SQLite offline queue.",
                            "📱 Kotlin Compose Mobile" to "Clean Architecture Kotlin Compose mobile app with Room database, Coroutines StateFlow, and biometric auth.",
                            "💻 Compose Desktop App" to "Cross-platform desktop application with dark cyberpunk UI, native audio DSP synthesis, and filesystem explorer.",
                            "☁️ Next.js Full-Stack SaaS" to "Next.js 14 App Router SaaS with Prisma ORM, PostgreSQL, Stripe billing, and JWT multi-tenancy."
                        )

                        quickBlueprints.forEach { (label, promptText) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CyberDarkSurface)
                                    .border(1.dp, CyberCardBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        projectIdea = promptText
                                        when {
                                            label.contains("Garment") || label.contains("POS") -> selectedType = ProjectArchitectureType.POS_RETAIL
                                            label.contains("ERP") -> selectedType = ProjectArchitectureType.ERP_ENTERPRISE
                                            label.contains("Mobile") -> selectedType = ProjectArchitectureType.MOBILE_APP
                                            label.contains("Desktop") -> selectedType = ProjectArchitectureType.DESKTOP_SOFTWARE
                                            label.contains("SaaS") -> selectedType = ProjectArchitectureType.FULLSTACK_SAAS
                                        }
                                        customFrontend = selectedType.defaultFrontend
                                        customBackend = selectedType.defaultBackend
                                        customDatabase = selectedType.defaultDatabase
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tech Stack Customization Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTechStackConfig = !showTechStackConfig }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚙️ Stack Configuration: Frontend / Backend / DB",
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = if (showTechStackConfig) "▲ Hide" else "▼ Customize",
                            color = CyberTextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    AnimatedVisibility(visible = showTechStackConfig) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberDarkSurface, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customFrontend,
                                onValueChange = { customFrontend = it },
                                label = { Text("Frontend Framework", fontSize = 10.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = CyberCardBorder
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            )
                            OutlinedTextField(
                                value = customBackend,
                                onValueChange = { customBackend = it },
                                label = { Text("Backend Architecture", fontSize = 10.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = CyberCardBorder
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            )
                            OutlinedTextField(
                                value = customDatabase,
                                onValueChange = { customDatabase = it },
                                label = { Text("Database & Cache", fontSize = 10.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CyberTextPrimary,
                                    unfocusedTextColor = CyberTextPrimary,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = CyberCardBorder
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // AI Engine Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AIEngineProvider.entries.forEach { engine ->
                            val isSelected = selectedEngine == engine
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) NeonPurple.copy(alpha = 0.2f) else CyberDarkSurface)
                                    .border(1.dp, if (isSelected) NeonPurple else CyberCardBorder, RoundedCornerShape(6.dp))
                                    .clickable { selectedEngine = engine }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = engine.badge,
                                        color = if (isSelected) NeonPurple else CyberTextSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Primary Action Button
                    Button(
                        onClick = {
                            viewModel.generateCodeProject(
                                userIdeaPrompt = projectIdea,
                                projectType = selectedType,
                                frontendStack = customFrontend,
                                backendStack = customBackend,
                                databaseStack = customDatabase,
                                aiEngine = selectedEngine
                            )
                        },
                        enabled = !isGenerating && projectIdea.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = Color.Black,
                            disabledContainerColor = CyberCardBorder
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.Black,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ENGINEERING PROJECT FILES...",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GENERATE COMPLETE PROJECT & ALL FILES",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (isGenerating || generationProgress?.phase == com.example.data.model.ProjectGenerationPhase.PHASE_2_PER_FILE || generationProgress?.phase == com.example.data.model.ProjectGenerationPhase.PHASE_1_PLANNING) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ProjectGenerationLiveMonitorCard(
                            progress = generationProgress,
                            fallbackMessage = progressStep
                        )
                    }
                }
            }
        }

        // 4. Generated Project Workspace & Directory Explorer with Deep Thinking, Editor & Test Suite
        if (activeProject != null) {
            val project = activeProject!!

            item {
                CoderWorkspace(
                    project = project,
                    selectedFile = selectedFile,
                    onSelectFile = { viewModel.selectProjectFile(it) },
                    onUpdateFileContent = { path, content ->
                        viewModel.updateActiveProjectFileContent(path, content)
                    },
                    onExportZip = {
                        viewModel.exportProjectZip(context, project)
                    },
                    onOpenAiRefactorStudio = {
                        viewModel.openAiRefactorStudio()
                    },
                    lastAutoSaveTimestamp = lastAutoSaveTimestamp,
                    projectMemory = projectMemory,
                    onSaveProjectMemory = { viewModel.saveProjectMemory(it) },
                    refactorSuggestions = refactorSuggestions,
                    isScanningRefactors = isScanningRefactors,
                    onScanRefactors = { viewModel.scanActiveFileForRefactors(it) },
                    onApplyRefactorSuggestionsBatch = { file, suggestions ->
                        viewModel.applyRefactorSuggestionsBatch(file, suggestions)
                    },
                    onClearRefactorSuggestions = { viewModel.clearRefactorSuggestions() }
                )
            }
        }

        // 5. Saved Projects in History
        if (savedProjects.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "SAVED GENERATED PROJECTS (${savedProjects.size}):",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedProjects) { saved ->
                            val isCurrent = activeProject?.id == saved.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCurrent) NeonCyan.copy(alpha = 0.15f) else CyberCardSurface)
                                    .border(1.dp, if (isCurrent) NeonCyan else CyberCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setActiveGeneratedProject(saved) }
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(saved.projectType.emoji, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = saved.projectName,
                                            color = if (isCurrent) Color.White else CyberTextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        text = "${saved.files.size} files • ${saved.projectType.displayName}",
                                        color = CyberTextMuted,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // AI Multi-File Code Refactor Studio Dialog Overlay
    if (showRefactorStudio && activeProject != null) {
        AIRefactorStudioDialog(
            project = activeProject!!,
            selectedFile = selectedFile,
            isRefactoring = isRefactoring,
            refactorProgressStep = refactorProgress,
            lastRefactorResult = lastRefactorResult,
            onRefactorCommand = { command, scope, targetFile, engine ->
                viewModel.refactorActiveProject(
                    editCommand = command,
                    scope = scope,
                    targetFile = targetFile,
                    aiEngine = engine
                )
            },
            onClose = {
                viewModel.closeAiRefactorStudio()
            },
            onExportZip = {
                viewModel.exportProjectZip(context, activeProject!!)
            },
            onSelectFile = { file ->
                viewModel.selectProjectFile(file)
            }
        )
    }
}

/**
 * =====================================================================
 * LIVE TWO-PHASE GENERATION MONITOR
 * =====================================================================
 * Displays live two-phase generation progress:
 * - Phase 1: Project Plan & Folder Tree Architecture
 * - Phase 2: Per-File isolated code generation with live snippet streaming
 * - Phase 3: Zipping & Packaging
 */
@Composable
fun ProjectGenerationLiveMonitorCard(
    progress: com.example.data.model.ProjectGenerationProgress?,
    fallbackMessage: String,
    modifier: Modifier = Modifier
) {
    val phase = progress?.phase ?: com.example.data.model.ProjectGenerationPhase.PHASE_1_PLANNING
    val plan = progress?.plan
    val currentFileIndex = progress?.currentFileIndex ?: 0
    val totalFiles = progress?.totalFiles ?: 0
    val currentFileName = progress?.currentFileName ?: ""
    val currentFilePath = progress?.currentFilePath ?: ""
    val currentCategory = progress?.currentFileCategory ?: ""
    val currentSnippet = progress?.currentFileSnippet ?: ""
    val fraction = progress?.progressFraction ?: 0.1f

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Header: Pipeline Title & Percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI CODER • TWO-PHASE PIPELINE",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    color = NeonCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Linear Progress Bar
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonCyan,
                trackColor = CyberCardBorder
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Phase Badges / Stepper Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Phase 1 Badge
                val isPhase1Active = phase == com.example.data.model.ProjectGenerationPhase.PHASE_1_PLANNING
                val isPhase1Done = phase.ordinal > com.example.data.model.ProjectGenerationPhase.PHASE_1_PLANNING.ordinal
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isPhase1Active -> NeonCyan.copy(alpha = 0.2f)
                                isPhase1Done -> NeonEmerald.copy(alpha = 0.15f)
                                else -> CyberCardBorder.copy(alpha = 0.3f)
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                isPhase1Active -> NeonCyan
                                isPhase1Done -> NeonEmerald.copy(alpha = 0.8f)
                                else -> Color.Transparent
                            },
                            RoundedCornerShape(6.dp)
                        )
                        .padding(vertical = 4.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPhase1Done) "✓ 1. Plan Done" else "1. Project Plan",
                        color = if (isPhase1Active) NeonCyan else if (isPhase1Done) NeonEmerald else CyberTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Phase 2 Badge
                val isPhase2Active = phase == com.example.data.model.ProjectGenerationPhase.PHASE_2_PER_FILE
                val isPhase2Done = phase.ordinal > com.example.data.model.ProjectGenerationPhase.PHASE_2_PER_FILE.ordinal
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isPhase2Active -> NeonCyan.copy(alpha = 0.2f)
                                isPhase2Done -> NeonEmerald.copy(alpha = 0.15f)
                                else -> CyberCardBorder.copy(alpha = 0.3f)
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                isPhase2Active -> NeonCyan
                                isPhase2Done -> NeonEmerald.copy(alpha = 0.8f)
                                else -> Color.Transparent
                            },
                            RoundedCornerShape(6.dp)
                        )
                        .padding(vertical = 4.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPhase2Done) "✓ 2. Files Done" else if (isPhase2Active) "2. Code ($currentFileIndex/$totalFiles)" else "2. Per-File Code",
                        color = if (isPhase2Active) NeonCyan else if (isPhase2Done) NeonEmerald else CyberTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Phase 3 Badge
                val isPhase3Active = phase == com.example.data.model.ProjectGenerationPhase.PHASE_3_PACKAGING
                val isPhase3Done = phase == com.example.data.model.ProjectGenerationPhase.COMPLETED
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isPhase3Active -> NeonCyan.copy(alpha = 0.2f)
                                isPhase3Done -> NeonEmerald.copy(alpha = 0.15f)
                                else -> CyberCardBorder.copy(alpha = 0.3f)
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                isPhase3Active -> NeonCyan
                                isPhase3Done -> NeonEmerald.copy(alpha = 0.8f)
                                else -> Color.Transparent
                            },
                            RoundedCornerShape(6.dp)
                        )
                        .padding(vertical = 4.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPhase3Done) "✓ 3. .ZIP Ready" else "3. Package & ZIP",
                        color = if (isPhase3Active) NeonCyan else if (isPhase3Done) NeonEmerald else CyberTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Current Status / Action Line
            Text(
                text = progress?.statusMessage ?: fallbackMessage,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )

            // Current File Detail pill (if in Phase 2)
            if (currentFileName.isNotBlank() && phase == com.example.data.model.ProjectGenerationPhase.PHASE_2_PER_FILE) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📁 $currentFilePath",
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f)
                    )
                    if (currentCategory.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberCardBorder)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = currentCategory,
                                color = CyberTextPrimary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Live Snippet Stream Box
                if (currentSnippet.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(1.dp, CyberCardBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = currentSnippet,
                            color = NeonEmerald.copy(alpha = 0.9f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 12.sp,
                            maxLines = 4
                        )
                    }
                }
            }

            // Phase 1 Domain Features Preview (if plan is formulated)
            if (plan != null && plan.features.isNotEmpty() && phase == com.example.data.model.ProjectGenerationPhase.PHASE_1_PLANNING) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "🎯 Core Domain Features Planned:",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
                plan.features.take(4).forEach { feat ->
                    Text(
                        text = "  • $feat",
                        color = CyberTextPrimary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

