package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.api.GeminiImageService
import com.example.data.model.VideoStylePreset
import com.example.system.max.video.MaxCharacterConsistencyStore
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Thumbnail variation candidate generated for scene preview.
 */
data class SceneThumbnailCandidate(
    val id: String = java.util.UUID.randomUUID().toString().take(6),
    val variationLabel: String,
    val promptUsed: String,
    val base64Data: String? = null,
    val bitmap: Bitmap? = null,
    val cameraAngle: String,
    val lightingMood: String
)

/**
 * Phase 5 Video Engine Composable:
 * Takes a scene's script description, expands it into a highly descriptive image engine prompt
 * (incorporating camera movement, lighting, composition, and character consistency anchors),
 * generates thumbnail candidates, and displays a responsive preview grid for user approval before full video render.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneThumbnailPromptPreviewGrid(
    sceneScriptDescription: String,
    sceneNumber: Int = 1,
    initialStyle: VideoStylePreset = VideoStylePreset.CINEMATIC_4K,
    characterAnchors: List<String> = emptyList(),
    onApproveScene: (approvedPrompt: String, selectedThumbnailBase64: String?) -> Unit,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val consistencyStore = remember { MaxCharacterConsistencyStore.getInstance(context) }

    var selectedStyle by remember { mutableStateOf(initialStyle) }
    var selectedFraming by remember { mutableStateOf("Wide Anamorphic") }
    var selectedLighting by remember { mutableStateOf("Volumetric Cinematic") }

    // Descriptive prompt generated for image engine
    var editablePrompt by remember {
        mutableStateOf(
            generateDescriptiveThumbnailPrompt(
                script = sceneScriptDescription,
                style = initialStyle,
                framing = "Wide Anamorphic",
                lighting = "Volumetric Cinematic",
                characters = characterAnchors,
                store = consistencyStore
            )
        )
    }

    var isPromptExpanded by remember { mutableStateOf(false) }
    var isLoadingThumbnails by remember { mutableStateOf(false) }
    var thumbnails by remember { mutableStateOf<List<SceneThumbnailCandidate>>(emptyList()) }
    var selectedThumbnailIndex by remember { mutableIntStateOf(0) }
    var inspectThumbnailIndex by remember { mutableStateOf<Int?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "ThumbnailPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ThumbnailPulseAlpha"
    )

    // Generate thumbnails when first loaded or when style changes
    fun generateThumbnailBatch(promptToUse: String) {
        coroutineScope.launch {
            isLoadingThumbnails = true
            val candidates = mutableListOf<SceneThumbnailCandidate>()

            val angles = listOf(
                Pair("Variation 1: Wide Establishing", "Anamorphic wide establishing shot, deep background perspective"),
                Pair("Variation 2: Dynamic Mid-Shot", "Dynamic 50mm medium lens, character focal point with shallow depth of field"),
                Pair("Variation 3: Dramatic Low-Angle", "Heroic low-angle perspective, atmospheric ceiling reflection and lens flare"),
                Pair("Variation 4: Specular Cinematic", "High contrast rim lighting, cinematic golden-hour highlights and moody haze")
            )

            for ((label, framingNote) in angles) {
                val fullVariationPrompt = "$promptToUse, $framingNote, rendered in $selectedStyle visual style."
                val base64 = withContext(Dispatchers.IO) {
                    val result = GeminiImageService.generateImage(
                        prompt = fullVariationPrompt,
                        aspectRatio = "16:9",
                        highQuality = false
                    )
                    result.getOrNull()?.base64Data
                }

                val bmp = base64?.let { GeminiImageService.base64ToBitmap(it) }
                candidates.add(
                    SceneThumbnailCandidate(
                        variationLabel = label,
                        promptUsed = fullVariationPrompt,
                        base64Data = base64,
                        bitmap = bmp,
                        cameraAngle = framingNote,
                        lightingMood = selectedLighting
                    )
                )
            }

            thumbnails = candidates
            selectedThumbnailIndex = 0
            isLoadingThumbnails = false
        }
    }

    LaunchedEffect(sceneScriptDescription) {
        generateThumbnailBatch(editablePrompt)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("scene_thumbnail_preview_grid")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isLoadingThumbnails) NeonCyan.copy(alpha = pulseAlpha) else NeonEmerald)
                    )
                    Text(
                        text = "SCENE $sceneNumber: PRE-RENDER THUMBNAIL REVIEW",
                        color = NeonEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }

                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("close_preview_grid_btn")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted, modifier = Modifier.size(18.dp))
                }
            }

            // Original Script Summary
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(0.5.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Movie, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = "SCRIPT DESCRIPTION",
                            color = NeonCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = sceneScriptDescription.ifBlank { "Cinematic scene scenario" },
                            color = CyberTextPrimary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Generated Descriptive Prompt (Expandable & Editable)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(15.dp))
                            Text(
                                text = "DESCRIPTIVE THUMBNAIL PROMPT (IMAGE ENGINE)",
                                color = NeonPurple,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Text(
                            text = if (isPromptExpanded) "HIDE EDIT ▲" else "EDIT PROMPT ▼",
                            color = NeonPurple,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(NeonPurple.copy(alpha = 0.12f))
                                .clickable { isPromptExpanded = !isPromptExpanded }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (!isPromptExpanded) {
                        Text(
                            text = editablePrompt,
                            color = CyberTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 2
                        )
                    } else {
                        OutlinedTextField(
                            value = editablePrompt,
                            onValueChange = { editablePrompt = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("thumbnail_prompt_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonPurple,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedContainerColor = CyberBlack,
                                unfocusedContainerColor = CyberBlack
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
                            shape = RoundedCornerShape(6.dp)
                        )

                        // Style Chips
                        Text("ARTISTIC STYLE:", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                VideoStylePreset.CINEMATIC_4K,
                                VideoStylePreset.ANIME_3D,
                                VideoStylePreset.CYBERPUNK_NEON,
                                VideoStylePreset.COMMERCIAL_PRODUCT_AD
                            ).forEach { style ->
                                val isSel = selectedStyle == style
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedStyle = style
                                        editablePrompt = generateDescriptiveThumbnailPrompt(
                                            script = sceneScriptDescription,
                                            style = style,
                                            framing = selectedFraming,
                                            lighting = selectedLighting,
                                            characters = characterAnchors,
                                            store = consistencyStore
                                        )
                                    },
                                    label = { Text(style.displayName, fontSize = 9.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                                        selectedLabelColor = NeonPurple
                                    )
                                )
                            }
                        }

                        // Re-generate button
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = { generateThumbnailBatch(editablePrompt) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("refresh_thumbnails_btn")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(12.dp))
                                    Text("REFRESH THUMBNAILS", color = Color.Black, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Preview Grid Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECT KEYFRAME PREVIEW (16:9)",
                    color = CyberTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${thumbnails.size} Variations Generated",
                    color = CyberTextMuted,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (isLoadingThumbnails && thumbnails.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(32.dp))
                        Text(
                            text = "Synthesizing descriptive scene variations...",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            } else {
                // 2x2 Thumbnail Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    thumbnails.chunked(2).forEach { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowPair.forEachIndexed { colIndex, candidate ->
                                val overallIndex = thumbnails.indexOf(candidate)
                                val isSelected = overallIndex == selectedThumbnailIndex

                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedThumbnailIndex = overallIndex }
                                        .testTag("thumbnail_card_$overallIndex"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) NeonEmerald.copy(alpha = 0.08f) else CyberDarkSurface
                                    ),
                                    border = BorderStroke(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) NeonEmerald else CyberCardBorder
                                    )
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .background(CyberBlack)
                                        ) {
                                            if (candidate.bitmap != null) {
                                                Image(
                                                    bitmap = candidate.bitmap.asImageBitmap(),
                                                    contentDescription = candidate.variationLabel,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(imageVector = Icons.Default.Videocam, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(24.dp))
                                                }
                                            }

                                            // Inspect Button
                                            IconButton(
                                                onClick = { inspectThumbnailIndex = overallIndex },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(24.dp)
                                                    .background(CyberBlack.copy(alpha = 0.6f), CircleShape)
                                            ) {
                                                Icon(imageVector = Icons.Default.ZoomIn, contentDescription = "Zoom", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }

                                            // Selected Checkmark Pill
                                            if (isSelected) {
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(NeonEmerald)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(10.dp))
                                                    Text("SELECTED", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                }
                                            }
                                        }

                                        // Label
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = candidate.variationLabel,
                                                color = if (isSelected) NeonEmerald else CyberTextPrimary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = candidate.cameraAngle.take(35) + "...",
                                                color = CyberTextMuted,
                                                fontSize = 8.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowPair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = CyberCardBorder)

            // Approval & Gate Footer Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberTextSecondary),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("cancel_scene_approval_btn")
                ) {
                    Text("CANCEL", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }

                Button(
                    onClick = {
                        val selectedCandidate = thumbnails.getOrNull(selectedThumbnailIndex)
                        onApproveScene(editablePrompt, selectedCandidate?.base64Data)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("approve_scene_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Text(
                            text = "APPROVE SCENE FOR RENDER",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }

    // Fullscreen Inspect Dialog
    inspectThumbnailIndex?.let { index ->
        val candidate = thumbnails.getOrNull(index)
        if (candidate?.bitmap != null) {
            Dialog(onDismissRequest = { inspectThumbnailIndex = null }) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, NeonCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(candidate.variationLabel, color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { inspectThumbnailIndex = null }, modifier = Modifier.size(24.dp)) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        Image(
                            bitmap = candidate.bitmap.asImageBitmap(),
                            contentDescription = "Zoomed Preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Text(candidate.promptUsed, color = CyberTextSecondary, fontSize = 10.sp, lineHeight = 14.sp)

                        Button(
                            onClick = {
                                selectedThumbnailIndex = index
                                inspectThumbnailIndex = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        ) {
                            Text("SELECT THIS KEYFRAME", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Generates an expanded, highly descriptive prompt optimized for the image engine,
 * augmenting the scene's script description with lighting, camera composition, and character DNA anchors.
 */
fun generateDescriptiveThumbnailPrompt(
    script: String,
    style: VideoStylePreset,
    framing: String,
    lighting: String,
    characters: List<String>,
    store: MaxCharacterConsistencyStore
): String {
    val cleanScript = script.trim().ifBlank { "Futuristic cinematic landscape" }

    val baseEnriched = "Cinematic video still keyframe, $framing framing, $lighting lighting setup. " +
            "Scene narrative: $cleanScript. " +
            "Rendered in exquisite ${style.displayName} aesthetic, 8k resolution, photorealistic depth of field, raytraced reflections, volumetric atmospheric dust particles, pristine anamorphic 35mm lens bokeh, masterwork digital art."

    return store.enrichScenePromptWithCharacters(baseEnriched)
}
