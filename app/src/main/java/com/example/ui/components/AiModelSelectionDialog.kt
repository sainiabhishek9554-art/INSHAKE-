package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.api.GeminiApiClient
import com.example.data.model.AiModelOption
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiGenerationConfig
import com.example.data.model.GeminiPart
import com.example.data.model.GenerateContentRequest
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Interactive AI Model Selector & Autonomous Self-Healing Switcher Dialog.
 * Empowers the user to:
 * 1. Switch between models (Auto-Switch, Gemini 3.1 Flash-Lite, Gemini 3.5 Flash, Gemini Flash Latest, Gemini 3.1 Pro)
 * 2. Toggle "Fast Thinking Mode" (0ms thinking delay for instant responses & fast actions)
 * 3. Test real-time ping/latency of each model
 * 4. Experience zero-stall autonomous cascading when models are busy or rate-limited.
 */
@Composable
fun AiModelSelectionDialog(
    selectedOption: AiModelOption,
    activeModelId: String,
    isFastThinkingMode: Boolean,
    onSelectOption: (AiModelOption) -> Unit,
    onToggleFastThinkingMode: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val modelLatencyMap = remember { mutableStateMapOf<String, String>() }
    var isTestingSpeed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, NeonCyan, RoundedCornerShape(20.dp))
                .testTag("ai_model_selection_dialog"),
            color = CyberDarkSurface.copy(alpha = 0.98f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(NeonEmerald)
                        )
                        Column {
                            Text(
                                text = "AI MODEL ENGINE & AUTO-SWITCH",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "ACTIVE: $activeModelId",
                                color = NeonEmerald,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = CyberCardBorder, thickness = 0.8.dp)

                // Fast Thinking Mode Switch Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberBlack.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, if (isFastThinkingMode) NeonEmerald.copy(alpha = 0.7f) else CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (isFastThinkingMode) NeonAmber else CyberTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "FAST THINKING LANE (0ms DELAY)",
                                    color = if (isFastThinkingMode) NeonAmber else CyberTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isFastThinkingMode)
                                    "⚡ ENABLED: Zero thinking budget. Delivers tokens instantly and triggers device actions with lowest latency."
                                else
                                    "🧠 DEEP REASONING: Standard thinking enabled for multi-step STEM & deep analysis.",
                                color = if (isFastThinkingMode) NeonEmerald else CyberTextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }

                        Switch(
                            checked = isFastThinkingMode,
                            onCheckedChange = { onToggleFastThinkingMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonAmber,
                                checkedTrackColor = NeonAmber.copy(alpha = 0.35f),
                                uncheckedThumbColor = CyberTextMuted,
                                uncheckedTrackColor = CyberDarkSurface
                            ),
                            modifier = Modifier.testTag("fast_thinking_mode_switch")
                        )
                    }
                }

                // Model Options List
                Text(
                    text = "SELECT PRIMARY ENGINE (AUTO-HEALS IF BUSY):",
                    color = CyberTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AiModelOption.values()) { option ->
                        val isSelected = selectedOption == option
                        val isCurrentlyRunning = (option == AiModelOption.AUTO && activeModelId.isNotEmpty()) ||
                                (option.modelId == activeModelId)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectOption(option) }
                                .testTag("model_option_${option.name}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) NeonCyan.copy(alpha = 0.12f) else CyberCardSurface.copy(alpha = 0.65f)
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                if (isSelected) NeonCyan else CyberCardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = option.icon, fontSize = 16.sp)
                                        Text(
                                            text = option.displayName,
                                            color = if (isSelected) NeonCyan else CyberTextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val latency = modelLatencyMap[option.modelId]
                                        if (latency != null) {
                                            Text(
                                                text = latency,
                                                color = if (latency.contains("ms")) NeonEmerald else NeonCoral,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface
                                        ) {
                                            Text(
                                                text = option.speedBadge,
                                                color = if (isSelected) NeonCyan else CyberTextMuted,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = NeonCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = option.description,
                                    color = CyberTextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp
                                )

                                if (option == AiModelOption.AUTO) {
                                    Text(
                                        text = "⚡ Chain: Flash-Lite ➔ 3.5 Flash ➔ Flash Latest ➔ 3.1 Pro ➔ Local Gemma",
                                        color = NeonAmber,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }

                // Speed Benchmark Button & Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!isTestingSpeed) {
                                isTestingSpeed = true
                                coroutineScope.launch {
                                    val apiKey = GeminiApiClient.getApiKey()
                                    for (opt in AiModelOption.values()) {
                                        if (opt == AiModelOption.AUTO) continue
                                        val start = System.currentTimeMillis()
                                        try {
                                            val resp = withContext(Dispatchers.IO) {
                                                withTimeoutOrNull(opt.timeoutSeconds * 1000L) {
                                                    GeminiApiClient.service.generateContent(
                                                        opt.modelId,
                                                        apiKey,
                                                        GenerateContentRequest(
                                                            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = "ping")))),
                                                            generationConfig = GeminiGenerationConfig(maxOutputTokens = 8, temperature = 0.1f)
                                                        )
                                                    )
                                                }
                                            }
                                            val elapsed = System.currentTimeMillis() - start
                                            if (resp != null) {
                                                modelLatencyMap[opt.modelId] = "${elapsed}ms ⚡"
                                            } else {
                                                modelLatencyMap[opt.modelId] = "BUSY ⚠️"
                                            }
                                        } catch (e: Exception) {
                                            val code = (e as? retrofit2.HttpException)?.code()
                                            modelLatencyMap[opt.modelId] = if (code == 429) "RATE-LIMIT" else "BUSY"
                                        }
                                    }
                                    isTestingSpeed = false
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NeonEmerald),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        if (isTestingSpeed) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = NeonEmerald,
                                strokeWidth = 1.5.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("TESTING...", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        } else {
                            Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("TEST SPEED & PING", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Button(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text(
                            text = "APPLY & CLOSE",
                            color = CyberBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
