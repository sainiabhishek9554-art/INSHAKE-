package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdbMacroCategory
import com.example.data.model.AdbMacroSequence
import com.example.data.model.AdbMacroStep
import com.example.data.model.MacroExecutionSession
import com.example.data.model.MacroStepStatus
import com.example.data.repository.AdbMacroRepository
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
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
import java.util.UUID

@Composable
fun AdbMacroDeckView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val macros by AdbMacroRepository.macros.collectAsState()
    val activeSession by AdbMacroRepository.activeSession.collectAsState()

    var selectedCategoryFilter by remember { mutableStateOf<AdbMacroCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingMacro by remember { mutableStateOf<AdbMacroSequence?>(null) }

    val filteredMacros = macros.filter { macro ->
        val matchesCategory = selectedCategoryFilter == null || macro.category == selectedCategoryFilter
        val matchesQuery = searchQuery.isBlank() ||
                macro.name.contains(searchQuery, ignoreCase = true) ||
                macro.description.contains(searchQuery, ignoreCase = true) ||
                macro.steps.any { it.command.contains(searchQuery, ignoreCase = true) }
        matchesCategory && matchesQuery
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Active Session Live Execution HUD (Shown if running or recent)
        AnimatedVisibility(
            visible = activeSession != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            activeSession?.let { session ->
                ActiveMacroExecutionBanner(
                    session = session,
                    onAbort = { AdbMacroRepository.abortActiveExecution() },
                    onClear = { AdbMacroRepository.clearActiveSession() },
                    onCopyLog = {
                        clipboardManager.setText(AnnotatedString(session.aggregatedTerminalLog))
                        Toast.makeText(context, "Macro execution log copied to clipboard", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // Header and Search / Create Actions
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = NeonAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ADB COMMAND MACROS & SEQUENCER",
                                color = NeonAmber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = "Automated penetration testing routines, deep telemetry probes & diagnostic batch sequences.",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.25f)),
                        border = BorderStroke(1.dp, NeonEmerald),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("adb_macro_create_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(15.dp))
                            Text("NEW MACRO", color = NeonEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text("Search macros by name, command or description...", color = CyberTextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = CyberTextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CyberCardSurface,
                        unfocusedContainerColor = CyberCardSurface,
                        focusedBorderColor = NeonAmber,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Category Filter Chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        CategoryFilterPill(
                            label = "ALL (${macros.size})",
                            isSelected = selectedCategoryFilter == null,
                            color = NeonCyan,
                            onClick = { selectedCategoryFilter = null }
                        )
                    }
                    items(AdbMacroCategory.values()) { category ->
                        val count = macros.count { it.category == category }
                        CategoryFilterPill(
                            label = "${category.emoji} ${category.displayName} ($count)",
                            isSelected = selectedCategoryFilter == category,
                            color = Color(category.badgeColor),
                            onClick = { selectedCategoryFilter = category }
                        )
                    }
                }
            }
        }

        // Macro List
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(filteredMacros, key = { it.id }) { macro ->
                AdbMacroCard(
                    macro = macro,
                    onRun = {
                        AdbMacroRepository.runMacroSequence(macro) { logLine ->
                            viewModel.phoneController.hapticTick()
                        }
                    },
                    onEdit = { editingMacro = macro },
                    onDelete = { AdbMacroRepository.deleteMacro(macro.id) },
                    onToggleFavorite = { AdbMacroRepository.toggleFavorite(macro.id) },
                    onClone = {
                        val cloned = macro.copy(
                            id = UUID.randomUUID().toString(),
                            name = "${macro.name} (Custom Copy)",
                            isPreset = false
                        )
                        AdbMacroRepository.addCustomMacro(cloned)
                        Toast.makeText(context, "Cloned macro sequence to Custom library", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    // Create / Edit Macro Dialog
    if (showCreateDialog || editingMacro != null) {
        MacroEditorDialog(
            initialMacro = editingMacro,
            onDismiss = {
                showCreateDialog = false
                editingMacro = null
            },
            onSave = { savedMacro ->
                if (editingMacro != null) {
                    AdbMacroRepository.updateMacro(savedMacro)
                    Toast.makeText(context, "Macro '${savedMacro.name}' updated", Toast.LENGTH_SHORT).show()
                } else {
                    AdbMacroRepository.addCustomMacro(savedMacro)
                    Toast.makeText(context, "Custom macro sequence created!", Toast.LENGTH_SHORT).show()
                }
                showCreateDialog = false
                editingMacro = null
            }
        )
    }
}

@Composable
private fun ActiveMacroExecutionBanner(
    session: MacroExecutionSession,
    onAbort: () -> Unit,
    onClear: () -> Unit,
    onCopyLog: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "executing_macro")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp)
            .border(
                border = BorderStroke(
                    1.5.dp,
                    if (session.isRunning) NeonEmerald.copy(alpha = pulseAlpha) else NeonCyan
                ),
                shape = RoundedCornerShape(12.dp)
            ),
        color = Color(0xFF04151D),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (session.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = NeonEmerald,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (session.isRunning) "EXECUTING: ${session.macro.name}" else "COMPLETED: ${session.macro.name}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onCopyLog, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Log", tint = NeonCyan, modifier = Modifier.size(15.dp))
                    }
                    if (session.isRunning) {
                        Button(
                            onClick = onAbort,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCoral.copy(alpha = 0.25f)),
                            border = BorderStroke(1.dp, NeonCoral),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("ABORT", color = NeonCoral, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onClear,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                            border = BorderStroke(1.dp, CyberCardBorder),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("CLOSE", color = CyberTextSecondary, fontSize = 9.5.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { session.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonEmerald,
                trackColor = Color.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Step status pills
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(session.stepResults) { stepResult ->
                    val statusColor = when (stepResult.status) {
                        MacroStepStatus.RUNNING -> NeonCyan
                        MacroStepStatus.SUCCESS -> NeonEmerald
                        MacroStepStatus.ERROR -> NeonCoral
                        MacroStepStatus.SKIPPED -> CyberTextMuted
                        MacroStepStatus.PENDING -> CyberTextMuted
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.5f),
                        border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(statusColor, CircleShape))
                            Text(
                                text = stepResult.stepLabel,
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            if (stepResult.executionDurationMs > 0) {
                                Text(
                                    text = "${stepResult.executionDurationMs}ms",
                                    color = statusColor,
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live aggregated terminal console box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = Color.Black.copy(alpha = 0.85f),
                border = BorderStroke(0.6.dp, CyberCardBorder)
            ) {
                val scrollState = rememberScrollState()
                Text(
                    text = session.aggregatedTerminalLog.ifEmpty { "[INSHAKE KERNEL] Initializing execution session..." },
                    color = NeonEmerald,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .verticalScroll(scrollState)
                )
            }
        }
    }
}

@Composable
private fun AdbMacroCard(
    macro: AdbMacroSequence,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClone: () -> Unit
) {
    val categoryColor = Color(macro.category.badgeColor)

    CyberCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("macro_card_${macro.id}"),
        borderColor = categoryColor.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header with title, category badge and favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = categoryColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${macro.category.emoji} ${macro.category.displayName}",
                            color = categoryColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (macro.isPreset) {
                        NeonBadge("PRESET", color = NeonCyan)
                    } else {
                        NeonBadge("CUSTOM", color = NeonEmerald)
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (macro.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (macro.isFavorite) NeonAmber else CyberTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = macro.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = macro.description,
                color = CyberTextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Command Sequence Pipeline Chips
            Text(
                text = "EXECUTION PIPELINE (${macro.steps.size} STEPS):",
                color = CyberTextMuted,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                macro.steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${index + 1}.",
                                color = categoryColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = step.label,
                                color = CyberTextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }

                        Text(
                            text = "$ ${step.command}",
                            color = NeonCyan.copy(alpha = 0.85f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer meta and Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Duration: ~${macro.estimatedDurationMs}ms • Executions: ${macro.executionCount}",
                        color = CyberTextMuted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    macro.lastRunTime?.let {
                        Text(
                            text = "Last Run: $it",
                            color = NeonEmerald.copy(alpha = 0.8f),
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!macro.isPreset) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NeonCoral, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        IconButton(onClick = onClone, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Clone to Custom", tint = NeonPurple, modifier = Modifier.size(16.dp))
                        }
                    }

                    Button(
                        onClick = onRun,
                        colors = ButtonDefaults.buttonColors(containerColor = categoryColor.copy(alpha = 0.25f)),
                        border = BorderStroke(1.dp, categoryColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("run_macro_${macro.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = categoryColor, modifier = Modifier.size(14.dp))
                            Text("RUN SEQUENCE", color = categoryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) color.copy(alpha = 0.25f) else CyberCardSurface,
        border = BorderStroke(1.dp, if (isSelected) color else CyberCardBorder)
    ) {
        Text(
            text = label,
            color = if (isSelected) color else CyberTextSecondary,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MacroEditorDialog(
    initialMacro: AdbMacroSequence?,
    onDismiss: () -> Unit,
    onSave: (AdbMacroSequence) -> Unit
) {
    var name by remember { mutableStateOf(initialMacro?.name ?: "") }
    var description by remember { mutableStateOf(initialMacro?.description ?: "") }
    var category by remember { mutableStateOf(initialMacro?.category ?: AdbMacroCategory.CUSTOM) }

    val steps = remember {
        mutableStateListOf<AdbMacroStep>().apply {
            if (initialMacro != null) {
                addAll(initialMacro.steps)
            } else {
                add(AdbMacroStep(label = "Check Device State", command = "getprop ro.build.version.release"))
            }
        }
    }

    var newStepLabel by remember { mutableStateOf("") }
    var newStepCmd by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialMacro != null) "EDIT ADB MACRO" else "CREATE CUSTOM ADB MACRO",
                color = NeonCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Macro Name", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description", fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category:", color = CyberTextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(AdbMacroCategory.values()) { cat ->
                        CategoryFilterPill(
                            label = "${cat.emoji} ${cat.displayName}",
                            isSelected = category == cat,
                            color = Color(cat.badgeColor),
                            onClick = { category = cat }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text("Command Steps (${steps.size}):", color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                steps.forEachIndexed { idx, step ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.4f),
                        border = BorderStroke(0.6.dp, CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${step.label}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("$ ${step.command}", color = NeonCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                            if (steps.size > 1) {
                                IconButton(
                                    onClick = { steps.removeAt(idx) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NeonCoral, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }

                // Add Step Section
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(0.8.dp, NeonEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("+ ADD COMMAND STEP", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        OutlinedTextField(
                            value = newStepLabel,
                            onValueChange = { newStepLabel = it },
                            placeholder = { Text("e.g. Audit Open Sockets", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        )
                        OutlinedTextField(
                            value = newStepCmd,
                            onValueChange = { newStepCmd = it },
                            placeholder = { Text("e.g. ss -tulnp", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        )
                        Button(
                            onClick = {
                                if (newStepCmd.isNotBlank()) {
                                    steps.add(
                                        AdbMacroStep(
                                            label = newStepLabel.ifBlank { newStepCmd },
                                            command = newStepCmd
                                        )
                                    )
                                    newStepLabel = ""
                                    newStepCmd = ""
                                }
                            },
                            enabled = newStepCmd.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.25f)),
                            border = BorderStroke(1.dp, NeonEmerald),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth().height(32.dp)
                        ) {
                            Text("APPEND STEP TO PIPELINE", color = NeonEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && steps.isNotEmpty()) {
                        val macro = AdbMacroSequence(
                            id = initialMacro?.id ?: UUID.randomUUID().toString(),
                            name = name,
                            description = description.ifBlank { "Custom user automated macro sequence." },
                            category = category,
                            steps = steps.toList(),
                            colorHex = category.badgeColor,
                            isPreset = false
                        )
                        onSave(macro)
                    }
                },
                enabled = name.isNotBlank() && steps.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("SAVE MACRO", color = CyberBlack, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = CyberTextSecondary, fontSize = 11.sp)
            }
        },
        containerColor = CyberDarkSurface
    )
}
