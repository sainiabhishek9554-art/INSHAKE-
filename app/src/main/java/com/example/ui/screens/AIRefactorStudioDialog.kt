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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AIEngineProvider
import com.example.data.model.GeneratedProjectArchitecture
import com.example.data.model.GeneratedProjectFile
import com.example.data.model.ProjectRefactorResult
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
 * 🤖 AIRefactorStudioDialog:
 * Full-screen AI Refactoring Studio where the user can command the AI Brain to modify
 * particular screens, features, or architectural components (e.g. Sale Screen, Split Payments, Coupons, Loyalty Points).
 * The AI automatically understands architectural dependencies, refactors all affected files (Frontend UI,
 * Backend Controllers, Database Schemas, Test Suites), updates the project .ZIP archive, and auto-saves
 * changes to the local Room database.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AIRefactorStudioDialog(
    project: GeneratedProjectArchitecture,
    selectedFile: GeneratedProjectFile?,
    isRefactoring: Boolean,
    refactorProgressStep: String,
    lastRefactorResult: ProjectRefactorResult?,
    onRefactorCommand: (command: String, scope: String, targetFile: GeneratedProjectFile?, engine: AIEngineProvider) -> Unit,
    onClose: () -> Unit,
    onExportZip: () -> Unit,
    onSelectFile: (GeneratedProjectFile) -> Unit
) {
    val context = LocalContext.current
    var editCommand by remember {
        mutableStateOf("Change sale screen to support split payments (cash + card + UPI), discount coupon codes, and customer loyalty rewards points.")
    }
    var selectedScope by remember { mutableStateOf("ALL_RELATED_FILES") }
    var selectedEngine by remember { mutableStateOf(AIEngineProvider.GEMINI_ENTERPRISE) }

    val copyToClipboard: (String, String) -> Unit = { text, label ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "📋 Copied: $label", Toast.LENGTH_SHORT).show()
    }

    val presetSuggestions = listOf(
        "Add Split Payments (Cash + Card + UPI) to Sale Screen & Backend",
        "Add Discount Coupons & Promo Code Validator Engine",
        "Integrate Customer Loyalty Rewards Points & Ledger",
        "Add Dark Mode & Custom Color Themes to All UI Screens",
        "Add Daily Sales Analytics Dashboard with PDF/CSV Export",
        "Add Role-Based Access Control (Admin / Cashier / Manager)",
        "Optimize Database Query Indexes & Add Caching Layer",
        "Generate Comprehensive End-to-End Test Suite with Assertions"
    )

    Dialog(
        onDismissRequest = { if (!isRefactoring) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            color = CyberDarkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // --- Top Header ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                                .border(1.dp, NeonCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Refactor Brain",
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "AI CODE REFACTOR STUDIO",
                                    color = NeonCyan,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = NeonEmerald.copy(alpha = 0.2f),
                                    border = BorderStroke(0.5.dp, NeonEmerald)
                                ) {
                                    Text(
                                        text = "AUTO-SAVE ROOM DB",
                                        color = NeonEmerald,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Target Project: ${project.projectName} (${project.files.size} Files)",
                                color = CyberTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        enabled = !isRefactoring
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextMuted
                        )
                    }
                }

                // --- Information Card ---
                Card(
                    colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                    border = BorderStroke(1.dp, CyberCardBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Intelligent Multi-File Understanding",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Command the AI what you want to change (e.g., 'Change sale screen to add split payments & customer loyalty points'). The AI will deconstruct your prompt, modify every dependent file (UI, backend engine, database tables, tests), update the downloadable .ZIP, and auto-save the result.",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                // --- Preset Suggestions Chips ---
                Column {
                    Text(
                        text = "QUICK REFACTOR PRESETS:",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetSuggestions.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CyberCardSurface)
                                    .border(1.dp, if (editCommand == preset) NeonCyan else CyberCardBorder, RoundedCornerShape(6.dp))
                                    .clickable { editCommand = preset }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset,
                                    color = if (editCommand == preset) NeonCyan else CyberTextPrimary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // --- Natural Language Command Input ---
                Column {
                    Text(
                        text = "YOUR REFACTOR COMMAND:",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    OutlinedTextField(
                        value = editCommand,
                        onValueChange = { editCommand = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        placeholder = {
                            Text(
                                "Describe what to edit in detail (e.g. 'Modify sale screen to add split payment modals with cash, card, and UPI...')...",
                                color = CyberTextMuted,
                                fontSize = 11.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = CyberCardSurface,
                            unfocusedContainerColor = CyberCardSurface,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                // --- Scope Selection ---
                Column {
                    Text(
                        text = "REFACTOR SCOPE:",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val scopes = listOf(
                            "ALL_RELATED_FILES" to "🌐 All Related Files (UI + Backend + DB + Tests + ZIP)",
                            "CURRENT_FILE" to "📄 Selected File (${selectedFile?.filename ?: "Active"})",
                            "FRONTEND_ONLY" to "🎨 Frontend UI Screens Only",
                            "BACKEND_ONLY" to "⚙️ Backend Engine & API",
                            "DATABASE_ONLY" to "🗄️ Database Schemas & Tables"
                        )

                        scopes.forEach { (key, label) ->
                            val isSelected = selectedScope == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) NeonCyan.copy(alpha = 0.15f) else CyberCardSurface)
                                    .border(1.dp, if (isSelected) NeonCyan else CyberCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { selectedScope = key }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) NeonCyan else CyberTextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // --- AI Engine Selection ---
                Column {
                    Text(
                        text = "AI ARCHITECT ENGINE:",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val engineOptions: List<Pair<AIEngineProvider, String>> = listOf(
                            Pair(AIEngineProvider.GEMINI_ENTERPRISE, "Gemini 3.1 Pro (Deep Thinking)"),
                            Pair(AIEngineProvider.HYBRID_AUTO, "Hybrid Smart AI"),
                            Pair(AIEngineProvider.OPEN_SOURCE_NEURAL, "Offline Neural")
                        )
                        engineOptions.forEach { (engine, label) ->
                            val isSelected = selectedEngine == engine
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) NeonPurple.copy(alpha = 0.2f) else CyberCardSurface)
                                    .border(1.dp, if (isSelected) NeonPurple else CyberCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { selectedEngine = engine }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.White else CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // --- Refactor Execution Button & Progress ---
                Button(
                    onClick = {
                        onRefactorCommand(editCommand, selectedScope, selectedFile, selectedEngine)
                    },
                    enabled = editCommand.isNotBlank() && !isRefactoring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = Color.Black,
                        disabledContainerColor = CyberCardSurface,
                        disabledContentColor = CyberTextMuted
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isRefactoring) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AI Refactoring In Progress...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Refactor",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "EXECUTE AI REFACTOR & UPDATE ZIP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Progress Step details during execution
                if (isRefactoring) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = NeonCyan,
                                trackColor = CyberDarkSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = refactorProgressStep,
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // --- Refactor Result Viewer ---
                if (lastRefactorResult != null) {
                    val result = lastRefactorResult
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        border = BorderStroke(1.dp, NeonEmerald),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "AI REFACTOR COMPLETE",
                                        color = NeonEmerald,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = NeonEmerald.copy(alpha = 0.2f),
                                    border = BorderStroke(0.5.dp, NeonEmerald)
                                ) {
                                    Text(
                                        text = "💾 ROOM DB AUTO-SAVED",
                                        color = NeonEmerald,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Summary
                            Text(
                                text = result.refactorSummary,
                                color = Color.White,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )

                            // Modified Files List
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "MODIFIED FILES (${result.modifiedFiles.size}):",
                                    color = CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                result.modifiedFiles.forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CyberDarkSurface)
                                            .border(0.5.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                                            .clickable {
                                                onSelectFile(file)
                                                onClose()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Code, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                            Column {
                                                Text(
                                                    text = file.path,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                                Text(
                                                    text = "${file.category} • ${file.lineCount} lines",
                                                    color = CyberTextMuted,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }

                                        Text(
                                            text = "VIEW >",
                                            color = NeonCyan,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Diff Highlights
                            if (result.diffHighlights.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "ARCHITECTURAL DIFF HIGHLIGHTS:",
                                        color = CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    result.diffHighlights.forEach { diff ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(NeonPurple.copy(alpha = 0.1f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("⚡", fontSize = 10.sp)
                                            Text(
                                                text = diff,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                lineHeight = 14.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onExportZip,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Download Updated .ZIP", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        copyToClipboard(result.updatedProject.exportEntireProjectAsBundle(), "Updated Project Bundle")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NeonEmerald),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy All Files", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
