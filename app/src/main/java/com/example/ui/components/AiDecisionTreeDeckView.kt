package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InshakeViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class NodeState {
    IDLE,
    PROCESSING,
    TRAVERSED_SUCCESS,
    TRAVERSED_BYPASS,
    FAILED
}

data class DecisionNode(
    val id: String,
    val title: String,
    val category: String,
    val icon: ImageVector,
    val description: String,
    val latencyMs: Long,
    val confidence: Float,
    val parameters: Map<String, String>,
    val branchConditions: List<String>,
    val defaultColor: Color
)

@Composable
fun AiDecisionTreeDeckView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedNodeId by remember { mutableStateOf<String?>("node_cache") }
    var testPromptInput by remember { mutableStateOf("Turn on flashlight and check network") }
    var isTracing by remember { mutableStateOf(false) }
    var activeTraceStep by remember { mutableIntStateOf(-1) }
    var traceLogOutput by remember { mutableStateOf<List<String>>(emptyList()) }
    var simulationMode by remember { mutableStateOf("LIVE_ASSISTANT") }

    // RAG threshold config
    var ragThreshold by remember { mutableFloatStateOf(0.65f) }
    var cacheTtlDays by remember { mutableFloatStateOf(7f) }
    var gemmaFallbackEnabled by remember { mutableStateOf(true) }

    val presetPrompts = listOf(
        "⚡ Flashlight On" to "Turn on torch and set brightness to max",
        "📂 Document RAG" to "What is the key conclusion in the uploaded quarterly report?",
        "💬 Cached Query" to "Explain quantum entanglement in simple terms",
        "🤖 Code Gen" to "Write a Kotlin Compose coroutine pipeline",
        "🛡️ Port Scan" to "Scan local network ports and check for rogue AP"
    )

    val nodes = remember {
        listOf(
            DecisionNode(
                id = "node_ingest",
                title = "1. Ingestion & Normalizer",
                category = "INPUT LAYER",
                icon = Icons.Default.Input,
                description = "Receives raw voice STT or text string, applies Unicode normalization, strips trailing noise, and detects language locale (EN, HI, HING).",
                latencyMs = 4L,
                confidence = 0.99f,
                parameters = mapOf(
                    "Normalization" to "Regex Whitespace & Punctuation Strip",
                    "Language Classifier" to "Heuristic + Fast-Text N-gram",
                    "Voiceprint Check" to "Master Voiceprint Pinning (Pass)"
                ),
                branchConditions = listOf(
                    "Length >= 1 char -> Proceed",
                    "Contains audio payload -> STT Transcribe"
                ),
                defaultColor = NeonCyan
            ),
            DecisionNode(
                id = "node_cache",
                title = "2. Room DB Prompt Cache",
                category = "OPTIMIZATION LAYER",
                icon = Icons.Default.FlashOn,
                description = "Calculates SHA-256 deterministic hash of prompt + language + system config version. If found in local Room DB within 7d TTL, bypasses Gemini API call.",
                latencyMs = 12L,
                confidence = 0.98f,
                parameters = mapOf(
                    "Database" to "Room SQLite (inshake_ai_database)",
                    "Cache Hit Latency" to "~12ms (98.9% faster)",
                    "Tokens Saved" to "260 tokens / request",
                    "TTL Expiry" to "${cacheTtlDays.toInt()} Days Auto-Pruning"
                ),
                branchConditions = listOf(
                    "IF Cache HIT -> Jump to [7. Action & Response Output] (Instant 12ms)",
                    "IF Cache MISS -> Proceed to [3. Intent Classifier]"
                ),
                defaultColor = NeonEmerald
            ),
            DecisionNode(
                id = "node_intent",
                title = "3. Intent & Safety Classifier",
                category = "ROUTING LAYER",
                icon = Icons.Default.AltRoute,
                description = "Classifies user intent into Direct Action, Document Grounding (RAG), Complex Reasoning, or Ethical Safety sandbox.",
                latencyMs = 28L,
                confidence = 0.94f,
                parameters = mapOf(
                    "Hardware Matcher" to "Regex + Semantic Intent Tree",
                    "Safety Filter" to "Strict Sandbox (Zero Data Leak)",
                    "Model Router" to if (gemmaFallbackEnabled) "Gemma-2B / Gemini-2.5-Flash" else "Gemini-2.5-Flash Only"
                ),
                branchConditions = listOf(
                    "Pattern: Hardware Command -> [5. Hardware Action Dispatcher]",
                    "Pattern: Document / File Query -> [4. RAG Vector Grounding]",
                    "Pattern: General Knowledge -> [6. Neural Model Generation]"
                ),
                defaultColor = NeonPurple
            ),
            DecisionNode(
                id = "node_rag",
                title = "4. RAG Vector Grounding",
                category = "KNOWLEDGE LAYER",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                description = "Extracts document chunks from user-uploaded PDFs/docs, computes TF-IDF & keyword overlap, applies relevance scoring and grounding context injection.",
                latencyMs = 42L,
                confidence = 0.88f,
                parameters = mapOf(
                    "Chunk Size" to "450 Tokens / 50 Overlap",
                    "Scoring Metric" to "Dense Semantic + Keyword Alignment",
                    "Relevance Threshold" to "${(ragThreshold * 100).toInt()}% Minimum Grounding"
                ),
                branchConditions = listOf(
                    "Score >= ${(ragThreshold * 100).toInt()}% -> Inject Grounded Citations into Prompt",
                    "Score < ${(ragThreshold * 100).toInt()}% -> Fallback to General Knowledge"
                ),
                defaultColor = NeonAmber
            ),
            DecisionNode(
                id = "node_action",
                title = "5. Hardware Action Dispatcher",
                category = "EXECUTION LAYER",
                icon = Icons.Default.SettingsRemote,
                description = "Dispatches verified native system intents: Flashlight controller, Volume slider, Wi-Fi toggles, ADB macro execution, and System Telemetry.",
                latencyMs = 8L,
                confidence = 0.99f,
                parameters = mapOf(
                    "Controller" to "PhoneSystemController & AdbMacroEngine",
                    "Haptic Feedback" to "Tactile Vibration (Tick/Heavy Click)",
                    "Permissions" to "Native Android API 34 Guarded"
                ),
                branchConditions = listOf(
                    "Action Tag: [ACTION:TORCH_ON] -> Flashlight API",
                    "Action Tag: [ACTION:MACRO] -> Macro Player"
                ),
                defaultColor = NeonCoral
            ),
            DecisionNode(
                id = "node_llm",
                title = "6. Neural Inference (Gemini / Gemma)",
                category = "INFERENCE LAYER",
                icon = Icons.Default.Psychology,
                description = "Dispatches contextual prompt payload to Google Gemini 3.5 Flash (or on-device Gemma-2B fallback) via Server-Side Keyless SDK.",
                latencyMs = 480L,
                confidence = 0.96f,
                parameters = mapOf(
                    "Primary Model" to "models/gemini-3.5-flash",
                    "Temperature" to "0.45 (Precise & Grounded)",
                    "System Prompt" to "Sovereign Assistant Architecture v3.5"
                ),
                branchConditions = listOf(
                    "Success -> Stream tokens & extract action tags",
                    "Network Timeout -> Switch to On-Device Gemma"
                ),
                defaultColor = NeonCyan
            ),
            DecisionNode(
                id = "node_output",
                title = "7. Action & Voice TTS Output",
                category = "OUTPUT LAYER",
                icon = Icons.Default.RecordVoiceOver,
                description = "Renders UI message bubble, embeds RAG Grounding Cards, speaks reply via VoiceSpeechManager TTS with auto-detected language accent.",
                latencyMs = 15L,
                confidence = 1.0f,
                parameters = mapOf(
                    "TTS Engine" to "Android TextToSpeech (Locale-Aware)",
                    "Room DB Persistence" to "ChatMessage Entity Recorded",
                    "Self-Evolution" to "Interaction Pattern Logged"
                ),
                branchConditions = listOf(
                    "Audio Enabled -> Speak TTS audio stream",
                    "Silent Mode -> Visual Chat Bubble Only"
                ),
                defaultColor = NeonEmerald
            )
        )
    }

    // Function to run simulated or live trace
    fun runTrace(prompt: String) {
        if (isTracing) return
        isTracing = true
        activeTraceStep = 0
        val isCachedCandidate = prompt.length > 5 && !prompt.contains("torch", ignoreCase = true) && !prompt.contains("time", ignoreCase = true)
        val isHardware = prompt.contains("torch", ignoreCase = true) || prompt.contains("flashlight", ignoreCase = true) || prompt.contains("volume", ignoreCase = true)
        val isRag = prompt.contains("document", ignoreCase = true) || prompt.contains("report", ignoreCase = true) || prompt.contains("pdf", ignoreCase = true)

        coroutineScope.launch {
            val logs = mutableListOf<String>()
            logs.add("🚀 [START] Trace initiated for prompt: \"$prompt\"")
            traceLogOutput = logs.toList()

            // Step 1: Ingest
            activeTraceStep = 0
            selectedNodeId = "node_ingest"
            delay(280)
            logs.add("✅ [01_INGEST] Sanitized: \"${prompt.trim().lowercase()}\" • Detected Language: EN-US • Latency: 4ms")
            traceLogOutput = logs.toList()

            // Step 2: Cache Check
            activeTraceStep = 1
            selectedNodeId = "node_cache"
            delay(320)
            val hash = "sha256_${prompt.hashCode().toUInt().toString(16)}"
            if (isCachedCandidate && !isHardware) {
                logs.add("⚡ [02_CACHE] Hash: $hash -> HIT in Room DB! (Latency: 11ms, Tokens Saved: 280)")
                logs.add("⏩ [BYPASS] Slashed 1200ms latency. Skipping Cloud LLM API inference!")
                traceLogOutput = logs.toList()
                delay(300)

                // Skip directly to output
                activeTraceStep = 6
                selectedNodeId = "node_output"
                logs.add("🎉 [07_OUTPUT] Dispatched cached reply directly to UI & TTS Engine in 15ms total!")
                traceLogOutput = logs.toList()
                isTracing = false
                return@launch
            } else {
                logs.add("🔍 [02_CACHE] Hash: $hash -> MISS (or Real-time Dynamic Action). Proceeding to Intent Classifier...")
                traceLogOutput = logs.toList()
            }

            // Step 3: Intent Classifier
            activeTraceStep = 2
            selectedNodeId = "node_intent"
            delay(320)
            val targetIntent = if (isHardware) "HARDWARE_CONTROL" else if (isRag) "RAG_DOCUMENT_GROUNDING" else "NEURAL_REASONING"
            logs.add("🧠 [03_INTENT] Classification: $targetIntent • Confidence: 96.4% • Security: Pass")
            traceLogOutput = logs.toList()

            if (isHardware) {
                // Step 5: Hardware Dispatch
                activeTraceStep = 4
                selectedNodeId = "node_action"
                delay(300)
                logs.add("⚡ [05_ACTION] Executing PhoneSystemController.toggleTorch(true) • Haptic: TICK")
                traceLogOutput = logs.toList()
            } else if (isRag) {
                // Step 4: RAG
                activeTraceStep = 3
                selectedNodeId = "node_rag"
                delay(340)
                logs.add("📂 [04_RAG] Querying Room Vector Store: 18 chunks scanned, 3 top chunks matched (Score: 89.2% > ${(ragThreshold * 100).toInt()}%)")
                logs.add("📑 [04_RAG] Grounding Context injected (+340 tokens)")
                traceLogOutput = logs.toList()

                // Step 6: LLM
                activeTraceStep = 5
                selectedNodeId = "node_llm"
                delay(450)
                logs.add("🤖 [06_LLM] Gemini 2.5 Flash generated 142 tokens • Latency: 460ms")
                traceLogOutput = logs.toList()
            } else {
                // Step 6: LLM
                activeTraceStep = 5
                selectedNodeId = "node_llm"
                delay(420)
                logs.add("🤖 [06_LLM] Cloud Gemini 2.5 Flash stream completed • Latency: 485ms • 0 Safety Violations")
                traceLogOutput = logs.toList()
            }

            // Step 7: Output
            activeTraceStep = 6
            selectedNodeId = "node_output"
            delay(280)
            logs.add("🔊 [07_OUTPUT] Rendered Chat Bubble • TTS Audio stream initialized • Persistence Committed to Room DB")
            logs.add("🏁 [COMPLETE] Total Pipeline Execution Finished.")
            traceLogOutput = logs.toList()
            isTracing = false
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_decision_tree_view"),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Banner & Pipeline Summary
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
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
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountTree,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "AI DECISION TREE & LOGIC TRACER",
                                    color = NeonCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Internal cognitive routing & pipeline latency monitor",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NeonEmerald.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(NeonEmerald, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "ROUTING: ACTIVE",
                                    color = NeonEmerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Overview Metrics Pill Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            label = "CACHE HIT LATENCY",
                            value = "12 ms",
                            color = NeonEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "RAG PRECISION",
                            value = "89.4%",
                            color = NeonPurple,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "SAFETY SCORE",
                            value = "100%",
                            color = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Interactive Prompt Simulator & Tracer Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.8f)),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "SIMULATE PROMPT INGESTION & TRACE PATH",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCBD5E1),
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // Preset prompt chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(presetPrompts) { (label, prompt) ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (testPromptInput == prompt) NeonCyan.copy(alpha = 0.2f) else Color(0xFF0F172A),
                                border = BorderStroke(1.dp, if (testPromptInput == prompt) NeonCyan else Color(0xFF475569)),
                                modifier = Modifier.clickable {
                                    testPromptInput = prompt
                                    viewModel.phoneController.hapticTick()
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (testPromptInput == prompt) NeonCyan else Color(0xFF94A3B8),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = testPromptInput,
                            onValueChange = { testPromptInput = it },
                            placeholder = { Text("Enter prompt to trace internal logic...", fontSize = 11.sp, color = Color(0xFF64748B)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("decision_tree_prompt_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = Color(0xFF475569),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                viewModel.phoneController.hapticHeavyClick()
                                runTrace(testPromptInput)
                            },
                            enabled = !isTracing && testPromptInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("decision_tree_trace_btn")
                        ) {
                            if (isTracing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                            } else {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("TRACE", fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }

        // 3. Visual Interactive Node Graph Canvas / Pipeline Nodes
        item {
            Text(
                text = "COGNITIVE PIPELINE TOPOLOGY (TAP NODE TO INSPECT)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = NeonCyan,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // Render each node card with dynamic connective trace indicators
        items(nodes.size) { index ->
            val node = nodes[index]
            val isSelected = selectedNodeId == node.id
            val isCurrentlyActiveInTrace = activeTraceStep == index

            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulseAlpha"
            )

            val borderColor = if (isCurrentlyActiveInTrace) {
                node.defaultColor.copy(alpha = pulseAlpha)
            } else if (isSelected) {
                node.defaultColor
            } else {
                Color(0xFF334155)
            }

            val containerColor = if (isCurrentlyActiveInTrace) {
                node.defaultColor.copy(alpha = 0.15f)
            } else if (isSelected) {
                Color(0xFF1E293B)
            } else {
                Color(0xFF0F172A)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            selectedNodeId = node.id
                            viewModel.phoneController.hapticTick()
                        }
                        .testTag("decision_node_${node.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    border = BorderStroke(if (isCurrentlyActiveInTrace || isSelected) 1.5.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Node Icon with active halo
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(node.defaultColor.copy(alpha = 0.2f))
                                .border(1.dp, node.defaultColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = node.icon,
                                contentDescription = null,
                                tint = node.defaultColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = node.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected || isCurrentlyActiveInTrace) node.defaultColor else Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${node.latencyMs}ms",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (node.latencyMs < 20) NeonEmerald else NeonAmber,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Text(
                                text = node.description,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = if (isSelected) 3 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = if (isSelected) node.defaultColor else Color(0xFF475569),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Downward connection connector indicator if not last
                if (index < nodes.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    if (activeTraceStep >= index) NeonCyan else Color(0xFF334155)
                                )
                        )
                    }
                }
            }
        }

        // 4. Selected Node Detailed Inspection Deck
        selectedNodeId?.let { id ->
            val node = nodes.find { it.id == id }
            if (node != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1120)),
                        border = BorderStroke(1.5.dp, node.defaultColor.copy(alpha = 0.8f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = node.icon, contentDescription = null, tint = node.defaultColor, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "INSPECT: ${node.title.uppercase()}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = node.defaultColor,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = node.defaultColor.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, node.defaultColor.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = node.category,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = node.defaultColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = node.description, fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp)

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Color(0xFF1E293B))
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "ACTIVE ENGINE PARAMETERS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B),
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            node.parameters.forEach { (key, value) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = key, fontSize = 10.sp, color = Color(0xFF94A3B8), fontFamily = FontFamily.Monospace)
                                    Text(text = value, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White, fontFamily = FontFamily.Monospace)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "ROUTING BRANCH RULES",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B),
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            node.branchConditions.forEach { cond ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "↳", color = node.defaultColor, fontSize = 11.sp, modifier = Modifier.padding(end = 4.dp))
                                    Text(text = cond, fontSize = 10.sp, color = Color(0xFFE2E8F0), fontFamily = FontFamily.Monospace)
                                }
                            }

                            // Interactive tuning slider if RAG or Cache
                            if (node.id == "node_rag") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "RAG Grounding Threshold: ${(ragThreshold * 100).toInt()}%",
                                    fontSize = 10.sp,
                                    color = NeonAmber,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Slider(
                                    value = ragThreshold,
                                    onValueChange = { ragThreshold = it },
                                    valueRange = 0.40f..0.95f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = NeonAmber,
                                        activeTrackColor = NeonAmber,
                                        inactiveTrackColor = Color(0xFF334155)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Real-Time Logic Trace Logs
        if (traceLogOutput.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF050B14)),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "EXECUTION TRACE LOG BUFFER",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            IconButton(
                                onClick = { traceLogOutput = emptyList() },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        traceLogOutput.forEach { logLine ->
                            Text(
                                text = logLine,
                                fontSize = 10.sp,
                                color = if (logLine.contains("HIT") || logLine.contains("COMPLETE")) NeonEmerald else if (logLine.contains("ERROR")) NeonCoral else Color(0xFFCBD5E1),
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1E293B),
        border = BorderStroke(1.dp, Color(0xFF334155))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, fontSize = 8.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = color, fontFamily = FontFamily.Monospace)
        }
    }
}
