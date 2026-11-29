package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Circle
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.GeminiImageService
import com.example.data.model.TextToVideoScriptRequest
import com.example.data.model.VideoStylePreset
import com.example.system.max.video.CharacterVisualProfile
import com.example.system.max.video.MaxCharacterConsistencyStore
import com.example.system.max.video.MaxScenePlannerAndReviewEngine
import com.example.system.max.video.ScenePlanItem
import com.example.system.max.video.VideoProjectPlan
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Utility function that takes a scene's script description and character consistency anchors,
 * generating a descriptive thumbnail prompt specifically optimized for the image engine.
 */
fun generateDescriptiveThumbnailPrompt(
    sceneScriptDescription: String,
    characterAnchors: List<String> = emptyList(),
    stylePreset: VideoStylePreset = VideoStylePreset.CINEMATIC_4K,
    cameraAngle: String = "Cinematic Wide establishing shot"
): String {
    val charactersPart = if (characterAnchors.isNotEmpty()) {
        "Featuring consistent character visual anchors: [${characterAnchors.joinToString(", ")}]."
    } else {
        ""
    }

    return """
        Cinematic film still, high aesthetic quality, ultra-detailed 8K video thumbnail.
        Scene description: $sceneScriptDescription.
        Camera composition: $cameraAngle.
        Visual Style: ${stylePreset.displayName} preset, volumetric atmospheric lighting, anamorphic lens flare, sharp focal depth, photorealistic textures, hyper-detailed rendering.
        $charactersPart
    """.trimIndent().replace(Regex("\\s+"), " ").trim()
}

/**
 * Phase 5 Composable: Scene Review Grid & Approval Component.
 * Takes a scene's script description or a structured VideoProjectPlan,
 * automatically generates descriptive thumbnail prompts for the image engine,
 * and displays an interactive preview grid for user approval before full video render.
 */
@Composable
fun MaxSceneReviewGrid(
    sceneScriptDescription: String,
    modifier: Modifier = Modifier,
    initialPlan: VideoProjectPlan? = null,
    onApprovedForRender: (VideoProjectPlan) -> Unit = {},
    onDismiss: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val consistencyStore = remember { MaxCharacterConsistencyStore.getInstance(context) }
    val scenePlanner = remember { MaxScenePlannerAndReviewEngine.getInstance(context) }

    var planState by remember {
        mutableStateOf(
            initialPlan ?: scenePlanner.currentPlan.value ?: VideoProjectPlan(
                topic = sceneScriptDescription,
                title = "Video Project: ${sceneScriptDescription.take(28)}...",
                scenes = emptyList()
            )
        )
    }

    var isGeneratingThumbnails by remember { mutableStateOf(false) }
    var editingSceneId by remember { mutableStateOf<String?>(null) }
    var renderInProgress by remember { mutableStateOf(false) }
    var renderProgressPercent by remember { mutableStateOf(0f) }
    var renderStatusMessage by remember { mutableStateOf("") }

    // Map of scene ID to approval state
    val sceneApprovals = remember { mutableStateMapOf<String, Boolean>() }
    // Map of scene ID to generated thumbnail prompt
    val thumbnailPrompts = remember { mutableStateMapOf<String, String>() }
    // Map of scene ID to generated Base64 thumbnail preview
    val thumbnailImages = remember { mutableStateMapOf<String, String?>() }

    // Initialize or generate scenes from description if not yet populated
    LaunchedEffect(sceneScriptDescription) {
        if (planState.scenes.isEmpty()) {
            isGeneratingThumbnails = true
            val generatedPlan = scenePlanner.planVideoScenes(sceneScriptDescription)
            planState = generatedPlan
            generatedPlan.scenes.forEach { scene ->
                sceneApprovals[scene.id] = scene.isApproved
                thumbnailPrompts[scene.id] = generateDescriptiveThumbnailPrompt(
                    sceneScriptDescription = scene.visualPrompt,
                    characterAnchors = scene.characterNames,
                    stylePreset = generatedPlan.stylePreset,
                    cameraAngle = scene.cameraMovement
                )
                thumbnailImages[scene.id] = scene.thumbnailPreviewBase64
            }
            isGeneratingThumbnails = false
        } else {
            planState.scenes.forEach { scene ->
                if (!sceneApprovals.containsKey(scene.id)) sceneApprovals[scene.id] = scene.isApproved
                if (!thumbnailPrompts.containsKey(scene.id)) {
                    thumbnailPrompts[scene.id] = generateDescriptiveThumbnailPrompt(
                        sceneScriptDescription = scene.visualPrompt,
                        characterAnchors = scene.characterNames,
                        stylePreset = planState.stylePreset,
                        cameraAngle = scene.cameraMovement
                    )
                }
                if (!thumbnailImages.containsKey(scene.id)) thumbnailImages[scene.id] = scene.thumbnailPreviewBase64
            }
        }
    }

    val allApproved by remember {
        derivedStateOf {
            planState.scenes.isNotEmpty() && planState.scenes.all { sceneApprovals[it.id] == true }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("max_scene_review_grid_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
        border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonCyan, NeonPurple)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Bar: Phase 5 Video Engine Indicator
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
                            .size(32.dp)
                            .background(NeonPurple.copy(alpha = 0.2f), CircleShape)
                            .border(1.dp, NeonPurple, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = "Movie Scene Review",
                            tint = NeonPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "PHASE 5 — SCENE REVIEW STEP",
                            color = NeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = planState.title,
                            color = CyberTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Text("✕", color = CyberTextMuted, fontSize = 14.sp)
                    }
                }
            }

            // Consistency & Style Metadata Ribbon
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberBlack.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Style: ${planState.stylePreset.displayName}",
                            color = NeonEmerald,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (planState.charactersInvolved.isNotEmpty()) {
                        Text(
                            text = "🎭 Consistency: ${planState.charactersInvolved.joinToString(", ")}",
                            color = NeonAmber,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "⏱️ ${planState.totalDurationSec}s • ${planState.scenes.size} Scenes",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Description summary
            Text(
                text = "Review each scene's script plan & thumbnail preview below. Approve or edit scenes before full video render.",
                color = CyberTextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 15.sp
            )

            // Loading state while generating thumbnails or script plans
            if (isGeneratingThumbnails) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = NeonCyan,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Synthesizing scene-by-scene plans & thumbnail previews...",
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                // Interactive Preview Grid for User Approval
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    planState.scenes.forEach { scene ->
                        val isApproved = sceneApprovals[scene.id] ?: true
                        val prompt = thumbnailPrompts[scene.id] ?: scene.visualPrompt
                        val thumbnailBase64 = thumbnailImages[scene.id]
                        val isEditing = editingSceneId == scene.id

                        SceneReviewCard(
                            scene = scene,
                            isApproved = isApproved,
                            generatedPrompt = prompt,
                            thumbnailBase64 = thumbnailBase64,
                            isEditing = isEditing,
                            onToggleApproval = {
                                sceneApprovals[scene.id] = !isApproved
                            },
                            onStartEdit = {
                                editingSceneId = if (isEditing) null else scene.id
                            },
                            onSaveEdit = { newTitle, newScript, newCamera ->
                                val updatedScenes = planState.scenes.map { s ->
                                    if (s.id == scene.id) {
                                        s.copy(
                                            title = newTitle,
                                            visualPrompt = newScript,
                                            cameraMovement = newCamera
                                        )
                                    } else s
                                }
                                planState = planState.copy(scenes = updatedScenes)
                                thumbnailPrompts[scene.id] = generateDescriptiveThumbnailPrompt(
                                    sceneScriptDescription = newScript,
                                    characterAnchors = scene.characterNames,
                                    stylePreset = planState.stylePreset,
                                    cameraAngle = newCamera
                                )
                                editingSceneId = null
                            },
                            onRegenerateThumbnail = {
                                coroutineScope.launch {
                                    val newThumbnail = generateThumbnailBitmapBase64(
                                        sceneNumber = scene.sceneNumber,
                                        title = scene.title,
                                        prompt = prompt
                                    )
                                    thumbnailImages[scene.id] = newThumbnail
                                }
                            }
                        )
                    }
                }
            }

            // Rendering In-Progress HUD
            AnimatedVisibility(
                visible = renderInProgress,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RENDER SYNTHESIS PIPELINE ACTIVE",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${(renderProgressPercent * 100).toInt()}%",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        LinearProgressIndicator(
                            progress = { renderProgressPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = NeonEmerald,
                            trackColor = CyberCardBorder
                        )

                        Text(
                            text = renderStatusMessage.ifEmpty { "Encoding scene frames with Veo Video Engine..." },
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // User Approval & Render Action Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        // Toggle select all / unselect all
                        val targetState = !allApproved
                        planState.scenes.forEach { sceneApprovals[it.id] = targetState }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("toggle_all_scenes_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberTextSecondary)
                ) {
                    Text(
                        text = if (allApproved) "Deselect All" else "Approve All",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = {
                        val approvedCount = planState.scenes.count { sceneApprovals[it.id] == true }
                        val approvedPlan = planState.copy(
                            isApprovedForRender = true,
                            status = "Approved ($approvedCount/${planState.scenes.size} Scenes)"
                        )
                        renderInProgress = true
                        renderProgressPercent = 0.15f
                        renderStatusMessage = "Character visual anchors locked. Launching video renderer..."

                        coroutineScope.launch {
                            renderProgressPercent = 0.50f
                            renderStatusMessage = "Generating Veo motion frames for approved scenes..."
                            withContext(Dispatchers.IO) {
                                scenePlanner.renderApprovedProject(approvedPlan)
                            }
                            renderProgressPercent = 1.0f
                            renderStatusMessage = "Video render successful!"
                            onApprovedForRender(approvedPlan)
                            renderInProgress = false
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(44.dp)
                        .testTag("approve_and_render_video_button"),
                    enabled = !renderInProgress && planState.scenes.any { sceneApprovals[it.id] == true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonPurple,
                        disabledContainerColor = CyberCardBorder
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Approve & Render",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

/**
 * Individual Scene Review Card displaying:
 * - Scene number & title
 * - Checkbox for user approval
 * - Thumbnail preview image
 * - Generated image engine prompt
 * - Edit controls
 */
@Composable
private fun SceneReviewCard(
    scene: ScenePlanItem,
    isApproved: Boolean,
    generatedPrompt: String,
    thumbnailBase64: String?,
    isEditing: Boolean,
    onToggleApproval: () -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: (newTitle: String, newScript: String, newCamera: String) -> Unit,
    onRegenerateThumbnail: () -> Unit
) {
    var editTitle by remember(scene.title) { mutableStateOf(scene.title) }
    var editScript by remember(scene.visualPrompt) { mutableStateOf(scene.visualPrompt) }
    var editCamera by remember(scene.cameraMovement) { mutableStateOf(scene.cameraMovement) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CyberBlack.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (isApproved) NeonCyan.copy(alpha = 0.6f) else CyberCardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scene_review_card_${scene.sceneNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Scene Top Row: Number, Title & Approval Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Approval Checkbox
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                if (isApproved) NeonEmerald.copy(alpha = 0.2f) else CyberDarkSurface,
                                CircleShape
                            )
                            .border(
                                1.5.dp,
                                if (isApproved) NeonEmerald else CyberTextMuted,
                                CircleShape
                            )
                            .clickable { onToggleApproval() }
                            .testTag("scene_approval_checkbox_${scene.sceneNumber}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isApproved) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Approved",
                                tint = NeonEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = "SCENE ${scene.sceneNumber}: ${scene.title}",
                        color = if (isApproved) CyberTextPrimary else CyberTextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onStartEdit,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Scene",
                            tint = if (isEditing) NeonAmber else CyberTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    IconButton(
                        onClick = onRegenerateThumbnail,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate Thumbnail",
                            tint = CyberTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Edit Mode vs View Mode
            if (isEditing) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Scene Title", fontSize = 10.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary
                        )
                    )

                    OutlinedTextField(
                        value = editScript,
                        onValueChange = { editScript = it },
                        label = { Text("Visual Prompt & Action", fontSize = 10.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary
                        )
                    )

                    OutlinedTextField(
                        value = editCamera,
                        onValueChange = { editCamera = it },
                        label = { Text("Camera Movement", fontSize = 10.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary
                        )
                    )

                    Button(
                        onClick = { onSaveEdit(editTitle, editScript, editCamera) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save Scene", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // View Mode: Split row of Thumbnail Preview + Descriptive Text
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Preview Thumbnail
                    Box(
                        modifier = Modifier
                            .size(90.dp, 60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F172A)),
                        contentAlignment = Alignment.Center
                    ) {
                        val bitmap = remember(thumbnailBase64) {
                            thumbnailBase64?.let { b64 ->
                                try {
                                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }

                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Scene Thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "THUMBNAIL",
                                    color = CyberTextMuted,
                                    fontSize = 7.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Scene Script Details
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = scene.visualPrompt,
                            color = CyberTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎥 ${scene.cameraMovement}",
                                color = NeonCyan,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "⏱️ ${scene.durationSec}s",
                                color = CyberTextMuted,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        if (scene.narrationText.isNotBlank()) {
                            Text(
                                text = "🗣️ \"${scene.narrationText}\"",
                                color = NeonPurple,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Image Engine Thumbnail Prompt Accordion Preview
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CyberDarkSurface.copy(alpha = 0.5f),
                    border = BorderStroke(0.5.dp, CyberCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "IMAGE ENGINE THUMBNAIL PROMPT:",
                            color = NeonAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = generatedPrompt,
                            color = CyberTextMuted,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Procedural thumbnail generator for scene preview cards.
 */
private suspend fun generateThumbnailBitmapBase64(
    sceneNumber: Int,
    title: String,
    prompt: String
): String = withContext(Dispatchers.Default) {
    try {
        val width = 320
        val height = 180
        val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)

        // Draw stylish neon gradient backdrop
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val colors = when (sceneNumber % 4) {
            1 -> intArrayOf(android.graphics.Color.rgb(10, 25, 47), android.graphics.Color.rgb(15, 76, 129))
            2 -> intArrayOf(android.graphics.Color.rgb(26, 11, 46), android.graphics.Color.rgb(74, 20, 140))
            3 -> intArrayOf(android.graphics.Color.rgb(13, 37, 29), android.graphics.Color.rgb(0, 105, 92))
            else -> intArrayOf(android.graphics.Color.rgb(33, 21, 10), android.graphics.Color.rgb(191, 54, 12))
        }

        val gradient = android.graphics.LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            colors, null, android.graphics.Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // Overlay vignette & scene title label
        paint.shader = null
        paint.color = android.graphics.Color.argb(160, 0, 0, 0)
        canvas.drawRect(0f, height - 50f, width.toFloat(), height.toFloat(), paint)

        paint.color = android.graphics.Color.CYAN
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("SCENE $sceneNumber: ${title.take(20)}", 12f, height - 28f, paint)

        paint.color = android.graphics.Color.WHITE
        paint.textSize = 10f
        paint.isFakeBoldText = false
        canvas.drawText("Veo 3.1 Frame Synthesizer", 12f, height - 12f, paint)

        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, stream)
        val bytes = stream.toByteArray()
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Exception) {
        ""
    }
}
