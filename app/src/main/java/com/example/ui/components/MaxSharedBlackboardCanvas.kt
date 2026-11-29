package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.max.core.BlackboardNode
import com.example.system.max.core.CanvasStroke
import com.example.system.max.core.MaxSharedBlackboardCanvasEngine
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
fun MaxSharedBlackboardCanvas(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val engine = remember { MaxSharedBlackboardCanvasEngine.getInstance(context) }

    val strokes by engine.strokes.collectAsState()
    val nodes by engine.nodes.collectAsState()
    val activeCollaborator by engine.activeCollaborator.collectAsState()
    val isSynthesizing by engine.isSynthesizing.collectAsState()

    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var synthesizedCodeResult by remember { mutableStateOf("") }
    var showSynthesizedCodeDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("max_shared_blackboard_canvas"),
        shape = RoundedCornerShape(12.dp),
        color = CyberDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Brush,
                        contentDescription = "Blackboard Canvas",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "MULTI-AGENT SHARED BLACKBOARD",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Phase 3 • Collaborative Infinite Scratchpad",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Active collaborator pulse badge
                if (activeCollaborator != "IDLE") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NeonAmber.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber)
                    ) {
                        Text(
                            text = "COLLABORATING: $activeCollaborator",
                            color = NeonAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Interactive Blackboard Grid Drawing Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(CyberBlack.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                activePoints = listOf(offset)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                activePoints = activePoints + change.position
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) {
                                    engine.addStroke(
                                        CanvasStroke(
                                            points = activePoints,
                                            color = NeonCyan,
                                            drawnBy = "USER"
                                        )
                                    )
                                    activePoints = emptyList()
                                }
                            }
                        )
                    }
            ) {
                // Cyber blueprint background grids
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val spacing = 40f
                    var x = spacing
                    while (x < w) {
                        drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, h))
                        x += spacing
                    }
                    var y = spacing
                    while (y < h) {
                        drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y))
                        y += spacing
                    }

                    // Render completed vector strokes
                    strokes.forEach { stroke ->
                        if (stroke.points.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.points[0].x, stroke.points[0].y)
                                for (i in 1 until stroke.points.size) {
                                    lineTo(stroke.points[i].x, stroke.points[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = stroke.color,
                                style = Stroke(width = stroke.strokeWidth)
                            )
                        }
                    }

                    // Render active drawing vector stroke
                    if (activePoints.size > 1) {
                        val activePath = Path().apply {
                            moveTo(activePoints[0].x, activePoints[0].y)
                            for (i in 1 until activePoints.size) {
                                lineTo(activePoints[i].x, activePoints[i].y)
                            }
                        }
                        drawPath(
                            path = activePath,
                            color = NeonCyan,
                            style = Stroke(width = 5f)
                        )
                    }
                }

                // Render Interactive Bounding System Box Nodes
                nodes.forEach { node ->
                    Box(
                        modifier = Modifier
                            .size(node.size.x.dp, node.size.y.dp)
                            .padding(
                                start = node.position.x.dp,
                                top = node.position.y.dp
                            )
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberCardSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, node.color)
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = node.label,
                                    color = CyberTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "BY: ${node.owner}",
                                    color = node.color,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Toolbar (Collaborative Design Cockpit)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Clear & Reset Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { engine.clearCanvas() },
                        modifier = Modifier
                            .background(CyberCardSurface, CircleShape)
                            .border(1.dp, CyberCardBorder, CircleShape)
                            .testTag("clear_blackboard_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Canvas", tint = Color(0xFFFF5252))
                    }

                    IconButton(
                        onClick = { engine.loadDefaultCollaborativeBlackboard() },
                        modifier = Modifier
                            .background(CyberCardSurface, CircleShape)
                            .border(1.dp, CyberCardBorder, CircleShape)
                            .testTag("reset_blackboard_btn")
                    ) {
                        Icon(Icons.Default.SettingsBackupRestore, contentDescription = "Reset Canvas", tint = CyberTextSecondary)
                    }
                }

                // Collaborative session triggering actions
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { engine.triggerMultiAgentDesignSession() },
                        enabled = activeCollaborator == "IDLE",
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber.copy(alpha = 0.2f),
                            contentColor = NeonAmber
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber),
                        modifier = Modifier.height(34.dp).testTag("trigger_co_design_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Co-Design", tint = NeonAmber, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CO-DESIGN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Button(
                        onClick = {
                            engine.synthesizeDesignPatternToCode { code ->
                                synthesizedCodeResult = code
                                showSynthesizedCodeDialog = true
                            }
                        },
                        enabled = !isSynthesizing,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.2f),
                            contentColor = NeonEmerald
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonEmerald),
                        modifier = Modifier.height(34.dp).testTag("synthesize_blackboard_code_btn")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = "Synthesize", tint = NeonEmerald, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSynthesizing) "WRITING..." else "SYNTHESIZE CODE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }

    // Dynamic generated code visualizer dialog overlay
    if (showSynthesizedCodeDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showSynthesizedCodeDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .border(1.dp, NeonEmerald, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "SYNTHESIZED MATRIX PIPELINE",
                        color = NeonEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(CyberBlack, RoundedCornerShape(8.dp))
                            .border(0.5.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = synthesizedCodeResult,
                            color = Color(0xFF00E676),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showSynthesizedCodeDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("DECODE COMPLETE", color = CyberBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
