package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.max.memory.KnowledgeNode
import com.example.system.max.memory.MaxVectorKnowledgeGraphEngine
import com.example.system.max.memory.VectorSearchResult
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

@Composable
fun VectorKnowledgeGraphDeckView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val engine = remember { MaxVectorKnowledgeGraphEngine.getInstance(context) }

    val nodes by engine.nodes.collectAsState()
    val edges by engine.edges.collectAsState()
    val vectorCount by engine.totalMemoryVectors.collectAsState()
    val searchLatency by engine.lastSearchLatencyMs.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<VectorSearchResult>>(emptyList()) }
    var selectedNode by remember { mutableStateOf<KnowledgeNode?>(null) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vector_knowledge_graph_view"),
        shape = RoundedCornerShape(12.dp),
        color = CyberDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = "Knowledge Graph",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DYNAMIC VECTOR KNOWLEDGE GRAPH",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonEmerald)
                ) {
                    Text(
                        text = "$vectorCount VECTORS",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Graph Canvas Visualizer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(CyberBlack.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .border(0.5.dp, CyberCardBorder, RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val n = nodes.size.coerceAtLeast(1)

                    // Draw connecting edges
                    edges.forEach { edge ->
                        val srcIdx = nodes.indexOfFirst { it.id == edge.sourceId }
                        val dstIdx = nodes.indexOfFirst { it.id == edge.targetId }
                        if (srcIdx != -1 && dstIdx != -1) {
                            val x1 = (w * (srcIdx + 1) / (n + 1))
                            val y1 = if (srcIdx % 2 == 0) h * 0.35f else h * 0.65f
                            val x2 = (w * (dstIdx + 1) / (n + 1))
                            val y2 = if (dstIdx % 2 == 0) h * 0.35f else h * 0.65f
                            drawLine(
                                color = NeonCyan.copy(alpha = 0.4f),
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = 1.5f
                            )
                        }
                    }

                    // Draw Nodes
                    nodes.forEachIndexed { idx, node ->
                        val cx = (w * (idx + 1) / (n + 1))
                        val cy = if (idx % 2 == 0) h * 0.35f else h * 0.65f
                        val isSelected = selectedNode?.id == node.id
                        drawCircle(
                            color = if (isSelected) NeonEmerald else when (node.category) {
                                "PERSON" -> NeonPurple
                                "AI_CORE" -> NeonCyan
                                "PROJECT" -> NeonAmber
                                else -> NeonEmerald
                            },
                            radius = if (isSelected) 14f else 10f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f),
                            radius = if (isSelected) 14f else 10f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Semantic Search Box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isNotBlank()) {
                        searchResults = engine.searchSemanticMemory(it)
                    } else {
                        searchResults = emptyList()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vector_search_input"),
                placeholder = {
                    Text(
                        "Search memories by semantic intent...",
                        fontSize = 11.sp,
                        color = CyberTextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                },
                trailingIcon = {
                    if (searchLatency > 0) {
                        Text(
                            "${searchLatency}ms",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CyberCardBorder,
                    focusedTextColor = CyberTextPrimary,
                    unfocusedTextColor = CyberTextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )

            // Results / Nodes List
            Spacer(modifier = Modifier.height(8.dp))
            val displayList = if (searchResults.isNotEmpty()) searchResults.map { it.node } else nodes

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                displayList.take(3).forEach { node ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedNode = node },
                        shape = RoundedCornerShape(6.dp),
                        color = CyberCardSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            0.5.dp,
                            if (selectedNode?.id == node.id) NeonCyan else CyberCardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = when (node.category) {
                                        "PERSON" -> NeonPurple
                                        "AI_CORE" -> NeonCyan
                                        "PROJECT" -> NeonAmber
                                        else -> NeonEmerald
                                    },
                                    modifier = Modifier.size(8.dp)
                                ) {}
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = node.label,
                                    color = CyberTextPrimary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = node.category,
                                color = CyberTextSecondary,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}
