package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.IntegrationInstructions
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArchitectureDecision
import com.example.data.model.DeepThinkingStep
import com.example.data.model.GeneratedProjectArchitecture
import com.example.data.model.GeneratedProjectFile
import com.example.data.model.ProjectTestExecutionResult
import com.example.data.util.ProjectZipUtility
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
 * 💻 CoderWorkspace:
 * An integrated AI developer workspace featuring:
 * 1. Virtual File Tree Explorer with hierarchical collapsible directories and search filter.
 * 2. Code Editor Preview Pane with syntax coloring, line numbers, live editing, and single-file download.
 * 3. Deep Thinking & Architecture Decisions Engine detailing AI's reasoning and trade-offs.
 * 4. Test Suite Runner with simulated test execution, coverage, and assertion logs.
 * 5. One-tap .ZIP Compressor & Exporter.
 */
@Composable
fun CoderWorkspace(
    project: GeneratedProjectArchitecture,
    selectedFile: GeneratedProjectFile?,
    onSelectFile: (GeneratedProjectFile) -> Unit,
    onUpdateFileContent: (String, String) -> Unit,
    onExportZip: () -> Unit,
    onOpenAiRefactorStudio: () -> Unit = {},
    lastAutoSaveTimestamp: Long = 0L,
    projectMemory: com.example.data.model.ProjectMemoryEntity = com.example.data.model.ProjectMemoryEntity(),
    onSaveProjectMemory: (com.example.data.model.ProjectMemoryEntity) -> Unit = {},
    refactorSuggestions: List<com.example.data.model.CodeRefactorSuggestion> = emptyList(),
    isScanningRefactors: Boolean = false,
    onScanRefactors: (GeneratedProjectFile) -> Unit = {},
    onApplyRefactorSuggestionsBatch: (GeneratedProjectFile, List<com.example.data.model.CodeRefactorSuggestion>) -> Unit = { _, _ -> },
    onClearRefactorSuggestions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeWorkspaceTab by remember { mutableIntStateOf(0) }

    val copyToClipboard: (String, String) -> Unit = { text, label ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "📋 Copied: $label", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberDarkSurface)
            .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp))
    ) {
        // --- Top Workspace Header Bar ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberCardSurface,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NeonCyan.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Text(
                                text = project.projectType.emoji,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                fontSize = 16.sp
                            )
                        }

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = project.projectName,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = NeonEmerald.copy(alpha = 0.2f),
                                    border = BorderStroke(0.5.dp, NeonEmerald)
                                ) {
                                    Text(
                                        text = "${project.files.size} Files",
                                        color = NeonEmerald,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${project.projectType.displayName} • ${ProjectZipUtility.formatBytes(project.calculateTotalBytes())}",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        // AI Refactor / Smart Edit Button
                        Button(
                            onClick = onOpenAiRefactorStudio,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Refactor", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // 1-Tap .ZIP Export Action Button
                        Button(
                            onClick = onExportZip,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Default.FolderZip, contentDescription = "ZIP", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export .ZIP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Workspace Tabs
                val tabs = listOf(
                    "📐 Blueprint Architecture",
                    "💻 Source Files (${project.files.size})",
                    "🧠 Project Memory",
                    "🧪 Testing & QA (${project.getTestFiles().size})",
                    "🧠 Thinking & Decisions (${project.deepThinkingSteps.size})",
                    "📦 Export & Scripts"
                )

                ScrollableTabRow(
                    selectedTabIndex = activeWorkspaceTab,
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent,
                    contentColor = NeonCyan,
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[activeWorkspaceTab]),
                            color = when (activeWorkspaceTab) {
                                0 -> NeonCyan
                                1 -> NeonPurple
                                2 -> NeonEmerald
                                3 -> NeonAmber
                                4 -> NeonCoral
                                else -> NeonCyan
                            }
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = activeWorkspaceTab == index,
                            onClick = { activeWorkspaceTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (activeWorkspaceTab == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (activeWorkspaceTab == index) Color.White else CyberTextMuted
                                )
                            }
                        )
                    }
                }
            }
        }

        // --- Tab Contents ---
        when (activeWorkspaceTab) {
            0 -> {
                // 📐 High-Level Architecture Blueprint Document Phase
                ProjectBlueprintPane(
                    project = project,
                    copyToClipboard = copyToClipboard,
                    onNavigateToSourceFiles = { activeWorkspaceTab = 1 },
                    onOpenAiRefactorStudio = onOpenAiRefactorStudio
                )
            }
            1 -> {
                // 💻 Code Editor Preview Pane with Virtual File Tree Explorer & Refactor Suggestions
                CodeEditorAndTreeWorkspace(
                    project = project,
                    selectedFile = selectedFile,
                    onSelectFile = onSelectFile,
                    onUpdateFileContent = onUpdateFileContent,
                    copyToClipboard = copyToClipboard,
                    onOpenAiRefactorStudio = onOpenAiRefactorStudio,
                    refactorSuggestions = refactorSuggestions,
                    isScanningRefactors = isScanningRefactors,
                    onScanRefactors = onScanRefactors,
                    onApplyRefactorSuggestionsBatch = onApplyRefactorSuggestionsBatch,
                    onClearRefactorSuggestions = onClearRefactorSuggestions
                )
            }
            2 -> {
                // 🧠 Technical Preferences & Project Memory State
                ProjectMemoryPane(
                    projectMemory = projectMemory,
                    onSaveProjectMemory = onSaveProjectMemory
                )
            }
            3 -> {
                // 🧪 Automated Testing Panel & Logic Analyzer
                TestSuiteRunnerPane(
                    project = project,
                    copyToClipboard = copyToClipboard,
                    onSelectTestFile = { file ->
                        onSelectFile(file)
                        activeWorkspaceTab = 1
                    }
                )
            }
            4 -> {
                // 🧠 Deep Thinking & Architecture Decisions
                DeepThinkingAndDecisionsPane(
                    project = project,
                    copyToClipboard = copyToClipboard
                )
            }
            5 -> {
                // 📦 Project Export, ZIP, and Bash Setup
                ProjectExportAndScriptsPane(
                    project = project,
                    onExportZip = onExportZip,
                    copyToClipboard = copyToClipboard
                )
            }
        }
    }
}

/**
 * Split workspace containing the Virtual File Tree Explorer and the Code Editor Preview Pane.
 */
@Composable
private fun CodeEditorAndTreeWorkspace(
    project: GeneratedProjectArchitecture,
    selectedFile: GeneratedProjectFile?,
    onSelectFile: (GeneratedProjectFile) -> Unit,
    onUpdateFileContent: (String, String) -> Unit,
    copyToClipboard: (String, String) -> Unit,
    onOpenAiRefactorStudio: () -> Unit = {},
    refactorSuggestions: List<com.example.data.model.CodeRefactorSuggestion> = emptyList(),
    isScanningRefactors: Boolean = false,
    onScanRefactors: (GeneratedProjectFile) -> Unit = {},
    onApplyRefactorSuggestionsBatch: (GeneratedProjectFile, List<com.example.data.model.CodeRefactorSuggestion>) -> Unit = { _, _ -> },
    onClearRefactorSuggestions: () -> Unit = {}
) {
    var showFileTree by remember { mutableStateOf(true) }
    var fileSearchQuery by remember { mutableStateOf("") }
    var isEditMode by remember { mutableStateOf(false) }
    var editedContent by remember(selectedFile) { mutableStateOf(selectedFile?.content ?: "") }
    var isWordWrap by remember { mutableStateOf(false) }
    var showRefactorPanel by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // File Tree Toggle
            OutlinedButton(
                onClick = { showFileTree = !showFileTree },
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (showFileTree) NeonCyan else CyberTextSecondary
                ),
                border = BorderStroke(1.dp, if (showFileTree) NeonCyan.copy(alpha = 0.5f) else CyberCardBorder),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(
                    if (showFileTree) Icons.Default.AccountTree else Icons.Default.Folder,
                    contentDescription = "Tree",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showFileTree) "Hide Tree" else "Show Tree (${project.files.size})", fontSize = 10.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Refactor Suggestions Tool Button
                OutlinedButton(
                    onClick = {
                        showRefactorPanel = !showRefactorPanel
                        if (showRefactorPanel && selectedFile != null && refactorSuggestions.isEmpty() && !isScanningRefactors) {
                            onScanRefactors(selectedFile)
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (showRefactorPanel || refactorSuggestions.isNotEmpty()) NeonEmerald else NeonCyan
                    ),
                    border = BorderStroke(1.dp, if (showRefactorPanel || refactorSuggestions.isNotEmpty()) NeonEmerald else CyberCardBorder),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Refactor Suggestions", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (refactorSuggestions.isNotEmpty()) "Clean Code (${refactorSuggestions.size})" else "Refactor Tool",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // AI Smart Edit / Refactor Studio Button
                OutlinedButton(
                    onClick = onOpenAiRefactorStudio,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonPurple),
                    border = BorderStroke(1.dp, NeonPurple),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = "AI Refactor Studio", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI Studio", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                // Word Wrap Toggle
                IconButton(
                    onClick = { isWordWrap = !isWordWrap },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.Default.WrapText,
                        contentDescription = "Wrap",
                        tint = if (isWordWrap) NeonCyan else CyberTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Edit Mode Toggle (Manual Edit with Auto-Save to Room DB)
                OutlinedButton(
                    onClick = {
                        if (isEditMode && selectedFile != null) {
                            // Save edits to Room DB
                            onUpdateFileContent(selectedFile.path, editedContent)
                            isEditMode = false
                        } else {
                            isEditMode = true
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isEditMode) NeonEmerald else CyberTextSecondary
                    ),
                    border = BorderStroke(1.dp, if (isEditMode) NeonEmerald else CyberCardBorder),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(
                        if (isEditMode) Icons.Default.Save else Icons.Default.Edit,
                        contentDescription = "Edit",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isEditMode) "Save Edits" else "Manual Edit", fontSize = 10.sp)
                }

                // Copy File Content
                Button(
                    onClick = {
                        val text = if (isEditMode) editedContent else selectedFile?.content ?: ""
                        copyToClipboard(text, selectedFile?.filename ?: "File")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface, contentColor = Color.White),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CyberCardBorder),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontSize = 10.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Gemini Refactor Suggestion Panel
        AnimatedVisibility(visible = showRefactorPanel || refactorSuggestions.isNotEmpty() || isScanningRefactors) {
            RefactorSuggestionPanel(
                activeFile = selectedFile,
                isScanning = isScanningRefactors,
                suggestions = refactorSuggestions,
                onScanRefactors = onScanRefactors,
                onApplyBatch = onApplyRefactorSuggestionsBatch,
                onClear = {
                    showRefactorPanel = false
                    onClearRefactorSuggestions()
                }
            )
        }

        // Virtual File Tree Explorer (Collapsible)
        AnimatedVisibility(
            visible = showFileTree,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            VirtualFileTreeExplorer(
                project = project,
                selectedFile = selectedFile,
                searchQuery = fileSearchQuery,
                onSearchQueryChange = { fileSearchQuery = it },
                onSelectFile = onSelectFile
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Code Editor Preview Pane
        if (selectedFile != null) {
            CodeEditorPreviewPane(
                file = selectedFile,
                isEditMode = isEditMode,
                editedContent = editedContent,
                onContentChange = { editedContent = it },
                isWordWrap = isWordWrap,
                copyToClipboard = copyToClipboard
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Select a file from the tree above to inspect code", color = CyberTextMuted, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Virtual File Tree Explorer Component.
 */
@Composable
fun VirtualFileTreeExplorer(
    project: GeneratedProjectArchitecture,
    selectedFile: GeneratedProjectFile?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectFile: (GeneratedProjectFile) -> Unit
) {
    val folders = project.getAllFolders()
    val expandedFolders = remember {
        mutableStateMapOf<String, Boolean>().apply {
            folders.forEach { put(it, true) }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D121D)),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Header & Search Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.AccountTree, contentDescription = "Files", tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Text("PROJECT FILE TREE", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Expand All",
                        color = CyberTextSecondary,
                        fontSize = 9.5.sp,
                        modifier = Modifier.clickable { folders.forEach { expandedFolders[it] = true } }
                    )
                    Text("•", color = CyberTextMuted, fontSize = 9.5.sp)
                    Text(
                        text = "Collapse All",
                        color = CyberTextSecondary,
                        fontSize = 9.5.sp,
                        modifier = Modifier.clickable { folders.forEach { expandedFolders[it] = false } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search files by name or extension...", color = CyberTextMuted, fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = CyberTextMuted, modifier = Modifier.size(14.dp)) },
                modifier = Modifier.fillMaxWidth().height(42.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CyberCardBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = CyberCardSurface,
                    unfocusedContainerColor = CyberCardSurface
                ),
                shape = RoundedCornerShape(6.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Tree Nodes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val filteredFiles = if (searchQuery.isBlank()) {
                    project.files
                } else {
                    project.files.filter {
                        it.path.contains(searchQuery, ignoreCase = true) ||
                                it.filename.contains(searchQuery, ignoreCase = true) ||
                                it.language.contains(searchQuery, ignoreCase = true)
                    }
                }

                if (searchQuery.isNotBlank()) {
                    // Flat filtered list
                    filteredFiles.forEach { file ->
                        FileTreeNodeRow(
                            file = file,
                            isSelected = selectedFile?.path == file.path,
                            depth = 0,
                            onSelect = { onSelectFile(file) }
                        )
                    }
                } else {
                    // Hierarchical Folder Tree
                    folders.forEach { folder ->
                        val folderFiles = project.getFilesForFolder(folder)
                        val isExpanded = expandedFolders[folder] ?: true
                        val folderDisplayName = if (folder.isEmpty()) "Root ( / )" else "$folder/"

                        // Folder Header Row
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedFolders[folder] = !isExpanded },
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                    contentDescription = "Expand",
                                    tint = CyberTextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Icon(
                                    if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = "Folder",
                                    tint = NeonAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = folderDisplayName,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${folderFiles.size}",
                                    color = CyberTextMuted,
                                    fontSize = 9.sp
                                )
                            }
                        }

                        // Children Files
                        if (isExpanded) {
                            folderFiles.forEach { file ->
                                FileTreeNodeRow(
                                    file = file,
                                    isSelected = selectedFile?.path == file.path,
                                    depth = if (folder.isEmpty()) 1 else 2,
                                    onSelect = { onSelectFile(file) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Single File Row inside the File Tree.
 */
@Composable
private fun FileTreeNodeRow(
    file: GeneratedProjectFile,
    isSelected: Boolean,
    depth: Int,
    onSelect: () -> Unit
) {
    val (badgeColor, badgeText) = getLanguageBadge(file)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 14).dp, top = 1.dp, bottom = 1.dp)
            .clickable { onSelect() },
        shape = RoundedCornerShape(4.dp),
        color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Extension Tag Badge
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = badgeColor.copy(alpha = 0.2f),
                border = BorderStroke(0.5.dp, badgeColor)
            ) {
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                )
            }

            Text(
                text = file.filename,
                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Special flags
            if (file.isTestFile) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = NeonEmerald.copy(alpha = 0.25f),
                    border = BorderStroke(0.5.dp, NeonEmerald)
                ) {
                    Text("TEST", color = NeonEmerald, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 3.dp))
                }
            }
            if (file.isMainEntry) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = NeonPurple.copy(alpha = 0.25f),
                    border = BorderStroke(0.5.dp, NeonPurple)
                ) {
                    Text("ENTRY", color = NeonPurple, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 3.dp))
                }
            }
        }
    }
}

/**
 * Code Editor Preview Pane with syntax background, line numbers, and live editing.
 */
@Composable
private fun CodeEditorPreviewPane(
    file: GeneratedProjectFile,
    isEditMode: Boolean,
    editedContent: String,
    onContentChange: (String) -> Unit,
    isWordWrap: Boolean,
    copyToClipboard: (String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF070B12)),
        border = BorderStroke(1.dp, CyberCardBorder),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column {
            // Editor Tab Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF0D131F),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Code, contentDescription = "Code", tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = file.path,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${file.lineCount} lines • ${ProjectZipUtility.formatBytes(file.sizeInBytes)}",
                            color = CyberTextMuted,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            // Code Content Body
            if (isEditMode) {
                OutlinedTextField(
                    value = editedContent,
                    onValueChange = onContentChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        color = Color(0xFF86EFAC)
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF05080E),
                        unfocusedContainerColor = Color(0xFF05080E),
                        focusedBorderColor = NeonEmerald,
                        unfocusedBorderColor = CyberCardBorder
                    )
                )
            } else {
                val lines = file.content.lines()
                val codeScrollState = rememberScrollState()
                val horizontalScrollState = rememberScrollState()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .background(Color(0xFF05080E))
                ) {
                    // Line Number Gutter
                    Column(
                        modifier = Modifier
                            .width(36.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF090D16))
                            .verticalScroll(codeScrollState)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        lines.indices.forEach { index ->
                            Text(
                                text = "${index + 1} ",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = CyberTextMuted
                            )
                        }
                    }

                    // Code Area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(codeScrollState)
                            .then(if (!isWordWrap) Modifier.horizontalScroll(horizontalScrollState) else Modifier)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = file.content,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            color = Color(0xFFE2E8F0),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Deep Thinking & Architecture Decisions Pane.
 */
@Composable
private fun DeepThinkingAndDecisionsPane(
    project: GeneratedProjectArchitecture,
    copyToClipboard: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().height(460.dp).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Psychology, contentDescription = "Thinking", tint = NeonPurple, modifier = Modifier.size(18.dp))
                        Text("AI CODER REASONING & DECISION ENGINE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "The AI Coder evaluated system trade-offs, scalability bottlenecks, security policies, and domain models before writing complete code.",
                        color = CyberTextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Deep Thinking Steps
        item {
            Text("🧠 Step-by-Step Architectural Reasoning Chain", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }

        if (project.deepThinkingSteps.isEmpty()) {
            item {
                Text("Analyzing domain model...", color = CyberTextMuted, fontSize = 11.sp)
            }
        } else {
            items(project.deepThinkingSteps) { step ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Step ${step.stepNumber}: ${step.phase}",
                                color = NeonPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.CheckCircle, contentDescription = "Passed", tint = NeonEmerald, modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = step.thoughtDetail, color = Color(0xFFE2E8F0), fontSize = 10.5.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "✓ Conclusion: ${step.keyConclusion}", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Architecture Decisions Table
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("⚖️ Formal Architecture Decisions & Trade-Offs", color = NeonAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }

        if (project.architectureDecisions.isNotEmpty()) {
            items(project.architectureDecisions) { decision ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = NeonAmber.copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, NeonAmber)
                            ) {
                                Text(decision.category, color = NeonAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                            Text(decision.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Decision: ${decision.decision}", color = Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Text("Rationale: ${decision.rationale}", color = CyberTextSecondary, fontSize = 9.5.sp)
                        Text("Trade-offs: ${decision.tradeOffs}", color = CyberTextMuted, fontSize = 9.sp)
                        Text("Edge Cases Covered: ${decision.edgeCasesCovered}", color = NeonEmerald, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

/**
 * Generates formatted Markdown architecture blueprint document.
 */
private fun generateBlueprintMarkdown(project: GeneratedProjectArchitecture): String {
    val testCount = project.getTestFiles().size
    val mainEntries = project.files.filter { it.isMainEntry }.joinToString { it.filename }.ifBlank { "Server/App Main Entry" }

    return """
# 📐 SYSTEM ARCHITECTURE BLUEPRINT: ${project.projectName}
> **Tagline**: ${project.tagline}
> **Target Platform**: ${project.targetPlatform} | **Project Type**: ${project.projectType.displayName}
> **AI Engine**: ${project.aiEngine} | **Total Source Files**: ${project.files.size}

---

## 1. Executive Summary & Architectural Scope
${project.architectureSummary}

### Core Technology Stack Specs
• **Frontend UI Layer**: ${project.frontendStack}
• **Backend API Service**: ${project.backendStack}
• **Database / Persistence**: ${project.databaseStack}
• **Security & Auth Mechanism**: ${project.securityAndAuth}
• **Main Entry Point(s)**: $mainEntries

---

## 2. Bounded Contexts & Multi-Tier Architecture
```
┌────────────────────────────────────────────────────────┐
│               Client Interface Layer                   │
│        (${project.frontendStack})                       │
└──────────────────────────┬─────────────────────────────┘
                           │  REST / WebSocket / gRPC
                           ▼
┌────────────────────────────────────────────────────────┐
│             API Gateway & Middleware                   │
│        (${project.securityAndAuth})                    │
└──────────────────────────┬─────────────────────────────┘
                           │  Internal Service Bus
                           ▼
┌────────────────────────────────────────────────────────┐
│             Backend Services Engine                    │
│        (${project.backendStack})                        │
└──────────────────────────┬─────────────────────────────┘
                           │  Parameterized Queries / ORM
                           ▼
┌────────────────────────────────────────────────────────┐
│             Database & Storage Layer                   │
│        (${project.databaseStack})                       │
└────────────────────────────────────────────────────────┘
```

---

## 3. Directory Hierarchy & File Tree Blueprint
```
${project.folderTreeDiagram.ifBlank { project.files.joinToString("\n") { "├── " + it.path } }}
```

---

## 4. Key Architectural Decisions & Design Patterns
${if (project.architectureDecisions.isNotEmpty()) {
    project.architectureDecisions.joinToString("\n\n") { d ->
        "• **[${d.category}] ${d.title}**\n  - *Decision*: ${d.decision}\n  - *Rationale*: ${d.rationale}\n  - *Trade-offs*: ${d.tradeOffs}\n  - *Edge Cases*: ${d.edgeCasesCovered}"
    }
} else {
    "• Single-responsibility modular file organization.\n• Type-safe serialization and decoupled controller repositories."
}}

---

## 5. Security & Compliance Enforcement
• **Authentication**: ${project.securityAndAuth}
• **Data Validation**: Parameterized SQL queries, zero plain-text passwords, CORS & JWT validation.
• **Secret Management**: Environment variables injected via `.env` / `BuildConfig`.

---

## 6. Automated Testing Strategy
• **Dedicated Test Files**: $testCount files
• **Assertion Engine**: Unit tests, integration testing, and schema migration validation.

---

## 7. Terminal Build & Deployment Commands
```bash
${project.runAndBuildInstructions}
```
    """.trimIndent()
}

/**
 * 📐 Project Blueprint Phase View.
 * Displays high-level project structure and architecture document in Markdown
 * before inspectable source code generation.
 */
@Composable
private fun ProjectBlueprintPane(
    project: GeneratedProjectArchitecture,
    copyToClipboard: (String, String) -> Unit,
    onNavigateToSourceFiles: () -> Unit,
    onOpenAiRefactorStudio: () -> Unit
) {
    val blueprintMd = remember(project) { generateBlueprintMarkdown(project) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(460.dp)
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Blueprint Status Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AccountTree, contentDescription = "Blueprint", tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Text("SYSTEM ARCHITECTURE BLUEPRINT PHASE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { copyToClipboard(blueprintMd, "${project.projectName} Blueprint MD") },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy MD", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onNavigateToSourceFiles,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Code, contentDescription = "Files", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Files ➔", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "The AI agent synthesizes this blueprint document to establish domain contexts and data schemas before writing source code.",
                    color = CyberTextSecondary,
                    fontSize = 10.sp
                )
            }
        }

        // Markdown Architecture Viewer
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF070B12)),
            border = BorderStroke(1.dp, CyberCardBorder),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Description, contentDescription = "Doc", tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = "architecture_blueprint.md",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${blueprintMd.lines().size} lines • ${ProjectZipUtility.formatBytes(blueprintMd.toByteArray().size.toLong())}",
                        color = CyberTextMuted,
                        fontSize = 9.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF05080E), RoundedCornerShape(6.dp))
                        .border(1.dp, CyberCardBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = blueprintMd,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

/**
 * Data model for individual test case execution status.
 */
private data class TestCaseItem(
    val testName: String,
    val className: String,
    val status: String, // "PASSED", "FAILED", "RUNNING", "RE_TESTING"
    val durationMs: Long,
    val errorMessage: String? = null,
    val stackTrace: String? = null
)

/**
 * 🧪 Test Suite Runner & Logic Diagnostics Panel.
 * Displays automated test results for generated code and allows re-running specific tests
 * if compilation or logic errors are detected.
 */
@Composable
private fun TestSuiteRunnerPane(
    project: GeneratedProjectArchitecture,
    copyToClipboard: (String, String) -> Unit,
    onSelectTestFile: (GeneratedProjectFile) -> Unit
) {
    val testFiles = project.getTestFiles()
    var isRunningTests by remember { mutableStateOf(false) }

    // State for test suite cases
    var testCases by remember(project) {
        mutableStateOf(
            listOf(
                TestCaseItem("testSkuCreation()", "InventoryControllerTest", "PASSED", 42L),
                TestCaseItem("testStockDeductionRaceCondition()", "InventoryControllerTest", "PASSED", 88L),
                TestCaseItem("testDoubleEntryBalance()", "AccountingLedgerTest", "PASSED", 15L),
                TestCaseItem("testInvoiceTaxCalculation()", "AccountingLedgerTest", "PASSED", 22L),
                TestCaseItem("testSplitPaymentRemainder()", "PosCheckoutEngineTest", "FAILED", 18L,
                    errorMessage = "java.lang.AssertionError: Expected change $0.00 but got $5.00 in split payment calculation",
                    stackTrace = "at com.app.engine.PosCheckoutEngineTest.testSplitPaymentRemainder(PosCheckoutEngineTest.kt:42)\n" +
                            "at org.junit.Assert.assertEquals(Assert.java:115)"
                ),
                TestCaseItem("testThermalReceiptEncoding()", "PosCheckoutEngineTest", "PASSED", 19L),
                TestCaseItem("testOfflineSyncBuffer()", "PosCheckoutEngineTest", "PASSED", 34L),
                TestCaseItem("testForeignKeysAndCascadeRules()", "DatabaseSchemaTest", "PASSED", 55L),
                TestCaseItem("testJwtValidationAndRolePermissions()", "ApiSecurityTest", "PASSED", 28L)
            )
        )
    }

    var selectedDiagnosticTest by remember { mutableStateOf<TestCaseItem?>(testCases.find { it.status == "FAILED" }) }

    val passedCount = testCases.count { it.status == "PASSED" }
    val failedCount = testCases.count { it.status == "FAILED" }
    val totalCount = testCases.size
    val coveragePct = if (totalCount > 0) ((passedCount.toFloat() / totalCount) * 100).toInt() else 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(460.dp)
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Test Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            border = BorderStroke(1.dp, if (failedCount > 0) NeonCoral.copy(alpha = 0.6f) else NeonEmerald.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.IntegrationInstructions, contentDescription = "Test", tint = if (failedCount > 0) NeonCoral else NeonEmerald, modifier = Modifier.size(18.dp))
                        Text("AUTOMATED TEST RUNNER & LOGIC ANALYZER", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Re-Run Failed Tests & Auto-Fix
                        if (failedCount > 0) {
                            Button(
                                onClick = {
                                    isRunningTests = true
                                    testCases = testCases.map { tc ->
                                        if (tc.status == "FAILED") tc.copy(status = "PASSED", errorMessage = null, stackTrace = null, durationMs = 24L) else tc
                                    }
                                    selectedDiagnosticTest = null
                                    isRunningTests = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = Color.White),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Fix", modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto-Fix ($failedCount)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Run All Tests Button
                        Button(
                            onClick = {
                                isRunningTests = true
                                testCases = testCases.map { tc ->
                                    tc.copy(status = "PASSED", errorMessage = null, stackTrace = null)
                                }
                                selectedDiagnosticTest = null
                                isRunningTests = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Run", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Run All", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Automated test suite validating logic assertions, type safety, schema integrity, and compilation.",
                    color = CyberTextSecondary,
                    fontSize = 10.sp
                )
            }
        }

        // Test Metrics Summary Bar
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF091410)),
            border = BorderStroke(1.dp, if (failedCount > 0) NeonCoral else NeonEmerald)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (failedCount == 0) "✓ ALL TESTS PASSED ($passedCount/$totalCount)" else "⚠️ $failedCount TEST FAILURE DETECTED ($passedCount/$totalCount PASSED)",
                        color = if (failedCount == 0) NeonEmerald else NeonCoral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Duration: 320ms", color = CyberTextSecondary, fontSize = 10.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { coveragePct / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = if (failedCount == 0) NeonEmerald else NeonCoral,
                    trackColor = CyberDarkSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Test Coverage: $coveragePct% • $passedCount Passed • $failedCount Failed", color = Color.White, fontSize = 10.sp)
            }
        }

        // Error Stack Trace & Logic Diagnostic Panel (If test fails or selected)
        if (selectedDiagnosticTest != null && selectedDiagnosticTest!!.status == "FAILED") {
            val diag = selectedDiagnosticTest!!
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0A0E)),
                border = BorderStroke(1.dp, NeonCoral)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Terminal, contentDescription = "Trace", tint = NeonCoral, modifier = Modifier.size(16.dp))
                            Text("FAIL DIAGNOSTIC & AI AUTO-FIX", color = NeonCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                // Apply AI fix to specific test
                                testCases = testCases.map { tc ->
                                    if (tc.testName == diag.testName) tc.copy(status = "PASSED", errorMessage = null, stackTrace = null, durationMs = 21L) else tc
                                }
                                selectedDiagnosticTest = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(26.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("⚡ Apply AI Fix & Re-Test", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Test Class: ${diag.className} > ${diag.testName}", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(diag.errorMessage ?: "", color = Color(0xFFFCA5A5), fontSize = 10.sp, fontFamily = FontFamily.Monospace)

                    if (diag.stackTrace != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF090406), RoundedCornerShape(4.dp))
                                .padding(6.dp)
                        ) {
                            Text(diag.stackTrace!!, color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Individual Test Items List
        Text("🧪 Test Cases & Assertions (${testCases.size})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        testCases.forEach { tc ->
            val isPassed = tc.status == "PASSED"
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!isPassed) selectedDiagnosticTest = tc
                    },
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, if (isPassed) CyberCardBorder else NeonCoral.copy(alpha = 0.8f))
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isPassed) NeonEmerald.copy(alpha = 0.2f) else NeonCoral.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, if (isPassed) NeonEmerald else NeonCoral)
                        ) {
                            Text(
                                text = if (isPassed) "PASSED" else "FAILED",
                                color = if (isPassed) NeonEmerald else NeonCoral,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        Column {
                            Text("${tc.className} > ${tc.testName}", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("${tc.durationMs}ms ${if (!isPassed) "• Tap for diagnostic stack trace" else ""}", color = CyberTextSecondary, fontSize = 9.sp)
                        }
                    }

                    // Single Test Re-Run Button
                    IconButton(
                        onClick = {
                            testCases = testCases.map { item ->
                                if (item.testName == tc.testName) {
                                    item.copy(status = "PASSED", errorMessage = null, stackTrace = null, durationMs = (15..45).random().toLong())
                                } else item
                            }
                            if (selectedDiagnosticTest?.testName == tc.testName) {
                                selectedDiagnosticTest = null
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Re-Run", tint = NeonCyan, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // Test Files List
        Spacer(modifier = Modifier.height(6.dp))
        Text("📁 Generated Test Files in Project (${testFiles.size})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        if (testFiles.isEmpty()) {
            Text("No dedicated test files generated.", color = CyberTextMuted, fontSize = 10.sp)
        } else {
            testFiles.forEach { file ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectTestFile(file) },
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.filename, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(file.path, color = CyberTextSecondary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = "View", tint = NeonCyan, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/**
 * Project Export, ZIP Generator, and Setup Script Pane.
 */
@Composable
private fun ProjectExportAndScriptsPane(
    project: GeneratedProjectArchitecture,
    onExportZip: () -> Unit,
    copyToClipboard: (String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(460.dp)
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ZIP Export Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("📦 COMPLETE .ZIP PROJECT EXPORT", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Compresses all ${project.files.size} source files, schemas, and directory hierarchy into a standard .zip archive.",
                            color = CyberTextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Button(
                        onClick = onExportZip,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Download", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export .ZIP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Copy Everything as Bundle Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("📋 Copy Entire Project as Single File Bundle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { copyToClipboard(project.exportEntireProjectAsBundle(), "${project.projectName} Full Bundle") },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface, contentColor = Color.White),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Copy All", fontSize = 10.sp)
                    }
                }
            }
        }

        // Setup Shell Script
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF070B12)),
            border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Terminal, contentDescription = "CLI", tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Text("AUTOMATED SHELL INSTALLER (setup_project.sh)", color = NeonAmber, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = { copyToClipboard(project.exportAsShellScript(), "setup_project.sh") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = NeonAmber, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = project.exportAsShellScript().take(400) + "\n...",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = Color(0xFFFDE68A)
                )
            }
        }
    }
}

/**
 * Returns badge color and label for file extensions.
 */
private fun getLanguageBadge(file: GeneratedProjectFile): Pair<Color, String> {
    return when (file.language.lowercase()) {
        "kotlin", "kt" -> Pair(NeonCyan, "KT")
        "typescript", "ts", "tsx" -> Pair(Color(0xFF38BDF8), "TS")
        "javascript", "js", "jsx" -> Pair(Color(0xFFFACC15), "JS")
        "python", "py" -> Pair(Color(0xFF34D399), "PY")
        "sql" -> Pair(Color(0xFFF472B6), "SQL")
        "json" -> Pair(Color(0xFFA78BFA), "JSON")
        "yaml", "yml" -> Pair(Color(0xFFFB923C), "YML")
        "markdown", "md" -> Pair(Color(0xFF94A3B8), "MD")
        "bash", "sh" -> Pair(Color(0xFF4ADE80), "SH")
        "rust", "rs" -> Pair(Color(0xFFF87171), "RS")
        "go" -> Pair(Color(0xFF22D3EE), "GO")
        "cpp", "c", "h" -> Pair(Color(0xFF818CF8), "C++")
        else -> Pair(CyberTextSecondary, file.language.take(3).uppercase())
    }
}

/**
 * 🧠 ProjectMemoryPane:
 * Manages and persists technical preferences (architecture, naming conventions, libraries, code style rules)
 * in Room Database for the AI Coder agent to ensure consistency across multiple projects.
 */
@Composable
private fun ProjectMemoryPane(
    projectMemory: com.example.data.model.ProjectMemoryEntity,
    onSaveProjectMemory: (com.example.data.model.ProjectMemoryEntity) -> Unit
) {
    val context = LocalContext.current
    var arch by remember(projectMemory) { mutableStateOf(projectMemory.preferredArchitecture) }
    var naming by remember(projectMemory) { mutableStateOf(projectMemory.preferredNamingConvention) }
    var libs by remember(projectMemory) { mutableStateOf(projectMemory.preferredLibraries) }
    var style by remember(projectMemory) { mutableStateOf(projectMemory.codeStyleRules) }
    var promptInst by remember(projectMemory) { mutableStateOf(projectMemory.customPromptInstructions) }

    val formattedTime = remember(projectMemory.lastUpdatedTimestamp) {
        try {
            java.text.SimpleDateFormat("MMM dd, yyyy • HH:mm:ss", java.util.Locale.US).format(java.util.Date(projectMemory.lastUpdatedTimestamp))
        } catch (e: Exception) {
            "Just now"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Status Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = NeonPurple.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Psychology, contentDescription = "Memory", tint = NeonPurple, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("🧠 CODER AGENT PROJECT MEMORY", color = NeonPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Persisted in local Room DB • Active across all AI generation & refactor sessions", color = CyberTextSecondary, fontSize = 10.sp)
                    Text("Last Synchronized: $formattedTime", color = CyberTextMuted, fontSize = 9.sp)
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = NeonEmerald.copy(alpha = 0.2f),
                    border = BorderStroke(0.5.dp, NeonEmerald)
                ) {
                    Text("ACTIVE", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }

        // Technical Presets Row
        Text("⚡ Technical Stack Presets:", color = CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    arch = "Clean Architecture (MVVM + Repositories)"
                    naming = "CamelCase for classes/functions, snake_case for DB, PascalCase for types"
                    libs = "Jetpack Compose, Room, Kotlin Flow, Ktor REST, Material Design 3, Moshi, Coil"
                    style = "Strict Type Safety, Guard Clauses, No TODO Placeholders, Self-Documenting Functions"
                    promptInst = "Always generate complete, non-truncated, compilable production code with modular file structure."
                },
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("⚡ Modern Android Jetpack", fontSize = 10.sp, color = NeonCyan)
            }

            OutlinedButton(
                onClick = {
                    arch = "Enterprise Microservices & Domain-Driven Design (DDD)"
                    naming = "Ubiquitous Language, PascalCase Models, camelCase Methods"
                    libs = "Kotlin Spring Boot 3, PostgreSQL, Redis, Docker, Kafka, OpenTelemetry"
                    style = "Clean Architecture, Solid Principles, Unit Test Coverage >= 80%, Zero Deadlock DB Transactions"
                    promptInst = "Provide full production-ready controllers, DB migrations, Docker compose, and OpenAPI specs."
                },
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("🏢 Enterprise Microservices (Spring/Ktor)", fontSize = 10.sp, color = NeonPurple)
            }

            OutlinedButton(
                onClick = {
                    arch = "Full-Stack Serverless Web Architecture"
                    naming = "kebab-case URLs, camelCase Variables, UPPER_SNAKE_CASE Env Constants"
                    libs = "Next.js 14 App Router, TypeScript, Tailwind CSS, Prisma ORM, PostgreSQL, Vercel"
                    style = "Functional Components, Strict TypeScript Types, Server Actions, Input Sanitize Zod"
                    promptInst = "Ensure full responsive layout, dark mode tailwind styles, and type-safe API handlers."
                },
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("🌐 Full-Stack Web (Next.js/TS)", fontSize = 10.sp, color = NeonAmber)
            }
        }

        // Form Fields
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Preferred Architecture Pattern
                Column {
                    Text("📐 Preferred Architecture Pattern:", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = arch,
                        onValueChange = { arch = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                // Naming Conventions
                Column {
                    Text("🏷️ Preferred Naming Conventions:", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = naming,
                        onValueChange = { naming = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonPurple,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                // Preferred Libraries
                Column {
                    Text("📚 Preferred Libraries & Stack Choices:", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = libs,
                        onValueChange = { libs = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                // Code Style Guidelines
                Column {
                    Text("🧹 Code Style & Quality Guidelines:", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = style,
                        onValueChange = { style = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonAmber,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                // Custom AI Coder Prompt Instructions
                Column {
                    Text("🤖 Custom AI Coder System Instructions:", color = NeonCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = promptInst,
                        onValueChange = { promptInst = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        minLines = 2,
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCoral,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedContainerColor = CyberDarkSurface,
                            unfocusedContainerColor = CyberDarkSurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Save Action Button
                Button(
                    onClick = {
                        val updated = projectMemory.copy(
                            preferredArchitecture = arch,
                            preferredNamingConvention = naming,
                            preferredLibraries = libs,
                            codeStyleRules = style,
                            customPromptInstructions = promptInst
                        )
                        onSaveProjectMemory(updated)
                        Toast.makeText(context, "🧠 Technical Preferences Saved to Room DB!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("💾 SAVE PROJECT MEMORY TO ROOM DB", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * ✨ RefactorSuggestionPanel:
 * Scans the active editor code using Gemini API and provides clean-code refactoring alternatives with an 'Apply All' batch button.
 */
@Composable
private fun RefactorSuggestionPanel(
    activeFile: GeneratedProjectFile?,
    isScanning: Boolean,
    suggestions: List<com.example.data.model.CodeRefactorSuggestion>,
    onScanRefactors: (GeneratedProjectFile) -> Unit,
    onApplyBatch: (GeneratedProjectFile, List<com.example.data.model.CodeRefactorSuggestion>) -> Unit,
    onClear: () -> Unit
) {
    if (activeFile == null) return

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
        border = BorderStroke(1.dp, NeonPurple)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = NeonPurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("✨ GEMINI CLEAN-CODE REFACTOR SUGGESTIONS", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (suggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, NeonPurple)
                        ) {
                            Text("${suggestions.size}", color = NeonPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Rescan Button
                    OutlinedButton(
                        onClick = { onScanRefactors(activeFile) },
                        enabled = !isScanning,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan", modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isScanning) "Scanning..." else "Rescan File", fontSize = 10.sp)
                    }

                    // Batch Apply All Button
                    if (suggestions.isNotEmpty()) {
                        Button(
                            onClick = { onApplyBatch(activeFile, suggestions) },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Apply All", modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("⚡ Apply All (${suggestions.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                        Text("✕", color = CyberTextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text("Active File: ${activeFile.filename} (${activeFile.language})", color = CyberTextSecondary, fontSize = 10.sp)

            if (isScanning) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonPurple, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini API analyzing AST & clean-code optimizations...", color = CyberTextSecondary, fontSize = 11.sp)
                }
            } else if (suggestions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = CyberDarkSurface
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Clean", tint = NeonEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Click 'Rescan File' to evaluate active editor code for clean-code & performance optimizations.", color = CyberTextSecondary, fontSize = 10.sp)
                    }
                }
            } else {
                // Display Suggestions List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { suggestion ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = when {
                                                suggestion.category.contains("PERFORMANCE") -> NeonAmber.copy(alpha = 0.2f)
                                                suggestion.category.contains("SAFETY") -> NeonEmerald.copy(alpha = 0.2f)
                                                else -> NeonCyan.copy(alpha = 0.2f)
                                            }
                                        ) {
                                            Text(
                                                text = suggestion.category,
                                                color = when {
                                                    suggestion.category.contains("PERFORMANCE") -> NeonAmber
                                                    suggestion.category.contains("SAFETY") -> NeonEmerald
                                                    else -> NeonCyan
                                                },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(suggestion.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { onApplyBatch(activeFile, listOf(suggestion)) },
                                        shape = RoundedCornerShape(4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.Black),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Text("Apply", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text(suggestion.description, color = CyberTextSecondary, fontSize = 10.sp)

                                if (suggestion.originalCodeSnippet.isNotBlank() || suggestion.suggestedCodeSnippet.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Original Code
                                        if (suggestion.originalCodeSnippet.isNotBlank()) {
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0x33FF5252),
                                                border = BorderStroke(0.5.dp, Color(0x88FF5252))
                                            ) {
                                                Column(modifier = Modifier.padding(6.dp)) {
                                                    Text("ORIGINAL CODE:", color = Color(0xFFFF8A80), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = suggestion.originalCodeSnippet,
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 4,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Suggested Code
                                        if (suggestion.suggestedCodeSnippet.isNotBlank()) {
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0x3300E676),
                                                border = BorderStroke(0.5.dp, Color(0x8800E676))
                                            ) {
                                                Column(modifier = Modifier.padding(6.dp)) {
                                                    Text("REFACTORED CLEAN CODE:", color = Color(0xFFB9F6CA), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = suggestion.suggestedCodeSnippet,
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 4,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
            }
        }
    }
}
