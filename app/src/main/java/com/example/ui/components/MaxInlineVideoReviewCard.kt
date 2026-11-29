package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VeoVideoProject
import com.example.system.max.video.MaxScenePlannerAndReviewEngine
import com.example.system.max.video.ScenePlanItem
import com.example.system.max.video.VideoProjectPlan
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

/**
 * Phase 5 Video Engine: Inline Scene Review & Live Render Progress Card.
 * Appears inline in MAX Voice / Chat UI when a video generation request is initiated,
 * allowing scene approvals, character consistency verification, and render tracking.
 */
@Composable
fun MaxInlineVideoReviewCard(
    planner: MaxScenePlannerAndReviewEngine,
    isGenerating: Boolean,
    progressStep: String,
    progressFraction: Float,
    currentVideo: VeoVideoProject?,
    onApproveAndRender: () -> Unit,
    onNavigateToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentPlan by planner.currentPlan.collectAsState()
    var isScenesExpanded by remember { mutableStateOf(true) }
    var inspectingScene by remember { mutableStateOf<ScenePlanItem?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "RenderPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "RenderPulseAlpha"
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. Scene Review Card (Awaiting user approval before render)
        if (currentPlan != null && !isGenerating && !(currentPlan?.isApprovedForRender ?: false)) {
            val plan = currentPlan!!
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Movie, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = "🎬 VIDEO SCENE REVIEW (PHASE 5)",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (isScenesExpanded) "COLLAPSE ▲" else "EXPAND ▼",
                            color = NeonEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(NeonEmerald.copy(alpha = 0.1f)).padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = plan.title,
                        color = CyberTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Character Consistency Anchors Badge
                    if (plan.charactersInvolved.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonCyan.copy(alpha = 0.08f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                            Text(
                                text = "👤 Character Consistency Anchored: ${plan.charactersInvolved.joinToString(", ")}",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Expandable Scenes Breakdown
                    AnimatedVisibility(visible = isScenesExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            plan.scenes.forEach { scene ->
                                SceneItemRow(
                                    scene = scene,
                                    onInspect = { inspectingScene = scene }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = CyberCardBorder)

                    // Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Duration: ${plan.totalDurationSec}s • 30fps",
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = onApproveAndRender,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(12.dp))
                                    Text("APPROVE & RENDER", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Live Inline Video Generation Progress Card
        if (isGenerating) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = pulseAlpha))
                            )
                            Text(
                                text = "🎬 VEO 3.1 VIDEO SYNTHESIS IN PROGRESS",
                                color = NeonCyan,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "${(progressFraction * 100).toInt()}%",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Text(
                        text = progressStep,
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    LinearProgressIndicator(
                        progress = { progressFraction.coerceIn(0.05f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = NeonCyan,
                        trackColor = CyberDarkSurface
                    )
                }
            }
        }

        // 3. Completed Video Ready Banner
        if (currentVideo != null && !isGenerating && (currentPlan?.isApprovedForRender == true)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, NeonEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                            Text("VIDEO READY", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Text(currentVideo.title, color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${currentVideo.durationSec}s • Veo 3.1 • 1080p MP4", color = CyberTextMuted, fontSize = 9.5.sp)
                    }

                    Button(
                        onClick = onNavigateToStudio,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                            Text("PLAY", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Fullscreen Scene Thumbnail Prompt & Preview Grid Dialog
        inspectingScene?.let { scene ->
            androidx.compose.ui.window.Dialog(onDismissRequest = { inspectingScene = null }) {
                SceneThumbnailPromptPreviewGrid(
                    sceneScriptDescription = scene.visualPrompt,
                    sceneNumber = scene.sceneNumber,
                    initialStyle = currentPlan?.stylePreset ?: com.example.data.model.VideoStylePreset.CINEMATIC_4K,
                    characterAnchors = currentPlan?.charactersInvolved ?: emptyList(),
                    onApproveScene = { approvedPrompt, selectedThumbnailBase64 ->
                        planner.updateScene(scene.sceneNumber, approvedPrompt, scene.narrationText)
                        inspectingScene = null
                    },
                    onCancel = { inspectingScene = null }
                )
            }
        }
    }
}

@Composable
private fun SceneItemRow(
    scene: ScenePlanItem,
    onInspect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = Modifier.fillMaxWidth().clickable { onInspect() }
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Preview Thumbnail
            if (scene.thumbnailPreviewBase64 != null) {
                val bitmap = remember(scene.thumbnailPreviewBase64) {
                    try {
                        val bytes = Base64.decode(scene.thumbnailPreviewBase64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (e: Exception) {
                        null
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Scene Preview",
                        modifier = Modifier
                            .size(72.dp, 44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onInspect() },
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = scene.title,
                        color = CyberTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "THUMBNAILS ▶",
                        color = NeonCyan,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.clickable { onInspect() }
                    )
                }
                Text(
                    text = scene.visualPrompt,
                    color = CyberTextSecondary,
                    fontSize = 9.5.sp,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "🎥 ${scene.cameraMovement}",
                        color = NeonCyan,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "⏱️ ${scene.durationSec}s",
                        color = NeonAmber,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
